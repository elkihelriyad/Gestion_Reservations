package ui;

import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import modele.Utilisateur;
import reseau.ReservationClient;
import reseau.ReservationServer;
import reseau.Request;
import reseau.Response;

public class FenetreAuthentification extends JFrame implements ActionListener {

    private static final long serialVersionUID = 1L;

    private String hote;
    private JTextField champEmail = new JTextField(20);
    private JPasswordField champMotDePasse = new JPasswordField(20);
    private JButton boutonConnexion = new JButton("Se connecter");
    private JLabel labelMessage = new JLabel(" ", SwingConstants.CENTER);

    public FenetreAuthentification(String hote) {
        super("Authentification");
        this.hote = hote;

        JLabel titre = new JLabel("Gestion des réservations de salles", SwingConstants.CENTER);
        titre.setFont(new Font("SansSerif", Font.BOLD, 16));

        JPanel formulaire = new JPanel(new GridLayout(2, 2, 8, 8));
        formulaire.add(new JLabel("Email :"));
        formulaire.add(champEmail);
        formulaire.add(new JLabel("Mot de passe :"));
        formulaire.add(champMotDePasse);

        JPanel bas = new JPanel(new GridLayout(2, 1, 5, 5));
        bas.add(boutonConnexion);
        bas.add(labelMessage);

        JPanel contenu = new JPanel(new BorderLayout(10, 15));
        contenu.setBorder(BorderFactory.createEmptyBorder(20, 25, 20, 25));
        contenu.add(titre, BorderLayout.NORTH);
        contenu.add(formulaire, BorderLayout.CENTER);
        contenu.add(bas, BorderLayout.SOUTH);
        this.setContentPane(contenu);

        boutonConnexion.addActionListener(this);
        champMotDePasse.addActionListener(this);
        this.getRootPane().setDefaultButton(boutonConnexion);

        this.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        this.pack();
        this.setResizable(false);
        this.setLocationRelativeTo(null);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (!boutonConnexion.isEnabled()) return;
        final String email = champEmail.getText().trim();
        final String motDePasse = new String(champMotDePasse.getPassword());
        if (email.isEmpty() || motDePasse.isEmpty()) {
            labelMessage.setText("Veuillez remplir tous les champs");
            return;
        }
        boutonConnexion.setEnabled(false);
        labelMessage.setText("Connexion en cours...");
        SwingWorker<Object[], Void> tache = new SwingWorker<Object[], Void>() {
            @Override
            protected Object[] doInBackground() throws Exception {
                ReservationClient client = new ReservationClient(hote, ReservationServer.PORT);
                Response reponse = client.envoyer(new Request(Request.AUTHENTIFIER, new String[] { email, motDePasse }));
                if (!reponse.isSucces()) {
                    client.fermer();
                }
                return new Object[] { client, reponse };
            }

            @Override
            protected void done() {
                try {
                    Object[] resultat = get();
                    ReservationClient client = (ReservationClient) resultat[0];
                    Response reponse = (Response) resultat[1];
                    if (reponse.isSucces()) {
                        Utilisateur utilisateur = (Utilisateur) reponse.getDonnees();
                        new FenetrePrincipale(client, utilisateur).setVisible(true);
                        dispose();
                    } else {
                        labelMessage.setText(reponse.getMessage());
                        champMotDePasse.setText("");
                        boutonConnexion.setEnabled(true);
                    }
                } catch (Exception ex) {
                    labelMessage.setText("Serveur injoignable (" + hote + ":" + ReservationServer.PORT + ")");
                    boutonConnexion.setEnabled(true);
                }
            }
        };
        tache.execute();
    }

    public static void main(String[] args) {
        final String hote;
        if (args.length > 0) {
            hote = args[0];
        } else {
            hote = "localhost";
        }
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                new FenetreAuthentification(hote).setVisible(true);
            }
        });
    }
}
