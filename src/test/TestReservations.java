package test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.sql.Date;
import java.sql.Time;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import fichiers.ExportCsv;
import fichiers.SauvegardeBinaire;
import modele.Reservation;
import modele.Salle;
import reseau.Request;
import reseau.ReservationClient;
import reseau.ReservationServer;
import reseau.Response;

public class TestReservations {

    private static final String HOTE = "localhost";
    private static final String DATE_TEST = "2031-05-20";
    private static int reussis = 0;
    private static int echoues = 0;
    private static final Object depart = new Object();
    private static boolean partir = false;

    public static void main(String[] args) throws Exception {
        testAuthentification();
        testCrudReservations();
        testCrudSalles();
        testClientsSimultanes();
        testReservationsConcurrentes();
        testFichiers();
        System.out.println();
        System.out.println("Tests réussis : " + reussis + " / " + (reussis + echoues));
        System.out.println("Test 5 (perte de connexion) : arrêtez le serveur pendant qu'un client est ouvert,");
        System.out.println("puis cliquez sur Actualiser : un message s'affiche et la fenêtre d'authentification revient.");
        if (echoues > 0) {
            System.exit(1);
        }
    }

    private static void verifier(String nom, boolean condition) {
        if (condition) {
            reussis++;
            System.out.println("[OK]     " + nom);
        } else {
            echoues++;
            System.out.println("[ECHEC]  " + nom);
        }
    }

    private static ReservationClient connecter(String email, String motDePasse) throws IOException {
        ReservationClient client = new ReservationClient(HOTE, ReservationServer.PORT);
        Response reponse = client.envoyer(new Request(Request.AUTHENTIFIER, new String[] { email, motDePasse }));
        if (!reponse.isSucces()) {
            client.fermer();
            return null;
        }
        return client;
    }

    private static Salle premiereSalleDisponible(ReservationClient client, int rang) throws IOException {
        Response reponse = client.envoyer(new Request(Request.LISTER_SALLES, null));
        List<Salle> disponibles = new ArrayList<Salle>();
        for (Salle s : (Salle[]) reponse.getDonnees()) {
            if (s.isDisponible()) {
                disponibles.add(s);
            }
        }
        return disponibles.get(rang);
    }

    private static Reservation creer(int idSalle, String debut, String fin, String motif) {
        return new Reservation(idSalle, Date.valueOf(DATE_TEST), Time.valueOf(debut), Time.valueOf(fin), motif);
    }

    private static void testAuthentification() throws Exception {
        System.out.println("--- Test 1 : authentification ---");
        verifier("Mot de passe incorrect refusé", connecter("riyad@ensa.ma", "faux") == null);
        verifier("Email inconnu refusé", connecter("inconnu@ensa.ma", "riyad2026") == null);
        ReservationClient client = connecter("riyad@ensa.ma", "riyad2026");
        verifier("Utilisateur valide accepté", client != null);
        if (client != null) {
            client.fermer();
        }
        ReservationClient admin = connecter("admin@ensa.ma", "riyad-admin26");
        verifier("Administrateur accepté", admin != null);
        if (admin != null) {
            admin.fermer();
        }
    }

