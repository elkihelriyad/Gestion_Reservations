package reseau;

import java.io.IOException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;

public class ReservationClient {

    private static final int DELAI_CONNEXION = 3000;
    private static final int DELAI_REPONSE = 15000;

    private String hote;
    private Socket socket;
    private ObjectOutputStream sortie;
    private ObjectInputStream entree;

    public ReservationClient(String hote, int port) throws IOException {
        this.hote = hote;
        socket = new Socket();
        try {
            socket.connect(new InetSocketAddress(hote, port), DELAI_CONNEXION);
            socket.setSoTimeout(DELAI_REPONSE);
            sortie = new ObjectOutputStream(socket.getOutputStream());
            sortie.flush();
            entree = new ObjectInputStream(socket.getInputStream());
            entree.setObjectInputFilter(ObjectInputFilter.Config.createFilter(
                    "maxdepth=10;maxarray=100000;reseau.Response;modele.Utilisateur;modele.Reservation;"
                    + "modele.Salle;java.sql.Date;java.sql.Time;java.util.Date;!*"));
        } catch (IOException e) {
            fermer();
            throw e;
        }
    }

    public String getHote() {
        return hote;
    }

    public synchronized Response envoyer(Request requete) throws IOException {
        try {
            sortie.writeObject(requete);
            sortie.flush();
            sortie.reset();
            Object objet = entree.readObject();
            if (objet instanceof Response) return (Response) objet;
            throw new IOException("Réponse invalide du serveur");
        } catch (ClassNotFoundException e) {
            fermer();
            throw new IOException("Réponse invalide du serveur", e);
        } catch (IOException e) {
            fermer();
            throw e;
        }
    }

    public void fermer() {
        try {
            socket.close();
        } catch (IOException e) {
            System.out.println("Erreur à la fermeture : " + e.getMessage());
        }
    }
}
