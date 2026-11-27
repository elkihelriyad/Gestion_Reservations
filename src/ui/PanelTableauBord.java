package ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.sql.Date;
import java.util.ArrayList;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

import modele.Reservation;
import modele.Salle;
import modele.Utilisateur;

public class PanelTableauBord extends JPanel {

    private static final long serialVersionUID = 1L;

    private Utilisateur utilisateur;
    private JLabel totalReservations = new JLabel("0", SwingConstants.CENTER);
    private JLabel reservationsConfirmees = new JLabel("0", SwingConstants.CENTER);
    private JLabel reservationsAnnulees = new JLabel("0", SwingConstants.CENTER);
    private JLabel reservationsAujourdhui = new JLabel("0", SwingConstants.CENTER);
    private JLabel mesReservations = new JLabel("0", SwingConstants.CENTER);
    private JLabel totalSalles = new JLabel("0", SwingConstants.CENTER);
    private JLabel sallesDisponibles = new JLabel("0", SwingConstants.CENTER);
    private JLabel sallesIndisponibles = new JLabel("0", SwingConstants.CENTER);
    private String[] colonnes = { "Salle", "Type", "Capacité", "Disponible", "Réservations confirmées" };
    private DefaultTableModel modele = new DefaultTableModel(colonnes, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int ligne, int colonne) {
            return false;
        }
    };

    public PanelTableauBord(Utilisateur utilisateur) {
        super(new BorderLayout(10, 10));
        this.utilisateur = utilisateur;
        this.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel cartes = new JPanel(new GridLayout(2, 4, 10, 10));
        cartes.add(creerCarte("Réservations", totalReservations));
        cartes.add(creerCarte("Confirmées", reservationsConfirmees));
        cartes.add(creerCarte("Annulées", reservationsAnnulees));
        cartes.add(creerCarte("Aujourd'hui", reservationsAujourdhui));
        cartes.add(creerCarte("Mes réservations", mesReservations));
        cartes.add(creerCarte("Salles", totalSalles));
        cartes.add(creerCarte("Salles disponibles", sallesDisponibles));
        cartes.add(creerCarte("Salles indisponibles", sallesIndisponibles));

        JScrollPane defilement = new JScrollPane(new JTable(modele));
        defilement.setBorder(BorderFactory.createTitledBorder("Occupation des salles"));

        cartes.setPreferredSize(new Dimension(800, 200));
        this.add(cartes, BorderLayout.NORTH);
        this.add(defilement, BorderLayout.CENTER);
    }

    private JPanel creerCarte(String titre, JLabel valeur) {
        valeur.setFont(new Font("SansSerif", Font.BOLD, 32));
        JPanel carte = new JPanel(new BorderLayout());
        carte.setBorder(BorderFactory.createTitledBorder(titre));
        carte.add(valeur, BorderLayout.CENTER);
        return carte;
    }

    public void afficher(ArrayList<Salle> salles, ArrayList<Reservation> reservations) {
        String aujourdhui = new Date(System.currentTimeMillis()).toString();
        int confirmees = 0;
        int annulees = 0;
        int duJour = 0;
        int miennes = 0;
        for (Reservation r : reservations) {
            if (Reservation.ANNULEE.equals(r.getStatut())) {
                annulees++;
                continue;
            }
            confirmees++;
            if (r.getDate().toString().equals(aujourdhui)) {
                duJour++;
            }
            if (r.getIdUtilisateur() == utilisateur.getId()) {
                miennes++;
            }
        }
        int disponibles = 0;
        modele.setRowCount(0);
        for (Salle s : salles) {
            if (s.isDisponible()) {
                disponibles++;
            }
            int nombre = 0;
            for (Reservation r : reservations) {
                if (r.getIdSalle() == s.getId() && !Reservation.ANNULEE.equals(r.getStatut())) {
                    nombre++;
                }
            }
            String etat = s.isDisponible() ? "Oui" : "Non";
            modele.addRow(new Object[] { s.getNom(), s.getType(), s.getCapacite(), etat, nombre });
        }
        totalReservations.setText(String.valueOf(reservations.size()));
        reservationsConfirmees.setText(String.valueOf(confirmees));
        reservationsAnnulees.setText(String.valueOf(annulees));
        reservationsAujourdhui.setText(String.valueOf(duJour));
        mesReservations.setText(String.valueOf(miennes));
        totalSalles.setText(String.valueOf(salles.size()));
        sallesDisponibles.setText(String.valueOf(disponibles));
        sallesIndisponibles.setText(String.valueOf(salles.size() - disponibles));
    }
}
