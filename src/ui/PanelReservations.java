package ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.File;
import java.io.IOException;
import java.sql.Date;
import java.sql.Time;
import java.util.ArrayList;

import javax.swing.Box;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import fichiers.ExportCsv;
import fichiers.Journal;
import fichiers.SauvegardeBinaire;
import modele.Reservation;
import modele.Salle;
import reseau.Request;

public class PanelReservations extends JPanel {

    private static final long serialVersionUID = 1L;

    private FenetrePrincipale fenetre;
    private ArrayList<Reservation> donnees = new ArrayList<Reservation>();
    private ArrayList<Reservation> affichees = new ArrayList<Reservation>();
    private String[] colonnes = { "ID", "Utilisateur", "Salle", "Date", "Début", "Fin", "Motif", "Statut" };
    private DefaultTableModel modele = new DefaultTableModel(colonnes, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int ligne, int colonne) {
            return false;
        }
    };
    private JTable table = new JTable(modele);
    private JTextField champRecherche = new JTextField(20);
    private JLabel labelEtat = new JLabel(" ");
    private JComboBox<Salle> comboSalle = new JComboBox<Salle>();
    private JTextField champDate = new JTextField(10);
    private JTextField champDebut = new JTextField(6);
    private JTextField champFin = new JTextField(6);
    private JTextField champMotif = new JTextField(20);
    private final JButton[] boutonsEdition;

    public PanelReservations(FenetrePrincipale fenetre) {
        super(new BorderLayout(5, 5));
        this.fenetre = fenetre;
        this.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JButton boutonRechercher = new JButton("Rechercher");
        JButton boutonToutAfficher = new JButton("Tout afficher");
        JPanel haut = new JPanel(new FlowLayout(FlowLayout.LEFT));
        haut.add(new JLabel("Recherche :"));
        haut.add(champRecherche);
        haut.add(boutonRechercher);
        haut.add(boutonToutAfficher);
        haut.add(labelEtat);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(0).setMaxWidth(60);

        JPanel formulaire = new JPanel(new FlowLayout(FlowLayout.LEFT));
        formulaire.add(new JLabel("Salle :"));
        formulaire.add(comboSalle);
        formulaire.add(new JLabel("Date (aaaa-mm-jj) :"));
        formulaire.add(champDate);
        formulaire.add(new JLabel("Début (hh:mm) :"));
        formulaire.add(champDebut);
        formulaire.add(new JLabel("Fin (hh:mm) :"));
        formulaire.add(champFin);

        JPanel ligneMotif = new JPanel(new FlowLayout(FlowLayout.LEFT));
        ligneMotif.add(new JLabel("Motif :"));
        champMotif.setColumns(50);
        ligneMotif.add(champMotif);

        JButton boutonAjouter = new JButton("Ajouter");
        JButton boutonModifier = new JButton("Modifier");
        JButton boutonAnnuler = new JButton("Annuler la réservation");
        JButton boutonSupprimer = new JButton("Supprimer");
        boutonsEdition = new JButton[] { boutonAjouter, boutonModifier, boutonAnnuler, boutonSupprimer };
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.add(boutonAjouter);
        actions.add(boutonModifier);
        actions.add(boutonAnnuler);
        actions.add(boutonSupprimer);

        JButton boutonCsv = new JButton("Exporter en CSV");
        JButton boutonSauvegarder = new JButton("Sauvegarder (binaire)");
        JButton boutonCharger = new JButton("Charger la sauvegarde");
        JPanel fichiers = new JPanel(new FlowLayout(FlowLayout.LEFT));
        fichiers.add(boutonCsv);
        fichiers.add(boutonSauvegarder);
        fichiers.add(boutonCharger);

        Box bas = Box.createVerticalBox();
        bas.add(formulaire);
        bas.add(ligneMotif);
        bas.add(actions);
        bas.add(fichiers);

        this.add(haut, BorderLayout.NORTH);
        this.add(new JScrollPane(table), BorderLayout.CENTER);
        this.add(bas, BorderLayout.SOUTH);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                remplirFormulaire();
            }
        });
        boutonRechercher.addActionListener(e -> appliquerFiltre());
        champRecherche.addActionListener(e -> appliquerFiltre());
        boutonToutAfficher.addActionListener(e -> {
            champRecherche.setText("");
            appliquerFiltre();
        });
        boutonAjouter.addActionListener(e -> ajouter());
        boutonModifier.addActionListener(e -> modifier());
        boutonAnnuler.addActionListener(e -> annuler());
        boutonSupprimer.addActionListener(e -> supprimer());
        boutonCsv.addActionListener(e -> exporterCsv());
        boutonSauvegarder.addActionListener(e -> sauvegarder());
        boutonCharger.addActionListener(e -> charger());
    }

    public void afficher(ArrayList<Salle> salles, ArrayList<Reservation> reservations) {
        comboSalle.removeAllItems();
        for (Salle s : salles) {
            comboSalle.addItem(s);
        }
        donnees = reservations;
        for (JButton bouton : boutonsEdition) bouton.setEnabled(true);
        labelEtat.setText(" ");
        appliquerFiltre();
    }

    private void appliquerFiltre() {
        String texte = champRecherche.getText().trim().toLowerCase();
        affichees = new ArrayList<Reservation>();
        modele.setRowCount(0);
        for (Reservation r : donnees) {
            String contenu = (r.getNomUtilisateur() + " " + r.getNomSalle() + " " + r.getDate() + " " + r.getMotif()
                    + " " + r.getStatut()).toLowerCase();
            if (texte.isEmpty() || contenu.contains(texte)) {
                affichees.add(r);
                modele.addRow(new Object[] { r.getId(), r.getNomUtilisateur(), r.getNomSalle(), r.getDate(),
                        heure(r.getHeureDebut()), heure(r.getHeureFin()), r.getMotif(), r.getStatut() });
            }
        }
    }

    private String heure(Time temps) {
        return temps.toString().substring(0, 5);
    }

    private void remplirFormulaire() {
        int ligne = table.getSelectedRow();
        if (ligne < 0) {
            return;
        }
        Reservation r = affichees.get(ligne);
        for (int i = 0; i < comboSalle.getItemCount(); i++) {
            if (comboSalle.getItemAt(i).getId() == r.getIdSalle()) {
                comboSalle.setSelectedIndex(i);
            }
        }
        champDate.setText(r.getDate().toString());
        champDebut.setText(heure(r.getHeureDebut()));
        champFin.setText(heure(r.getHeureFin()));
        champMotif.setText(r.getMotif());
    }

    private void viderFormulaire() {
        champDate.setText("");
        champDebut.setText("");
        champFin.setText("");
        champMotif.setText("");
        table.clearSelection();
    }

    private Time lireHeure(String texte) {
        String valeur = texte.trim();
        if (valeur.length() == 5) {
            valeur = valeur + ":00";
        }
        return Time.valueOf(valeur);
    }

    private Reservation lireFormulaire() {
        Salle salle = (Salle) comboSalle.getSelectedItem();
        if (salle == null) {
            fenetre.erreur("Choisissez une salle");
            return null;
        }
        try {
            Reservation r = new Reservation(salle.getId(), Date.valueOf(champDate.getText().trim()),
                    lireHeure(champDebut.getText()), lireHeure(champFin.getText()), champMotif.getText().trim());
            return r;
        } catch (IllegalArgumentException e) {
            fenetre.erreur("Date (aaaa-mm-jj) ou heure (hh:mm) invalide");
            return null;
        }
    }

    private Reservation reservationSelectionnee() {
        int ligne = table.getSelectedRow();
        if (ligne < 0) {
            fenetre.erreur("Sélectionnez d'abord une réservation dans le tableau");
            return null;
        }
        return affichees.get(ligne);
    }

    private void ajouter() {
        Reservation r = lireFormulaire();
        if (r == null) {
            return;
        }
        fenetre.envoyer(new Request(Request.AJOUTER_RESERVATION, r), reponse -> {
            fenetre.informer(reponse);
            if (reponse.isSucces()) {
                viderFormulaire();
            }
            fenetre.actualiser();
        });
    }

    private void modifier() {
        Reservation choisie = reservationSelectionnee();
        if (choisie == null) {
            return;
        }
        Reservation r = lireFormulaire();
        if (r == null) {
            return;
        }
        r.setId(choisie.getId());
        fenetre.envoyer(new Request(Request.MODIFIER_RESERVATION, r), reponse -> {
            fenetre.informer(reponse);
            fenetre.actualiser();
        });
    }

    private void annuler() {
        Reservation choisie = reservationSelectionnee();
        if (choisie == null) {
            return;
        }
        int choix = JOptionPane.showConfirmDialog(this, "Annuler la réservation n° " + choisie.getId() + " ?",
                "Confirmation", JOptionPane.YES_NO_OPTION);
        if (choix != JOptionPane.YES_OPTION) {
            return;
        }
        fenetre.envoyer(new Request(Request.ANNULER_RESERVATION, choisie.getId()), reponse -> {
            fenetre.informer(reponse);
            fenetre.actualiser();
        });
    }

    private void supprimer() {
        Reservation choisie = reservationSelectionnee();
        if (choisie == null) {
            return;
        }
        int choix = JOptionPane.showConfirmDialog(this, "Supprimer définitivement la réservation n° " + choisie.getId() + " ?",
                "Confirmation", JOptionPane.YES_NO_OPTION);
        if (choix != JOptionPane.YES_OPTION) {
            return;
        }
        fenetre.envoyer(new Request(Request.SUPPRIMER_RESERVATION, choisie.getId()), reponse -> {
            fenetre.informer(reponse);
            if (reponse.isSucces()) {
                viderFormulaire();
            }
            fenetre.actualiser();
        });
    }

    private void exporterCsv() {
        JFileChooser dialogue = new JFileChooser(new File("."));
        dialogue.setSelectedFile(new File("reservations.csv"));
        if (dialogue.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File fichier = dialogue.getSelectedFile();
        String utilisateur = fenetre.getUtilisateur().getEmail();
        try {
            ExportCsv.exporter(affichees, fichier);
            Journal.ecrire(utilisateur, "EXPORT_CSV", "succès : " + fichier.getName() + " (" + affichees.size() + " lignes)");
            JOptionPane.showMessageDialog(this, "Export terminé : " + fichier.getName(), "Information",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException e) {
            Journal.ecrire(utilisateur, "EXPORT_CSV", "échec : " + e.getMessage());
            fenetre.erreur("Export impossible : " + e.getMessage());
        }
    }

    private void sauvegarder() {
        JFileChooser dialogue = new JFileChooser(new File("."));
        dialogue.setSelectedFile(new File("reservations.dat"));
        if (dialogue.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File fichier = dialogue.getSelectedFile();
        String utilisateur = fenetre.getUtilisateur().getEmail();
        try {
            SauvegardeBinaire.sauvegarder(donnees, fichier);
            Journal.ecrire(utilisateur, "SAUVEGARDE_BINAIRE", "succès : " + fichier.getName() + " (" + donnees.size() + " réservations)");
            JOptionPane.showMessageDialog(this, "Sauvegarde terminée : " + fichier.getName(), "Information",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException e) {
            Journal.ecrire(utilisateur, "SAUVEGARDE_BINAIRE", "échec : " + e.getMessage());
            fenetre.erreur("Sauvegarde impossible : " + e.getMessage());
        }
    }

    private void charger() {
        JFileChooser dialogue = new JFileChooser(new File("."));
        if (dialogue.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File fichier = dialogue.getSelectedFile();
        String utilisateur = fenetre.getUtilisateur().getEmail();
        try {
            donnees = SauvegardeBinaire.charger(fichier);
            for (JButton bouton : boutonsEdition) bouton.setEnabled(false);
            Journal.ecrire(utilisateur, "LECTURE_SAUVEGARDE", "succès : " + fichier.getName() + " (" + donnees.size() + " réservations)");
            labelEtat.setText("Sauvegarde affichée : " + fichier.getName() + " (cliquez sur Actualiser pour revenir au serveur)");
            appliquerFiltre();
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            Journal.ecrire(utilisateur, "LECTURE_SAUVEGARDE", "échec : " + e.getMessage());
            fenetre.erreur("Lecture impossible : " + e.getMessage());
        }
    }
}
