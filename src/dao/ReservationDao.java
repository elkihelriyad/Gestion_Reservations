package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import modele.Reservation;

public class ReservationDao {

    private static final String SELECTION = "SELECT r.id, r.idUtilisateur, r.idSalle, r.date, r.heureDebut, r.heureFin, "
            + "r.motif, r.statut, u.nom AS nomUtilisateur, s.nom AS nomSalle "
            + "FROM Reservation r JOIN Utilisateur u ON r.idUtilisateur = u.id JOIN Salle s ON r.idSalle = s.id";

    public List<Reservation> lister() throws SQLException {
        List<Reservation> reservations = new ArrayList<Reservation>();
        String sql = SELECTION + " ORDER BY r.date, r.heureDebut";
        try (Connection connexion = DatabaseConnection.getConnection();
                Statement requete = connexion.createStatement();
                ResultSet resultat = requete.executeQuery(sql)) {
            while (resultat.next()) {
                reservations.add(extraire(resultat));
            }
        }
        return reservations;
    }

    public Reservation trouver(int id) throws SQLException {
        String sql = SELECTION + " WHERE r.id = ?";
        try (Connection connexion = DatabaseConnection.getConnection();
                PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setInt(1, id);
            try (ResultSet resultat = requete.executeQuery()) {
                if (resultat.next()) {
                    return extraire(resultat);
                }
            }
        }
        return null;
    }

    public void ajouter(Reservation reservation) throws SQLException, ReservationException {
        String sql = "INSERT INTO Reservation (idUtilisateur, idSalle, date, heureDebut, heureFin, motif, statut) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        Connection connexion = DatabaseConnection.getConnection();
        try {
            connexion.setAutoCommit(false);
            try {
                verifierDisponibilite(connexion, reservation, 0);
                try (PreparedStatement requete = connexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    requete.setInt(1, reservation.getIdUtilisateur());
                    requete.setInt(2, reservation.getIdSalle());
                    requete.setDate(3, reservation.getDate());
                    requete.setTime(4, reservation.getHeureDebut());
                    requete.setTime(5, reservation.getHeureFin());
                    requete.setString(6, reservation.getMotif());
                    requete.setString(7, reservation.getStatut());
                    requete.executeUpdate();
                    try (ResultSet cles = requete.getGeneratedKeys()) {
                        if (cles.next()) {
                            reservation.setId(cles.getInt(1));
                        }
                    }
                }
                connexion.commit();
            } catch (SQLException | ReservationException e) {
                connexion.rollback();
                throw e;
            }
        } finally {
            connexion.close();
        }
    }

    public void modifier(Reservation reservation) throws SQLException, ReservationException {
        String sql = "UPDATE Reservation SET idSalle = ?, date = ?, heureDebut = ?, heureFin = ?, motif = ? WHERE id = ?";
        Connection connexion = DatabaseConnection.getConnection();
        try {
            connexion.setAutoCommit(false);
            try {
                verifierDisponibilite(connexion, reservation, reservation.getId());
                try (PreparedStatement requete = connexion.prepareStatement(sql)) {
                    requete.setInt(1, reservation.getIdSalle());
                    requete.setDate(2, reservation.getDate());
                    requete.setTime(3, reservation.getHeureDebut());
                    requete.setTime(4, reservation.getHeureFin());
                    requete.setString(5, reservation.getMotif());
                    requete.setInt(6, reservation.getId());
                    requete.executeUpdate();
                }
                connexion.commit();
            } catch (SQLException | ReservationException e) {
                connexion.rollback();
                throw e;
            }
        } finally {
            connexion.close();
        }
    }

    public boolean annuler(int id) throws SQLException {
        String sql = "UPDATE Reservation SET statut = ? WHERE id = ?";
        try (Connection connexion = DatabaseConnection.getConnection();
                PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setString(1, Reservation.ANNULEE);
            requete.setInt(2, id);
            return requete.executeUpdate() > 0;
        }
    }

    public boolean supprimer(int id) throws SQLException {
        String sql = "DELETE FROM Reservation WHERE id = ?";
        try (Connection connexion = DatabaseConnection.getConnection();
                PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setInt(1, id);
            return requete.executeUpdate() > 0;
        }
    }

    private void verifierDisponibilite(Connection connexion, Reservation reservation, int idIgnore)
            throws SQLException, ReservationException {
        String sqlSalle = "SELECT disponible FROM Salle WHERE id = ? FOR UPDATE";
        try (PreparedStatement requete = connexion.prepareStatement(sqlSalle)) {
            requete.setInt(1, reservation.getIdSalle());
            try (ResultSet resultat = requete.executeQuery()) {
                if (!resultat.next()) {
                    throw new ReservationException("Salle introuvable");
                }
                if (!resultat.getBoolean("disponible")) {
                    throw new ReservationException("Cette salle n'est pas disponible");
                }
            }
        }
        String sqlChevauchement = "SELECT COUNT(*) FROM Reservation WHERE idSalle = ? AND date = ? AND statut <> ? "
                + "AND heureDebut < ? AND heureFin > ? AND id <> ? FOR UPDATE";
        try (PreparedStatement requete = connexion.prepareStatement(sqlChevauchement)) {
            requete.setInt(1, reservation.getIdSalle());
            requete.setDate(2, reservation.getDate());
            requete.setString(3, Reservation.ANNULEE);
            requete.setTime(4, reservation.getHeureFin());
            requete.setTime(5, reservation.getHeureDebut());
            requete.setInt(6, idIgnore);
            try (ResultSet resultat = requete.executeQuery()) {
                resultat.next();
                if (resultat.getInt(1) > 0) {
                    throw new ReservationException(
                            "Salle indisponible : elle est déjà réservée sur un horaire qui chevauche ce créneau");
                }
            }
        }
    }

    private Reservation extraire(ResultSet resultat) throws SQLException {
        Reservation reservation = new Reservation();
        reservation.setId(resultat.getInt("id"));
        reservation.setIdUtilisateur(resultat.getInt("idUtilisateur"));
        reservation.setIdSalle(resultat.getInt("idSalle"));
        reservation.setDate(resultat.getDate("date"));
        reservation.setHeureDebut(resultat.getTime("heureDebut"));
        reservation.setHeureFin(resultat.getTime("heureFin"));
        reservation.setMotif(resultat.getString("motif"));
        reservation.setStatut(resultat.getString("statut"));
        reservation.setNomUtilisateur(resultat.getString("nomUtilisateur"));
        reservation.setNomSalle(resultat.getString("nomSalle"));
        return reservation;
    }
}
