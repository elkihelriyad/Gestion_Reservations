package reseau;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.SQLException;

import dao.DatabaseConnection;
import fichiers.Journal;

public class ReservationServer {

    public static final int PORT = 5000;

    public static void main(String[] args) {
        try {
            DatabaseConnection.getConnection().close();
        } catch (SQLException e) {
            System.out.println("Base de données inaccessible : " + e.getMessage());
            return;
        }
        ServerSocket serveur = null;
        try {
            serveur = new ServerSocket(PORT);
            System.out.println("Serveur démarré sur le port " + PORT);
            Journal.ecrire("serveur", "DEMARRAGE", "succès : port " + PORT);
            while (true) {
                Socket client = serveur.accept();
                System.out.println("Client connecté : " + client.getInetAddress().getHostAddress());
                Thread thread = new Thread(new ClientHandler(client));
                thread.start();
            }
        } catch (IOException e) {
            System.out.println("Erreur du serveur : " + e.getMessage());
        } finally {
            if (serveur != null) {
                try {
                    serveur.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }
}
