package dao;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DatabaseConnection {

    private static String url;
    private static String utilisateur;
    private static String motDePasse;

    static {
        Properties proprietes = new Properties();
        FileInputStream fichier = null;
        try {
            fichier = new FileInputStream("db.properties");
            proprietes.load(fichier);
        } catch (IOException e) {
            System.out.println("Fichier db.properties introuvable : valeurs par défaut utilisées");
        } finally {
            if (fichier != null) {
                try {
                    fichier.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
        url = proprietes.getProperty("url", "jdbc:mariadb://127.0.0.1:3306/ReservationDB_Riyad?allowPublicKeyRetrieval=true");
        utilisateur = proprietes.getProperty("user", "root");
        motDePasse = proprietes.getProperty("password", "");
    }

    private DatabaseConnection() {
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, utilisateur, motDePasse);
    }
}