    private static void testCrudReservations() throws Exception {
        System.out.println("--- Test 1 : CRUD des réservations ---");
        ReservationClient client = connecter("riyad@ensa.ma", "riyad2026");
        Salle salle = premiereSalleDisponible(client, 0);

        Response ajout = client.envoyer(new Request(Request.AJOUTER_RESERVATION, creer(salle.getId(), "10:00:00", "12:00:00", "Test CRUD")));
        verifier("Ajout d'une réservation", ajout.isSucces());
        int id = ((Reservation) ajout.getDonnees()).getId();

        Reservation lue = trouver(client, id);
        verifier("Consultation de la réservation ajoutée", lue != null && "Test CRUD".equals(lue.getMotif()));

        Reservation modifiee = creer(salle.getId(), "10:00:00", "11:00:00", "Test modifié");
        modifiee.setId(id);
        Response modification = client.envoyer(new Request(Request.MODIFIER_RESERVATION, modifiee));
        lue = trouver(client, id);
        verifier("Modification de la réservation", modification.isSucces() && lue != null && "Test modifié".equals(lue.getMotif()));

        Response sansHoraire = client.envoyer(new Request(Request.AJOUTER_RESERVATION, creer(salle.getId(), "15:00:00", "14:00:00", "Horaire invalide")));
        verifier("Horaires invalides refusés", !sansHoraire.isSucces());

        ReservationClient autre = connecter("sara@ensa.ma", "sara123");
        Response interdit = autre.envoyer(new Request(Request.SUPPRIMER_RESERVATION, id));
        verifier("Un autre utilisateur ne peut pas supprimer la réservation", !interdit.isSucces());
        autre.fermer();

        Response annulation = client.envoyer(new Request(Request.ANNULER_RESERVATION, id));
        lue = trouver(client, id);
        verifier("Annulation de la réservation", annulation.isSucces() && lue != null && Reservation.ANNULEE.equals(lue.getStatut()));

        Response suppression = client.envoyer(new Request(Request.SUPPRIMER_RESERVATION, id));
        verifier("Suppression de la réservation", suppression.isSucces() && trouver(client, id) == null);
        client.fermer();
    }

    private static Reservation trouver(ReservationClient client, int id) throws IOException {
        Response reponse = client.envoyer(new Request(Request.LISTER_RESERVATIONS, null));
        for (Reservation r : (Reservation[]) reponse.getDonnees()) {
            if (r.getId() == id) {
                return r;
            }
        }
        return null;
    }

    private static void testCrudSalles() throws Exception {
        System.out.println("--- Test 1 : gestion des salles (administrateur) ---");
        ReservationClient utilisateur = connecter("riyad@ensa.ma", "riyad2026");
        Response refus = utilisateur.envoyer(new Request(Request.AJOUTER_SALLE, new Salle("Salle interdite", "Cours", 10, true)));
        verifier("Un utilisateur simple ne peut pas ajouter de salle", !refus.isSucces());
        utilisateur.fermer();

        ReservationClient admin = connecter("admin@ensa.ma", "riyad-admin26");
        Response ajout = admin.envoyer(new Request(Request.AJOUTER_SALLE, new Salle("Salle Test", "Cours", 20, true)));
        verifier("Ajout d'une salle", ajout.isSucces());
        Salle salle = (Salle) ajout.getDonnees();
        salle.setCapacite(35);
        Response modification = admin.envoyer(new Request(Request.MODIFIER_SALLE, salle));
        verifier("Modification d'une salle", modification.isSucces());
        Response suppression = admin.envoyer(new Request(Request.SUPPRIMER_SALLE, salle.getId()));
        verifier("Suppression d'une salle", suppression.isSucces());
        Salle utilisee = premiereSalleDisponible(admin, 0);
        Response impossible = admin.envoyer(new Request(Request.SUPPRIMER_SALLE, utilisee.getId()));
        verifier("Suppression refusée si la salle a des réservations", !impossible.isSucces());
        admin.fermer();
    }

    private static void testClientsSimultanes() throws Exception {
        System.out.println("--- Test 2 : trois clients simultanés ---");
        final String[][] comptes = { { "admin@ensa.ma", "riyad-admin26" }, { "riyad@ensa.ma", "riyad2026" },
                { "sara@ensa.ma", "sara123" } };
        final boolean[] ok = new boolean[comptes.length];
        Thread[] threads = new Thread[comptes.length];
        for (int i = 0; i < comptes.length; i++) {
            final int numero = i;
            threads[i] = new Thread(() -> {
                try {
                    ReservationClient client = connecter(comptes[numero][0], comptes[numero][1]);
                    boolean tout = client != null;
                    for (int n = 0; n < 20 && tout; n++) {
                        tout = client.envoyer(new Request(Request.LISTER_SALLES, null)).isSucces()
                                && client.envoyer(new Request(Request.LISTER_RESERVATIONS, null)).isSucces();
                    }
                    if (client != null) {
                        client.fermer();
                    }
                    ok[numero] = tout;
                } catch (IOException e) {
                    ok[numero] = false;
                }
            });
            threads[i].start();
        }
        for (Thread t : threads) {
            t.join();
        }
        verifier("Les trois clients travaillent en même temps sans erreur", ok[0] && ok[1] && ok[2]);
    }

