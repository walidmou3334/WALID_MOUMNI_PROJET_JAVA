package ma.ensa.reservation.network;

import java.io.Serializable;

public record Response(
        boolean succes,
        String message,
        String role,
        String[][] lignes
) implements Serializable {

    private static final long serialVersionUID = 3L;

    public static Response ok(String message) {
        return new Response(true, message, "", new String[0][]);
    }

    public static Response erreur(String message) {
        return new Response(false, message, "", new String[0][]);
    }

    public static Response tableau(String[][] lignes) {
        return new Response(true, "", "", lignes);
    }
}