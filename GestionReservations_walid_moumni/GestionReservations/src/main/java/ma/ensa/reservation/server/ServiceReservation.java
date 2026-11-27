package ma.ensa.reservation.server;

import ma.ensa.reservation.dao.ReservationDAO;
import ma.ensa.reservation.db.DatabaseConnection;
import ma.ensa.reservation.model.Reservation;
import ma.ensa.reservation.network.Request;
import ma.ensa.reservation.network.Response;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class ServiceReservation {

    private final ReservationDAO dao = new ReservationDAO();
    private int utilisateurId;
    private String nom = "";
    private String role = "";

    public String identite() {
        return utilisateurId == 0 ? "anonyme" : "utilisateur-" + utilisateurId;
    }

    public Response traiter(Request r) throws SQLException {
        if (r.operation() == null) {
            throw new IllegalArgumentException("Opération manquante.");
        }

        if (r.operation() == Request.Operation.LOGIN) {
            return login(r);
        }

        if (utilisateurId == 0) {
            throw new IllegalStateException("Authentification obligatoire.");
        }

        return switch (r.operation()) {
            case SALLES -> lireTable("""
                    SELECT id, nom, type, capacite,
                           IF(disponible, 'En service', 'Hors service')
                    FROM salle ORDER BY nom
                    """, false);

            case RESERVATIONS -> reservations();
            case DISPONIBILITE -> disponibilite(r);

            case AJOUTER_RESERVATION -> {
                int id = dao.ajouter(modele(r));
                yield Response.ok("Réservation créée. ID = " + id);
            }

            case MODIFIER_RESERVATION -> {
                verifierProprietaire(r.id());
                dao.modifier(modele(r));
                yield Response.ok("Réservation modifiée.");
            }

            case ANNULER_RESERVATION -> {
                verifierProprietaire(r.id());
                if (!dao.annuler(r.id())) {
                    throw new IllegalStateException("Réservation déjà annulée ou absente.");
                }
                yield Response.ok("Réservation annulée. Le créneau est libéré.");
            }

            case SUPPRIMER_RESERVATION -> {
                verifierProprietaire(r.id());
                if (!dao.supprimer(r.id())) {
                    throw new IllegalStateException("Réservation introuvable.");
                }
                yield Response.ok("Réservation supprimée.");
            }

            case AJOUTER_SALLE, MODIFIER_SALLE, SUPPRIMER_SALLE -> gererSalle(r);
            case LOGIN -> throw new IllegalStateException("Opération inattendue.");
        };
    }

    private Response disponibilite(Request r) throws SQLException {
        Reservation test;
        try { test = new Reservation(0, utilisateurId, r.idSalle(), LocalDate.parse(r.date()), LocalTime.parse(r.debut()), LocalTime.parse(r.fin()), "Vérification", "CONFIRMEE"); }
        catch (DateTimeParseException e) { throw new IllegalArgumentException("Utilisez AAAA-MM-JJ et HH:mm."); }
        dao.verifierDisponibilite(test);
        return Response.ok("Créneau disponible au moment de la vérification. La disponibilité sera contrôlée à nouveau lors de la réservation.");
    }

    private Response login(Request r) throws SQLException {
        utilisateurId = 0;
        role = "";
        nom = "";

        String sql = "SELECT id, nom, role, motDePasse FROM utilisateur WHERE email = ?";

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, r.texte().trim());

            try (ResultSet rs = p.executeQuery()) {
                if (!rs.next() || !BCrypt.checkpw(r.valeur(), rs.getString("motDePasse"))) {
                    return Response.erreur("Email ou mot de passe incorrect.");
                }

                utilisateurId = rs.getInt("id");
                nom = rs.getString("nom");
                role = rs.getString("role");
                return new Response(true, nom, role, new String[0][]);
            }
        }
    }

    private Response reservations() throws SQLException {
        String sql = """
                SELECT r.id, u.nom, s.nom, r.`date`, r.heureDebut,
                       r.heureFin, r.motif, r.statut, s.id
                FROM reservation r
                JOIN utilisateur u ON u.id = r.idUtilisateur
                JOIN salle s ON s.id = r.idSalle
                """;

        boolean limiter = !"ADMIN".equals(role);
        if (limiter) {
            sql += " WHERE r.idUtilisateur = ?";
        }
        return lireTable(sql + " ORDER BY r.`date` DESC, r.heureDebut, r.id", limiter);
    }

    private Response lireTable(String sql, boolean filtrerUtilisateur) throws SQLException {
        List<String[]> lignes = new ArrayList<>();

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            if (filtrerUtilisateur) {
                p.setInt(1, utilisateurId);
            }
            try (ResultSet rs = p.executeQuery()) {
                int colonnes = rs.getMetaData().getColumnCount();
                while (rs.next()) {
                    String[] ligne = new String[colonnes];
                    for (int i = 0; i < colonnes; i++) {
                        ligne[i] = rs.getString(i + 1);
                    }
                    lignes.add(ligne);
                }
            }
        }
        return Response.tableau(lignes.toArray(String[][]::new));
    }

    private Reservation modele(Request r) {
        if (r.texte() == null || r.texte().isBlank() || r.texte().trim().length() > 255) {
            throw new IllegalArgumentException("Le motif doit contenir de 1 à 255 caractères.");
        }

        try {
            return new Reservation(
                    r.id(), utilisateurId, r.idSalle(),
                    LocalDate.parse(r.date()), LocalTime.parse(r.debut()),
                    LocalTime.parse(r.fin()), r.texte().trim(), "CONFIRMEE"
            );
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Utilisez AAAA-MM-JJ et HH:mm.");
        }
    }

    private void verifierProprietaire(int id) throws SQLException {
        String sql = "SELECT idUtilisateur FROM reservation WHERE id = ?";

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, id);
            try (ResultSet rs = p.executeQuery()) {
                if (!rs.next() || (!"ADMIN".equals(role)
                        && rs.getInt(1) != utilisateurId)) {
                    throw new IllegalStateException("Réservation inaccessible.");
                }
            }
        }
    }

    private Response gererSalle(Request r) throws SQLException {
        if (!"ADMIN".equals(role)) {
            throw new IllegalStateException("Accès réservé à l'administrateur.");
        }

        boolean supprimer = r.operation() == Request.Operation.SUPPRIMER_SALLE;
        boolean ajouter = r.operation() == Request.Operation.AJOUTER_SALLE;

        String sql;
        if (supprimer) {
            sql = "DELETE FROM salle WHERE id = ?";
        } else {
            if (r.texte().isBlank() || r.valeur().isBlank() || r.capacite() < 1) {
                throw new IllegalArgumentException("Nom, type et capacité positive obligatoires.");
            }
            sql = ajouter
                    ? "INSERT INTO salle (nom,type,capacite,disponible) VALUES (?,?,?,?)"
                    : "UPDATE salle SET nom=?,type=?,capacite=?,disponible=? WHERE id=?";
        }

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            if (supprimer) {
                p.setInt(1, r.id());
            } else {
                p.setString(1, r.texte().trim());
                p.setString(2, r.valeur().trim());
                p.setInt(3, r.capacite());
                p.setBoolean(4, r.disponible());
                if (!ajouter) {
                    p.setInt(5, r.id());
                }
            }

            if (p.executeUpdate() == 0) {
                throw new IllegalStateException("Salle introuvable ou déjà supprimée.");
            }
            return Response.ok(supprimer ? "Salle supprimée." : "Salle enregistrée.");
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalStateException(supprimer
                    ? "Cette salle possède des réservations. Vous pouvez la mettre hors service."
                    : "Ce nom de salle existe déjà.");
        }
    }
}