    private static void testReservationsConcurrentes() throws Exception {
        System.out.println("--- Test 3 : réservations concurrentes de la même salle ---");
        final String[][] comptes = { { "admin@ensa.ma", "riyad-admin26" }, { "riyad@ensa.ma", "riyad2026" },
                { "sara@ensa.ma", "sara123" }, { "youssef@ensa.ma", "youssef123" } };
        ReservationClient lecteur = connecter("admin@ensa.ma", "riyad-admin26");
        final Salle salle = premiereSalleDisponible(lecteur, 1);
        lecteur.fermer();
        final Response[] reponses = new Response[comptes.length];
        final String[] debuts = { "09:00:00", "09:30:00", "10:00:00", "08:00:00" };
        final String[] fins = { "11:00:00", "11:30:00", "12:00:00", "10:15:00" };
        partir = false;
        Thread[] threads = new Thread[comptes.length];
        for (int i = 0; i < comptes.length; i++) {
            final int numero = i;
            threads[i] = new Thread(() -> {
                try {
                    ReservationClient client = connecter(comptes[numero][0], comptes[numero][1]);
                    synchronized (depart) {
                        while (!partir) {
                            depart.wait();
                        }
                    }
                    reponses[numero] = client.envoyer(new Request(Request.AJOUTER_RESERVATION,
                            creer(salle.getId(), debuts[numero], fins[numero], "Concurrence " + numero)));
                    client.fermer();
                } catch (IOException | InterruptedException e) {
                    reponses[numero] = null;
                }
            });
            threads[i].start();
        }
        Thread.sleep(500);
        synchronized (depart) {
            partir = true;
            depart.notifyAll();
        }
        for (Thread t : threads) {
            t.join();
        }
        int succes = 0;
        int indisponibles = 0;
        List<Integer> ids = new ArrayList<Integer>();
        for (Response r : reponses) {
            if (r != null && r.isSucces()) {
                succes++;
                ids.add(((Reservation) r.getDonnees()).getId());
            } else if (r != null && r.getMessage().contains("indisponible")) {
                indisponibles++;
            }
        }
        System.out.println("         " + succes + " réservation(s) acceptée(s), " + indisponibles + " refus pour indisponibilité");
        verifier("Un seul client obtient la réservation", succes == 1);
        verifier("Les autres reçoivent un message d'indisponibilité", indisponibles == comptes.length - 1);
        ReservationClient nettoyage = connecter("admin@ensa.ma", "riyad-admin26");
        for (int id : ids) {
            nettoyage.envoyer(new Request(Request.SUPPRIMER_RESERVATION, id));
        }
        nettoyage.fermer();
    }

    private static void testFichiers() throws Exception {
        System.out.println("--- Test 4 : fichiers (logs, CSV, sérialisation) ---");
        ReservationClient client = connecter("admin@ensa.ma", "riyad-admin26");
        Response reponse = client.envoyer(new Request(Request.LISTER_RESERVATIONS, null));
        client.fermer();
        ArrayList<Reservation> reservations = new ArrayList<Reservation>(Arrays.asList((Reservation[]) reponse.getDonnees()));

        File csv = new File("test_export.csv");
        ExportCsv.exporter(reservations, csv);
        List<String> lignes = Files.readAllLines(csv.toPath());
        verifier("Fichier CSV généré avec en-tête et une ligne par réservation", csv.exists() && lignes.size() == reservations.size() + 1);

        File binaire = new File("test_sauvegarde.dat");
        SauvegardeBinaire.sauvegarder(reservations, binaire);
        ArrayList<Reservation> relues = SauvegardeBinaire.charger(binaire);
        boolean identiques = relues.size() == reservations.size();
        for (int i = 0; identiques && i < relues.size(); i++) {
            identiques = relues.get(i).getId() == reservations.get(i).getId()
                    && relues.get(i).getDate().equals(reservations.get(i).getDate());
        }
        verifier("Sauvegarde binaire relue à l'identique", identiques);

        File journal = new File("logs.txt");
        verifier("Fichier logs.txt généré et non vide", journal.exists() && journal.length() > 0);
        csv.delete();
        binaire.delete();
    }
}
