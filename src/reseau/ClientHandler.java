package reseau;

import java.io.IOException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.sql.SQLException;
import java.util.List;

import dao.ReservationDao;
import dao.ReservationException;
import dao.SalleDao;
import dao.UtilisateurDao;
import fichiers.Journal;
import modele.Reservation;
import modele.Salle;
import modele.Utilisateur;

public class ClientHandler implements Runnable {

    private static final Object VERROU_RESERVATION = new Object();

    private Socket socket;
    private Utilisateur utilisateur;
    private UtilisateurDao utilisateurDao = new UtilisateurDao();
    private SalleDao salleDao = new SalleDao();
    private ReservationDao reservationDao = new ReservationDao();

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {
        String adresse = socket.getInetAddress().getHostAddress();
        try {
            ObjectOutputStream sortie = new ObjectOutputStream(socket.getOutputStream());
            sortie.flush();
            ObjectInputStream entree = new ObjectInputStream(socket.getInputStream());
            entree.setObjectInputFilter(ObjectInputFilter.Config.createFilter(
                    "maxdepth=10;maxarray=10000;reseau.Request;modele.Reservation;modele.Salle;"
                    + "java.lang.String;java.lang.Integer;java.lang.Number;java.sql.Date;java.sql.Time;java.util.Date;!*"));
            Object objet;
            while ((objet = entree.readObject()) instanceof Request) {
                Request requete = (Request) objet;
                Response reponse = traiter(requete);
                journaliser(requete, reponse);
                sortie.writeObject(reponse);
                sortie.flush();
                sortie.reset();
            }
        } catch (IOException | ClassNotFoundException e) {
            System.out.println("Client déconnecté : " + adresse);
        } finally {
            Journal.ecrire(nomPourJournal(), "DECONNEXION", "succès");
            try {
                socket.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private Response traiter(Request requete) {
        String action = requete.getAction();
        try {
            if (Request.AUTHENTIFIER.equals(action)) {
                return authentifier(requete);
            }
            if (utilisateur == null) {
                return new Response(false, "Authentification requise", null);
            }
            if (action == null) {
                return new Response(false, "Action inconnue", null);
            }
            switch (action) {
            case Request.LISTER_SALLES:
                return listerSalles();
            case Request.AJOUTER_SALLE:
            case Request.MODIFIER_SALLE:
            case Request.SUPPRIMER_SALLE:
                return gererSalle(requete);
            case Request.LISTER_RESERVATIONS:
                return listerReservations();
            case Request.AJOUTER_RESERVATION:
                return ajouterReservation(requete);
            case Request.MODIFIER_RESERVATION:
                synchronized (VERROU_RESERVATION) {
                    return modifierReservation(requete);
                }
            case Request.ANNULER_RESERVATION:
            case Request.SUPPRIMER_RESERVATION:
                synchronized (VERROU_RESERVATION) {
                    return retirerReservation(requete);
                }
            default:
                return new Response(false, "Action inconnue : " + action, null);
            }
        } catch (ClassCastException e) {
            return new Response(false, "Données de la demande invalides", null);
        } catch (SQLException e) {
            return new Response(false, "Erreur base de données : " + e.getMessage(), null);
        }
    }

    private Response authentifier(Request requete) throws SQLException {
        utilisateur = null;
        String[] identifiants = (String[]) requete.getDonnees();
        if (identifiants == null || identifiants.length != 2) {
            return new Response(false, "Identifiants invalides", null);
        }
        Utilisateur trouve = utilisateurDao.authentifier(identifiants[0], identifiants[1]);
        if (trouve == null) {
            return new Response(false, "Email ou mot de passe incorrect", null);
        }
        utilisateur = trouve;
        return new Response(true, "Bienvenue " + trouve.getNom(), trouve);
    }

    private Response listerSalles() throws SQLException {
        List<Salle> salles = salleDao.lister();
        return new Response(true, salles.size() + " salle(s)", salles.toArray(new Salle[0]));
    }

    private Response gererSalle(Request requete) throws SQLException {
        if (!utilisateur.estAdmin()) {
            return new Response(false, "Opération réservée à l'administrateur", null);
        }
        String action = requete.getAction();
        if (action.equals(Request.SUPPRIMER_SALLE)) {
            if (requete.getDonnees() == null) return new Response(false, "Identifiant manquant", null);
            int id = (Integer) requete.getDonnees();
            try {
                if (salleDao.supprimer(id)) {
                    return new Response(true, "Salle supprimée", null);
                }
                return new Response(false, "Salle introuvable", null);
            } catch (SQLException e) {
                if (e.getSQLState() != null && e.getSQLState().startsWith("23")) {
                    return new Response(false, "Impossible de supprimer : des réservations utilisent cette salle", null);
                }
                throw e;
            }
        }
        Salle salle = (Salle) requete.getDonnees();
        if (salle == null || salle.getNom() == null || salle.getNom().trim().isEmpty() || salle.getType() == null
                || salle.getType().trim().isEmpty()) {
            return new Response(false, "Le nom et le type de la salle sont obligatoires", null);
        }
        if (salle.getCapacite() <= 0) {
            return new Response(false, "La capacité doit être supérieure à 0", null);
        }
        if (action.equals(Request.AJOUTER_SALLE)) {
            salleDao.ajouter(salle);
            return new Response(true, "Salle ajoutée", salle);
        }
        if (salleDao.modifier(salle)) {
            return new Response(true, "Salle modifiée", salle);
        }
        return new Response(false, "Salle introuvable", null);
    }

    private Response listerReservations() throws SQLException {
        List<Reservation> reservations = reservationDao.lister();
        return new Response(true, reservations.size() + " réservation(s)", reservations.toArray(new Reservation[0]));
    }

    private Response ajouterReservation(Request requete) throws SQLException {
        Reservation reservation = (Reservation) requete.getDonnees();
        if (reservation == null) return new Response(false, "Réservation manquante", null);
        reservation.setIdUtilisateur(utilisateur.getId());
        reservation.setStatut(Reservation.CONFIRMEE);
        String erreur = verifierHoraires(reservation);
        if (erreur != null) {
            return new Response(false, erreur, null);
        }
        try {
            synchronized (VERROU_RESERVATION) {
                reservationDao.ajouter(reservation);
            }
            return new Response(true, "Réservation ajoutée", reservation);
        } catch (ReservationException e) {
            return new Response(false, e.getMessage(), null);
        }
    }

    private Response modifierReservation(Request requete) throws SQLException {
        Reservation reservation = (Reservation) requete.getDonnees();
        if (reservation == null) return new Response(false, "Réservation manquante", null);
        Reservation existante = reservationDao.trouver(reservation.getId());
        String erreur = verifierDroits(existante);
        if (erreur != null) {
            return new Response(false, erreur, null);
        }
        if (Reservation.ANNULEE.equals(existante.getStatut())) {
            return new Response(false, "Une réservation annulée ne peut pas être modifiée", null);
        }
        reservation.setIdUtilisateur(existante.getIdUtilisateur());
        reservation.setStatut(existante.getStatut());
        erreur = verifierHoraires(reservation);
        if (erreur != null) {
            return new Response(false, erreur, null);
        }
        try {
            reservationDao.modifier(reservation);
            return new Response(true, "Réservation modifiée", reservation);
        } catch (ReservationException e) {
            return new Response(false, e.getMessage(), null);
        }
    }

    private Response retirerReservation(Request requete) throws SQLException {
        if (requete.getDonnees() == null) return new Response(false, "Identifiant manquant", null);
        int id = (Integer) requete.getDonnees();
        Reservation existante = reservationDao.trouver(id);
        String erreur = verifierDroits(existante);
        if (erreur != null) {
            return new Response(false, erreur, null);
        }
        if (requete.getAction().equals(Request.ANNULER_RESERVATION)) {
            if (Reservation.ANNULEE.equals(existante.getStatut())) {
                return new Response(false, "Cette réservation est déjà annulée", null);
            }
            return reservationDao.annuler(id) ? new Response(true, "Réservation annulée", null)
                    : new Response(false, "Réservation introuvable", null);
        }
        return reservationDao.supprimer(id) ? new Response(true, "Réservation supprimée", null)
                : new Response(false, "Réservation introuvable", null);
    }

    private String verifierDroits(Reservation existante) {
        if (existante == null) {
            return "Réservation introuvable";
        }
        if (!utilisateur.estAdmin() && existante.getIdUtilisateur() != utilisateur.getId()) {
            return "Vous ne pouvez agir que sur vos propres réservations";
        }
        return null;
    }

    private String verifierHoraires(Reservation reservation) {
        if (reservation.getDate() == null || reservation.getHeureDebut() == null || reservation.getHeureFin() == null) {
            return "La date et les horaires sont obligatoires";
        }
        if (!reservation.getHeureDebut().before(reservation.getHeureFin())) {
            return "L'heure de fin doit être après l'heure de début";
        }
        return null;
    }

    private String nomPourJournal() {
        if (utilisateur == null) {
            return "anonyme";
        }
        return utilisateur.getEmail();
    }

    private void journaliser(Request requete, Response reponse) {
        String operation = requete.getAction();
        String qui = nomPourJournal();
        if (Request.AUTHENTIFIER.equals(operation) && requete.getDonnees() instanceof String[]) {
            String[] identifiants = (String[]) requete.getDonnees();
            if (identifiants.length == 2 && identifiants[0] != null) qui = identifiants[0];
        }
        String resultat;
        if (reponse.isSucces()) {
            resultat = "succès : " + reponse.getMessage();
        } else {
            resultat = "échec : " + reponse.getMessage();
        }
        Journal.ecrire(qui, operation, resultat);
    }
}
