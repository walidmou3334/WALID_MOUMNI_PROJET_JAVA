package ma.ensa.reservation.server;

import java.io.IOException;
import java.net.BindException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;

public class ReservationServer {

    public static void main(String[] args) {
        int port = 5000;

        try (ServerSocket serveur = new ServerSocket()) {
            String hote = System.getProperty("reservation.bind", "127.0.0.1");
            serveur.bind(new InetSocketAddress(hote, port));
            System.out.println("Serveur démarré sur " + hote + ":" + port);
            System.out.println("En attente de clients...");

            while (true) {
                Socket client = serveur.accept();

                Thread thread = new Thread(
                        new ClientHandler(client),
                        "client-" + client.getPort()
                );

                thread.start();
            }
        } catch (BindException e) {
            System.err.println("Le port " + port + " est déjà utilisé.");
        } catch (IOException e) {
            System.err.println("Erreur du serveur : " + e.getMessage());
        }
    }
}