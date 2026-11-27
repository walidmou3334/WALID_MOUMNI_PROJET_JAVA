package ma.ensa.reservation.dao;

import ma.ensa.reservation.model.Reservation;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;

public class TestAjoutReservation {

    public static void main(String[] args) {
        int idWalid = 2;
        int idSalleA = 1;
        LocalDate date = LocalDate.of(2026, 12, 10);

        ReservationDAO dao = new ReservationDAO();

        tester(dao, new Reservation(
                0, idWalid, idSalleA, date,
                LocalTime.of(10, 0), LocalTime.of(12, 0),
                "Révision Java", "CONFIRMEE"
        ));

        tester(dao, new Reservation(
                0, idWalid, idSalleA, date,
                LocalTime.of(11, 0), LocalTime.of(13, 0),
                "Réunion de projet", "CONFIRMEE"
        ));

        tester(dao, new Reservation(
                0, idWalid, idSalleA, date,
                LocalTime.of(12, 0), LocalTime.of(13, 0),
                "Présentation", "CONFIRMEE"
        ));
    }

    private static void tester(ReservationDAO dao, Reservation reservation) {
        String creneau = reservation.getHeureDebut() + " → " + reservation.getHeureFin();

        try {
            int id = dao.ajouter(reservation);
            System.out.println(creneau + " | Acceptée | ID = " + id);
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.out.println(creneau + " | Refusée | " + e.getMessage());
        } catch (SQLException e) {
            System.err.println(creneau + " | Erreur JDBC | " + e.getMessage());
        }
    }
}