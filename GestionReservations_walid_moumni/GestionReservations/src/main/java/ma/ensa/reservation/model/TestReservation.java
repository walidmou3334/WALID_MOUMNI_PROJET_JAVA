package ma.ensa.reservation.model;

import java.time.LocalDate;
import java.time.LocalTime;

public class TestReservation {

    public static void main(String[] args) {
        Reservation reservation = new Reservation(
                1,                          // id de la réservation
                2,                          // id de l'utilisateur
                1,                          // id de la salle
                LocalDate.of(2026, 12, 10),
                LocalTime.of(10, 0),
                LocalTime.of(12, 0),
                "Révision Java",
                "CONFIRMEE"
        );

        System.out.println(reservation);
    }
}