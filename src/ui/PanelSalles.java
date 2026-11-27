package ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import modele.Salle;
import reseau.Request;

public class PanelSalles extends JPanel {

    private static final long serialVersionUID = 1L;

    private FenetrePrincipale fenetre;
    private ArrayList<Salle> salles = new ArrayList<Salle>();
    private String[] colonnes = { "ID", "Nom", "Type", "Capacité", "Disponible" };
    private DefaultTableModel modele = new DefaultTableModel(colonnes, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int ligne, int colonne) {
            return false;
        }
    };
    private JTable table = new JTable(modele);
    private JTextField champNom = new JTextField(15);
    private JTextField champType = new JTextField(12);
    private JTextField champCapacite = new JTextField(5);
    private JCheckBox caseDisponible = new JCheckBox("Disponible", true);

    public PanelSalles(FenetrePrincipale fenetre) {
        super(new BorderLayout(5, 5));
        this.fenetre = fenetre;
        this.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(0).setMaxWidth(60);
        this.add(new JScrollPane(table), BorderLayout.CENTER);

        if (fenetre.getUtilisateur().estAdmin()) {
            JButton boutonAjouter = new JButton("Ajouter");
            JButton boutonModifier = new JButton("Modifier");
            JButton boutonSupprimer = new JButton("Supprimer");

            JPanel bas = new JPanel(new FlowLayout(FlowLayout.LEFT));
            bas.add(new JLabel("Nom :"));
            bas.add(champNom);
            bas.add(new JLabel("Type :"));
            bas.add(champType);
            bas.add(new JLabel("Capacité :"));
            bas.add(champCapacite);
            bas.add(caseDisponible);
            bas.add(boutonAjouter);
            bas.add(boutonModifier);
            bas.add(boutonSupprimer);
            this.add(bas, BorderLayout.SOUTH);

            table.getSelectionModel().addListSelectionListener(e -> {
                if (!e.getValueIsAdjusting()) {
                    remplirFormulaire();
                }
            });
            boutonAjouter.addActionListener(e -> ajouter());
            boutonModifier.addActionListener(e -> modifier());
            boutonSupprimer.addActionListener(e -> supprimer());
        }
    }

    public void afficher(ArrayList<Salle> liste) {
        salles = liste;
        modele.setRowCount(0);
        for (Salle s : salles) {
            String etat = s.isDisponible() ? "Oui" : "Non";
            modele.addRow(new Object[] { s.getId(), s.getNom(), s.getType(), s.getCapacite(), etat });
        }
    }

    private void remplirFormulaire() {
        int ligne = table.getSelectedRow();
        if (ligne < 0) {
            return;
        }
        Salle s = salles.get(ligne);
        champNom.setText(s.getNom());
        champType.setText(s.getType());
        champCapacite.setText(String.valueOf(s.getCapacite()));
        caseDisponible.setSelected(s.isDisponible());
    }

    private void viderFormulaire() {
        champNom.setText("");
        champType.setText("");
        champCapacite.setText("");
        caseDisponible.setSelected(true);
        table.clearSelection();
    }

    private Salle lireFormulaire() {
        try {
            int capacite = Integer.parseInt(champCapacite.getText().trim());
            return new Salle(champNom.getText().trim(), champType.getText().trim(), capacite,
                    caseDisponible.isSelected());
        } catch (NumberFormatException e) {
            fenetre.erreur("La capacité doit être un nombre entier");
            return null;
        }
    }

    private Salle salleSelectionnee() {
        int ligne = table.getSelectedRow();
        if (ligne < 0) {
            fenetre.erreur("Sélectionnez d'abord une salle dans le tableau");
            return null;
        }
        return salles.get(ligne);
    }

    private void ajouter() {
        Salle s = lireFormulaire();
        if (s == null) {
            return;
        }
        fenetre.envoyer(new Request(Request.AJOUTER_SALLE, s), reponse -> {
            fenetre.informer(reponse);
            if (reponse.isSucces()) {
                viderFormulaire();
            }
            fenetre.actualiser();
        });
    }

    private void modifier() {
        Salle choisie = salleSelectionnee();
        if (choisie == null) {
            return;
        }
        Salle s = lireFormulaire();
        if (s == null) {
            return;
        }
        s.setId(choisie.getId());
        fenetre.envoyer(new Request(Request.MODIFIER_SALLE, s), reponse -> {
            fenetre.informer(reponse);
            fenetre.actualiser();
        });
    }

    private void supprimer() {
        Salle choisie = salleSelectionnee();
        if (choisie == null) {
            return;
        }
        int choix = JOptionPane.showConfirmDialog(this, "Supprimer la salle " + choisie.getNom() + " ?",
                "Confirmation", JOptionPane.YES_NO_OPTION);
        if (choix != JOptionPane.YES_OPTION) {
            return;
        }
        fenetre.envoyer(new Request(Request.SUPPRIMER_SALLE, choisie.getId()), reponse -> {
            fenetre.informer(reponse);
            if (reponse.isSucces()) {
                viderFormulaire();
            }
            fenetre.actualiser();
        });
    }
}
