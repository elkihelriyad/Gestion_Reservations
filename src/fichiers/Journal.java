package fichiers;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Journal {

    private static final String FICHIER = "logs.txt";

    private Journal() {
    }

    public static synchronized void ecrire(String utilisateur, String operation, String resultat) {
        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        try (BufferedWriter sortie = Files.newBufferedWriter(Path.of(FICHIER), StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            sortie.write(date + " | " + surUneLigne(utilisateur) + " | " + surUneLigne(operation)
                    + " | " + surUneLigne(resultat) + System.lineSeparator());
        } catch (IOException e) {
            System.out.println("Impossible d'écrire dans " + FICHIER + " : " + e.getMessage());
        }
    }

    private static String surUneLigne(String texte) {
        return texte == null ? "" : texte.replace('\r', ' ').replace('\n', ' ').replace('|', '/');
    }
}
