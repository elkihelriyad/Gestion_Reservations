package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import modele.Salle;

public class SalleDao {

    public List<Salle> lister() throws SQLException {
        List<Salle> salles = new ArrayList<Salle>();
        String sql = "SELECT id, nom, type, capacite, disponible FROM Salle ORDER BY nom";
        try (Connection connexion = DatabaseConnection.getConnection();
                Statement requete = connexion.createStatement();
                ResultSet resultat = requete.executeQuery(sql)) {
            while (resultat.next()) {
                salles.add(new Salle(resultat.getInt("id"), resultat.getString("nom"),
                        resultat.getString("type"), resultat.getInt("capacite"),
                        resultat.getBoolean("disponible")));
            }
        }
        return salles;
    }

    public void ajouter(Salle salle) throws SQLException {
        String sql = "INSERT INTO Salle (nom, type, capacite, disponible) VALUES (?, ?, ?, ?)";
        try (Connection connexion = DatabaseConnection.getConnection();
                PreparedStatement requete = connexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            requete.setString(1, salle.getNom());
            requete.setString(2, salle.getType());
            requete.setInt(3, salle.getCapacite());
            requete.setBoolean(4, salle.isDisponible());
            requete.executeUpdate();
            try (ResultSet cles = requete.getGeneratedKeys()) {
                if (cles.next()) {
                    salle.setId(cles.getInt(1));
                }
            }
        }
    }

    public boolean modifier(Salle salle) throws SQLException {
        String sql = "UPDATE Salle SET nom = ?, type = ?, capacite = ?, disponible = ? WHERE id = ?";
        try (Connection connexion = DatabaseConnection.getConnection();
                PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setString(1, salle.getNom());
            requete.setString(2, salle.getType());
            requete.setInt(3, salle.getCapacite());
            requete.setBoolean(4, salle.isDisponible());
            requete.setInt(5, salle.getId());
            return requete.executeUpdate() > 0;
        }
    }

    public boolean supprimer(int id) throws SQLException {
        String sql = "DELETE FROM Salle WHERE id = ?";
        try (Connection connexion = DatabaseConnection.getConnection();
                PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setInt(1, id);
            return requete.executeUpdate() > 0;
        }
    }
}
