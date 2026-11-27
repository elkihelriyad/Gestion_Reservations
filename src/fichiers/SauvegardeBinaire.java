package fichiers;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;

import modele.Reservation;

public class SauvegardeBinaire {

    private SauvegardeBinaire() {
    }

    public static void sauvegarder(ArrayList<Reservation> reservations, File fichier) throws IOException {
        ObjectOutputStream sortie = new ObjectOutputStream(new FileOutputStream(fichier));
        try {
            sortie.writeObject(reservations);
            sortie.flush();
        } finally {
            sortie.close();
        }
    }

    public static ArrayList<Reservation> charger(File fichier) throws IOException, ClassNotFoundException {
        try (ObjectInputStream entree = new ObjectInputStream(new FileInputStream(fichier))) {
            entree.setObjectInputFilter(ObjectInputFilter.Config.createFilter(
                    "maxdepth=10;maxarray=100000;java.util.ArrayList;java.lang.Object;"
                    + "modele.Reservation;java.sql.Date;java.sql.Time;java.util.Date;!*"));
            Object objet = entree.readObject();
            if (!(objet instanceof ArrayList<?>)) throw new IOException("Fichier de sauvegarde invalide");
            ArrayList<Reservation> reservations = new ArrayList<Reservation>();
            for (Object element : (ArrayList<?>) objet) {
                if (!(element instanceof Reservation)) throw new IOException("Réservation invalide dans la sauvegarde");
                Reservation reservation = (Reservation) element;
                if (reservation.getDate() == null || reservation.getHeureDebut() == null || reservation.getHeureFin() == null) {
                    throw new IOException("Réservation incomplète dans la sauvegarde");
                }
                reservations.add(reservation);
            }
            return reservations;
        }
    }
}
