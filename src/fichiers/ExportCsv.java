package fichiers;

import java.io.File;
import java.io.IOException;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

import modele.Reservation;

public class ExportCsv {

    private ExportCsv() {
    }

    public static void exporter(List<Reservation> reservations, File fichier) throws IOException {
        try (BufferedWriter sortie = Files.newBufferedWriter(fichier.toPath(), StandardCharsets.UTF_8)) {
            sortie.write("\uFEFFID;Utilisateur;Salle;Date;Heure début;Heure fin;Motif;Statut");
            sortie.newLine();
            for (Reservation r : reservations) {
                sortie.write(r.getId() + ";" + cellule(r.getNomUtilisateur()) + ";" + cellule(r.getNomSalle()) + ";"
                        + r.getDate() + ";" + r.getHeureDebut() + ";" + r.getHeureFin() + ";" + cellule(r.getMotif())
                        + ";" + cellule(r.getStatut()));
                sortie.newLine();
            }
        }
    }

    private static String cellule(String texte) {
        if (texte == null) {
            return "";
        }
        String debut = texte.stripLeading();
        if (!debut.isEmpty() && "=+-@".indexOf(debut.charAt(0)) >= 0) texte = "'" + texte;
        return "\"" + texte.replace("\"", "\"\"") + "\"";
    }
}
