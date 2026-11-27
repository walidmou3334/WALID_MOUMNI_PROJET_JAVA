package ma.ensa.reservation.network;

import java.io.Serializable;

public record Request(
        Operation operation,
        int id,
        int idSalle,
        String texte,
        String valeur,
        String date,
        String debut,
        String fin,
        int capacite,
        boolean disponible
) implements Serializable {

    private static final long serialVersionUID = 3L;

    public enum Operation {
        LOGIN, SALLES, RESERVATIONS, DISPONIBILITE,
        AJOUTER_RESERVATION, MODIFIER_RESERVATION,
        ANNULER_RESERVATION, SUPPRIMER_RESERVATION,
        AJOUTER_SALLE, MODIFIER_SALLE, SUPPRIMER_SALLE
    }

    public static Request simple(Operation operation, int id) {
        return new Request(operation, id, 0, "", "", "", "", "", 0, false);
    }

    public static Request login(String email, String motDePasse) {
        return new Request(Operation.LOGIN, 0, 0, email, motDePasse,
                "", "", "", 0, false);
    }

    public static Request reservation(Operation operation, int id, int salle,
                                      String date, String debut, String fin, String motif) {
        return new Request(operation, id, salle, motif, "", date, debut, fin, 0, false);
    }

    public static Request salle(Operation operation, int id, String nom,
                                String type, int capacite, boolean disponible) {
        return new Request(operation, id, 0, nom, type, "", "", "", capacite, disponible);
    }
}