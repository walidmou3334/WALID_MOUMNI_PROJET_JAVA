package ma.ensa.reservation.client;

import ma.ensa.reservation.network.Request;
import ma.ensa.reservation.network.Response;

import javax.swing.SwingUtilities;
import java.io.*;
import java.net.*;

public class ReservationClient implements AutoCloseable {
    public static class CommunicationException extends IOException {
        public CommunicationException(Throwable cause) { super(cause); }
    }

    private final Socket socket = new Socket();
    private final ObjectOutputStream sortie;
    private final ObjectInputStream entree;

    public ReservationClient(String hote, int port) throws IOException {
        try {
            socket.connect(new InetSocketAddress(hote, port), 5000);
            socket.setSoTimeout(15000);
            sortie = new ObjectOutputStream(socket.getOutputStream());
            sortie.flush();
            entree = new ObjectInputStream(socket.getInputStream());

            entree.setObjectInputFilter(ObjectInputFilter.Config.createFilter(
                    "maxdepth=10;maxarray=100000;ma.ensa.reservation.network.Response;"
                            + "java.lang.Record;java.lang.String;!*"
            ));
        } catch (IOException e) {
            socket.close();
            throw new CommunicationException(e);
        }
    }

    public synchronized Response envoyer(Request demande) throws IOException {
        try {
            sortie.writeObject(demande);
            sortie.reset();
            sortie.flush();

            if (entree.readObject() instanceof Response reponse) {
                return reponse;
            }
            throw new IOException("Réponse du serveur invalide.");
        } catch (ClassNotFoundException | IOException e) {
            try { close(); } catch (IOException ignored) {}
            throw new CommunicationException(e);
        }
    }

    @Override
    public void close() throws IOException {
        socket.close();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { javax.swing.UIManager.setLookAndFeel(javax.swing.UIManager.getCrossPlatformLookAndFeelClassName()); } catch (Exception ignored) {}
            javax.swing.UIManager.put("Label.font", new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 14));
            javax.swing.UIManager.put("Button.font", new java.awt.Font("SansSerif", java.awt.Font.BOLD, 13));
            new FenetreReservation().setVisible(true);
        });
    }
}