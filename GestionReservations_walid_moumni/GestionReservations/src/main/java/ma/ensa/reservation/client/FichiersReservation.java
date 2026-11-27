package ma.ensa.reservation.client;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Arrays;
import java.util.stream.Collectors;

public class FichiersReservation {

    public static final String[] COLONNES = {
            "ID", "Utilisateur", "Salle", "Date", "Début",
            "Fin", "Motif", "Statut", "ID salle"
    };

    public static void exporterCsv(Path fichier, String[][] lignes) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(fichier, StandardCharsets.UTF_8)) {
            writer.write('\uFEFF');
            ecrireLigne(writer, COLONNES);
            for (String[] ligne : lignes) {
                ecrireLigne(writer, ligne);
            }
        }
    }

    private static void ecrireLigne(BufferedWriter writer, String[] cellules)
            throws IOException {
        String ligne = Arrays.stream(cellules)
                .map(valeur -> "\"" + securiser(valeur).replace("\"", "\"\"") + "\"")
                .collect(Collectors.joining(";"));
        writer.write(ligne);
        writer.newLine();
    }

    private static String securiser(String valeur) {
        String v = valeur == null ? "" : valeur;
        String t = v.stripLeading();
        return !t.isEmpty() && "=+-@".indexOf(t.charAt(0)) >= 0 ? "'" + v : v;
    }

    public static void sauvegarder(Path fichier, String[][] lignes) throws IOException {
        try (ObjectOutputStream sortie =
                     new ObjectOutputStream(Files.newOutputStream(fichier))) {
            sortie.writeObject(lignes);
        }
    }

    public static String[][] lire(Path fichier) throws IOException {
        if (Files.size(fichier) > 32L * 1024 * 1024) {
            throw new IOException("Archive trop volumineuse.");
        }

        try (ObjectInputStream entree =
                     new ObjectInputStream(Files.newInputStream(fichier))) {
            entree.setObjectInputFilter(ObjectInputFilter.Config.createFilter(
                    "maxdepth=5;maxarray=100000;java.lang.String;!*"
            ));

            if (!(entree.readObject() instanceof String[][] lignes)) {
                throw new IOException("Format de sauvegarde invalide.");
            }

            for (String[] ligne : lignes) {
                if (ligne == null || ligne.length != COLONNES.length
                        || Arrays.stream(ligne).anyMatch(java.util.Objects::isNull)) {
                    throw new IOException("Archive de réservations invalide.");
                }
            }
            return lignes;
        } catch (ClassNotFoundException e) {
            throw new IOException("Impossible de lire cette archive.", e);
        }
    }
}