package ma.ensa.reservation;

import ma.ensa.reservation.client.*;
import ma.ensa.reservation.network.*;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.Arrays;
import java.util.concurrent.*;

/** Test sans base de données : fichiers, protocole et perte de connexion. */
public class ValidationLocale {
    private static void verifier(boolean ok, String nom) {
        if (!ok) throw new AssertionError(nom);
        System.out.println("OK : " + nom);
    }
    public static void main(String[] args) throws Exception {
        Path dossier = Files.createTempDirectory("reserva-test");
        Path csv = dossier.resolve("test.csv"), bin = dossier.resolve("test.bin");
        String[][] lignes = {{"1","Demo","Salle A","2026-12-01","09:00","10:00","=1+1","CONFIRMEE","1"}};
        try {
            FichiersReservation.exporterCsv(csv,lignes);
            verifier(Files.readString(csv).contains("'=1+1"),"CSV et neutralisation de formule");
            FichiersReservation.sauvegarder(bin,lignes);
            verifier(Arrays.deepEquals(lignes,FichiersReservation.lire(bin)),"Sérialisation binaire et lecture");
            try (ServerSocket serveur = new ServerSocket(0)) {
                CompletableFuture<Void> serveurTest = CompletableFuture.runAsync(()->{
                    try (Socket s = serveur.accept(); ObjectOutputStream out = new ObjectOutputStream(s.getOutputStream()); ObjectInputStream in = new ObjectInputStream(s.getInputStream())) {
                        Request r = (Request)in.readObject();
                        if (r.operation()!=Request.Operation.RESERVATIONS) throw new AssertionError("Requête inattendue");
                        out.writeObject(Response.tableau(lignes)); out.flush();
                    } catch(Exception e) {throw new CompletionException(e);}
                });
                try(ReservationClient c=new ReservationClient("127.0.0.1",serveur.getLocalPort())) {
                    verifier(Arrays.deepEquals(lignes,c.envoyer(Request.simple(Request.Operation.RESERVATIONS,0)).lignes()),"TCP et objets Request/Response");
                    serveurTest.get(5,TimeUnit.SECONDS);
                    try {c.envoyer(Request.simple(Request.Operation.SALLES,0)); throw new AssertionError("Erreur réseau attendue");}
                    catch(ReservationClient.CommunicationException attendu){verifier(true,"Détection de perte de connexion");}
                }
            }
        } finally {Files.deleteIfExists(csv);Files.deleteIfExists(bin);Files.deleteIfExists(dossier);}
    }
}
