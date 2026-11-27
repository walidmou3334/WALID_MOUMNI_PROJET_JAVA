package ma.ensa.reservation.dao;

import ma.ensa.reservation.db.DatabaseConnection;
import ma.ensa.reservation.model.Reservation;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;

public class TestCrudReservation {

    public static void main(String[] args) throws SQLException {
        ReservationDAO dao = new ReservationDAO();

        int idWalid;
        int idSalleA;

        String sql = """
                SELECT u.id AS idUtilisateur, s.id AS idSalle
                FROM utilisateur u
                CROSS JOIN salle s
                WHERE u.email = ? AND s.nom = ?
                """;

        try (Connection connexion = DatabaseConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql)) {

            requete.setString(1, "walid@ensa.test");
            requete.setString(2, "Salle A");

            try (ResultSet resultat = requete.executeQuery()) {
                if (!resultat.next()) {
                    throw new IllegalStateException(
                            "Vérifie que walid@ensa.test et Salle A existent dans la base."
                    );
                }

                idWalid = resultat.getInt("idUtilisateur");
                idSalleA = resultat.getInt("idSalle");
            }
        }

        LocalDate date = LocalDate.of(2026, 12, 15);
        LocalTime debut = LocalTime.of(8, 0);
        LocalTime fin = LocalTime.of(9, 0);

        Reservation nouvelle = new Reservation(
                0, idWalid, idSalleA, date, debut, fin,
                "Test CRUD", "CONFIRMEE"
        );

        int id = dao.ajouter(nouvelle);
        System.out.println("1. Ajout OK | ID = " + id);

        Reservation modification = new Reservation(
                id, idWalid, idSalleA, date, debut, fin,
                "Préparation examen Java", "CONFIRMEE"
        );

        dao.modifier(modification);
        System.out.println("2. Motif après modification : "
                + retrouver(dao, id).getMotif());

        dao.annuler(id);
        System.out.println("3. Statut après annulation : "
                + retrouver(dao, id).getStatut());

        dao.supprimer(id);

        boolean existeEncore = dao.lister().stream()
                .anyMatch(reservation -> reservation.getId() == id);

        System.out.println("4. Présente après suppression : " + existeEncore);
    }

    private static Reservation retrouver(ReservationDAO dao, int id)
            throws SQLException {

        return dao.lister().stream()
                .filter(reservation -> reservation.getId() == id)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Réservation introuvable après l'opération."
                ));
    }
}