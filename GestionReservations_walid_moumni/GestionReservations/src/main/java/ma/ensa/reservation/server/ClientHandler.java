package ma.ensa.reservation.server;

import ma.ensa.reservation.network.Request;
import ma.ensa.reservation.network.Response;

import java.io.*;
import java.net.Socket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.SQLException;
import java.time.LocalDateTime;

public class ClientHandler implements Runnable {

    private final Socket socket;
    private final ServiceReservation service = new ServiceReservation();

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {
        System.out.println("Client connecté : " + socket.getRemoteSocketAddress());

        try (socket;
             ObjectOutputStream sortie = new ObjectOutputStream(socket.getOutputStream())) {
            sortie.flush();

            try (ObjectInputStream entree = new ObjectInputStream(socket.getInputStream())) {
                entree.setObjectInputFilter(ObjectInputFilter.Config.createFilter(
                        "maxdepth=8;ma.ensa.reservation.network.Request;"
                                + "ma.ensa.reservation.network.Request$Operation;"
                                + "java.lang.Enum;java.lang.Record;java.lang.String;!*"
                ));

                while (true) {
                    Object objet = entree.readObject();
                    if (!(objet instanceof Request demande)) {
                        throw new IOException("Demande inconnue.");
                    }

                    Response reponse;
                    try {
                        reponse = service.traiter(demande);
                    } catch (IllegalArgumentException | IllegalStateException e) {
                        reponse = Response.erreur(e.getMessage());
                    } catch (SQLException e) {
                        System.err.println("MySQL : " + e.getMessage());
                        reponse = Response.erreur("Opération impossible en base de données.");
                    }

                    journaliser(service.identite(), String.valueOf(demande.operation()),
                            reponse.succes() ? "OK" : "REFUS : " + reponse.message());

                    sortie.writeObject(reponse);
                    sortie.reset();
                    sortie.flush();
                }
            }
        } catch (EOFException | SocketException e) {
            System.out.println("Client déconnecté : " + service.identite());
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Communication : " + e.getMessage());
        }
    }

    private static synchronized void journaliser(String utilisateur,
                                                 String operation, String resultat) {
        String ligne = LocalDateTime.now() + " | " + utilisateur
                + " | " + operation + " | " + resultat + System.lineSeparator();

        try {
            Files.writeString(Path.of("logs.txt"), ligne, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.err.println("Écriture logs.txt impossible : " + e.getMessage());
        }
    }
}