package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import modele.Utilisateur;

public class UtilisateurDao {

    public Utilisateur authentifier(String email, String motDePasse) throws SQLException {
        String sql = "SELECT id, nom, email, role FROM Utilisateur WHERE email = ? AND motDePasse = SHA2(?, 256)";
        try (Connection connexion = DatabaseConnection.getConnection();
                PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setString(1, email);
            requete.setString(2, motDePasse);
            try (ResultSet resultat = requete.executeQuery()) {
                if (resultat.next()) {
                    return new Utilisateur(resultat.getInt("id"), resultat.getString("nom"),
                            resultat.getString("email"), resultat.getString("role"));
                }
            }
        }
        return null;
    }
}
