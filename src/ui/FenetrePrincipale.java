package ui;

import java.awt.BorderLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.Arrays;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JTabbedPane;
import javax.swing.JToolBar;
import javax.swing.SwingWorker;

import modele.Reservation;
import modele.Salle;
import modele.Utilisateur;
import reseau.ReservationClient;
import reseau.Request;
import reseau.Response;

public class FenetrePrincipale extends JFrame {

    private static final long serialVersionUID = 1L;

    public interface SuiteReponse {
        void traiter(Response reponse);
    }

    private ReservationClient client;
    private Utilisateur utilisateur;
    private boolean deconnecte = false;
    private PanelTableauBord panelTableauBord;
    private PanelReservations panelReservations;
    private PanelSalles panelSalles;

    public FenetrePrincipale(ReservationClient client, Utilisateur utilisateur) {
        super("Gestion des réservations - " + utilisateur.getNom() + " (" + utilisateur.getRole() + ")");
        this.client = client;
        this.utilisateur = utilisateur;

        panelTableauBord = new PanelTableauBord(utilisateur);
        panelReservations = new PanelReservations(this);
        panelSalles = new PanelSalles(this);

        JTabbedPane onglets = new JTabbedPane(JTabbedPane.TOP);
        onglets.addTab("Tableau de bord", panelTableauBord);
        onglets.addTab("Réservations", panelReservations);
        if (utilisateur.estAdmin()) {
            onglets.addTab("Administration des salles", panelSalles);
        } else {
            onglets.addTab("Salles", panelSalles);
        }

        JButton boutonActualiser = new JButton("Actualiser");
        JButton boutonDeconnexion = new JButton("Déconnexion");
        boutonActualiser.addActionListener(e -> actualiser());
        boutonDeconnexion.addActionListener(e -> deconnecter());

        JToolBar barre = new JToolBar();
        barre.setFloatable(false);
        barre.add(boutonActualiser);
        barre.addSeparator();
        barre.add(boutonDeconnexion);
        barre.addSeparator();
        barre.add(new JLabel("Connecté : " + utilisateur.getEmail()));

        this.add(barre, BorderLayout.PAGE_START);
        this.add(onglets, BorderLayout.CENTER);

        this.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        this.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                FenetrePrincipale.this.client.fermer();
            }
        });
        this.setSize(1050, 680);
        this.setLocationRelativeTo(null);

        actualiser();
    }

    public Utilisateur getUtilisateur() {
        return utilisateur;
    }

    public void envoyer(Request requete, SuiteReponse suite) {
        SwingWorker<Response, Void> tache = new SwingWorker<Response, Void>() {
            @Override
            protected Response doInBackground() throws Exception {
                return client.envoyer(requete);
            }

            @Override
            protected void done() {
                if (deconnecte) return;
                Response reponse;
                try {
                    reponse = get();
                } catch (Exception e) {
                    connexionPerdue();
                    return;
                }
                suite.traiter(reponse);
            }
        };
        tache.execute();
    }

    public void actualiser() {
        envoyer(new Request(Request.LISTER_SALLES, null), reponseSalles -> {
            if (!reponseSalles.isSucces()) {
                erreur(reponseSalles.getMessage());
                return;
            }
            ArrayList<Salle> salles = new ArrayList<Salle>(Arrays.asList((Salle[]) reponseSalles.getDonnees()));
            envoyer(new Request(Request.LISTER_RESERVATIONS, null), reponseReservations -> {
                if (!reponseReservations.isSucces()) {
                    erreur(reponseReservations.getMessage());
                    return;
                }
                ArrayList<Reservation> reservations = new ArrayList<Reservation>(
                        Arrays.asList((Reservation[]) reponseReservations.getDonnees()));
                panelTableauBord.afficher(salles, reservations);
                panelReservations.afficher(salles, reservations);
                panelSalles.afficher(salles);
            });
        });
    }

    public void informer(Response reponse) {
        if (reponse.isSucces()) {
            JOptionPane.showMessageDialog(this, reponse.getMessage(), "Information", JOptionPane.INFORMATION_MESSAGE);
        } else {
            erreur(reponse.getMessage());
        }
    }

    public void erreur(String message) {
        JOptionPane.showMessageDialog(this, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }

    private void connexionPerdue() {
        if (deconnecte) {
            return;
        }
        deconnecte = true;
        client.fermer();
        JOptionPane.showMessageDialog(this,
                "La connexion avec le serveur a été perdue.\nRetour à la fenêtre d'authentification.",
                "Connexion perdue", JOptionPane.ERROR_MESSAGE);
        retournerAuthentification();
    }

    private void deconnecter() {
        deconnecte = true;
        client.fermer();
        retournerAuthentification();
    }

    private void retournerAuthentification() {
        new FenetreAuthentification(client.getHote()).setVisible(true);
        dispose();
    }
}
