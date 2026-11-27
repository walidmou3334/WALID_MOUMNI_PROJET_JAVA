package ma.ensa.reservation.dao;

import ma.ensa.reservation.db.DatabaseConnection;
import ma.ensa.reservation.model.Reservation;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class ReservationDAO {

    public void verifierDisponibilite(Reservation reservation) throws SQLException {
        verifierDateEtHoraires(reservation);
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            c.setAutoCommit(false);
            try {
                verrouillerSalle(c, reservation.getIdSalle());
                verifierCreneau(c, reservation, 0);
            } finally { c.rollback(); }
        }
    }

    public int ajouter(Reservation reservation) throws SQLException {
        verifierDateEtHoraires(reservation);

        try (Connection connexion = DatabaseConnection.getConnection()) {
            connexion.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            connexion.setAutoCommit(false);

            try {
                verrouillerSalle(connexion, reservation.getIdSalle());
                verifierCreneau(connexion, reservation, 0);

                int id = inserer(connexion, reservation);
                connexion.commit();
                return id;
            } catch (SQLException | RuntimeException e) {
                connexion.rollback();
                throw e;
            }
        }
    }

    public List<Reservation> lister() throws SQLException {
        String sql = """
                SELECT id, idUtilisateur, idSalle, `date`,
                       heureDebut, heureFin, motif, statut
                FROM reservation
                ORDER BY `date`, heureDebut, id
                """;

        List<Reservation> reservations = new ArrayList<>();

        try (Connection connexion = DatabaseConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql);
             ResultSet resultat = requete.executeQuery()) {

            while (resultat.next()) {
                Reservation reservation = new Reservation(
                        resultat.getInt("id"),
                        resultat.getInt("idUtilisateur"),
                        resultat.getInt("idSalle"),
                        resultat.getObject("date", LocalDate.class),
                        resultat.getObject("heureDebut", LocalTime.class),
                        resultat.getObject("heureFin", LocalTime.class),
                        resultat.getString("motif"),
                        resultat.getString("statut")
                );

                reservations.add(reservation);
            }
        }

        return reservations;
    }

    public void modifier(Reservation reservation) throws SQLException {
        verifierDateEtHoraires(reservation);

        String sql = """
                UPDATE reservation
                SET idSalle = ?,
                    `date` = ?,
                    heureDebut = ?,
                    heureFin = ?,
                    motif = ?
                WHERE id = ?
                """;

        try (Connection connexion = DatabaseConnection.getConnection()) {
            connexion.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            connexion.setAutoCommit(false);

            try {
                verrouillerSalle(connexion, reservation.getIdSalle());
                verifierReservationModifiable(connexion, reservation.getId());

                // La réservation en cours de modification est exclue du contrôle.
                verifierCreneau(connexion, reservation, reservation.getId());

                try (PreparedStatement requete = connexion.prepareStatement(sql)) {
                    requete.setInt(1, reservation.getIdSalle());
                    requete.setObject(2, reservation.getDate());
                    requete.setObject(3, reservation.getHeureDebut());
                    requete.setObject(4, reservation.getHeureFin());
                    requete.setString(5, reservation.getMotif());
                    requete.setInt(6, reservation.getId());
                    requete.executeUpdate();
                }

                connexion.commit();
            } catch (SQLException | RuntimeException e) {
                connexion.rollback();
                throw e;
            }
        }
    }

    public boolean annuler(int id) throws SQLException {
        String sql = """
                UPDATE reservation
                SET statut = 'ANNULEE'
                WHERE id = ? AND statut = 'CONFIRMEE'
                """;

        try (Connection connexion = DatabaseConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql)) {

            requete.setInt(1, id);
            return requete.executeUpdate() == 1;
        }
    }

    public boolean supprimer(int id) throws SQLException {
        String sql = "DELETE FROM reservation WHERE id = ?";

        try (Connection connexion = DatabaseConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql)) {

            requete.setInt(1, id);
            return requete.executeUpdate() == 1;
        }
    }

    private void verifierDateEtHoraires(Reservation reservation) {
        if (reservation == null) {
            throw new IllegalArgumentException("La réservation est obligatoire.");
        }

        if (reservation.getDate() == null
                || reservation.getHeureDebut() == null
                || reservation.getHeureFin() == null) {
            throw new IllegalArgumentException(
                    "La date et les horaires sont obligatoires."
            );
        }

        if (!reservation.getHeureDebut().isBefore(reservation.getHeureFin())) {
            throw new IllegalArgumentException(
                    "L'heure de fin doit être après l'heure de début."
            );
        }
    }

    private void verrouillerSalle(Connection connexion, int idSalle)
            throws SQLException {

        String sql = """
                SELECT disponible
                FROM salle
                WHERE id = ?
                FOR UPDATE
                """;

        try (PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setInt(1, idSalle);

            try (ResultSet resultat = requete.executeQuery()) {
                if (!resultat.next()) {
                    throw new IllegalArgumentException("Salle introuvable.");
                }

                if (!resultat.getBoolean("disponible")) {
                    throw new IllegalStateException("Cette salle est hors service.");
                }
            }
        }
    }

    private void verifierReservationModifiable(Connection connexion, int id)
            throws SQLException {

        String sql = """
                SELECT statut
                FROM reservation
                WHERE id = ?
                FOR UPDATE
                """;

        try (PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setInt(1, id);

            try (ResultSet resultat = requete.executeQuery()) {
                if (!resultat.next()) {
                    throw new IllegalArgumentException("Réservation introuvable.");
                }

                if (!"CONFIRMEE".equals(resultat.getString("statut"))) {
                    throw new IllegalStateException(
                            "Cette réservation est déjà annulée."
                    );
                }
            }
        }
    }

    private void verifierCreneau(Connection connexion,
                                 Reservation reservation,
                                 int idAExclure) throws SQLException {

        String sql = """
                SELECT 1
                FROM reservation
                WHERE idSalle = ?
                  AND `date` = ?
                  AND statut = 'CONFIRMEE'
                  AND heureDebut < ?
                  AND heureFin > ?
                  AND id <> ?
                LIMIT 1
                """;

        try (PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setInt(1, reservation.getIdSalle());
            requete.setObject(2, reservation.getDate());
            requete.setObject(3, reservation.getHeureFin());
            requete.setObject(4, reservation.getHeureDebut());
            requete.setInt(5, idAExclure);

            try (ResultSet resultat = requete.executeQuery()) {
                if (resultat.next()) {
                    throw new IllegalStateException(
                            "Salle indisponible pour ce créneau."
                    );
                }
            }
        }
    }

    private int inserer(Connection connexion, Reservation reservation)
            throws SQLException {

        String sql = """
                INSERT INTO reservation
                    (idUtilisateur, idSalle, `date`, heureDebut,
                     heureFin, motif, statut)
                VALUES (?, ?, ?, ?, ?, ?, 'CONFIRMEE')
                """;

        try (PreparedStatement requete = connexion.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {

            requete.setInt(1, reservation.getIdUtilisateur());
            requete.setInt(2, reservation.getIdSalle());
            requete.setObject(3, reservation.getDate());
            requete.setObject(4, reservation.getHeureDebut());
            requete.setObject(5, reservation.getHeureFin());
            requete.setString(6, reservation.getMotif());
            requete.executeUpdate();

            try (ResultSet cles = requete.getGeneratedKeys()) {
                if (cles.next()) {
                    return cles.getInt(1);
                }

                throw new SQLException(
                        "MySQL n'a renvoyé aucun ID pour la réservation."
                );
            }
        }
    }
}