package ma.ensa.reservation.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class TestConnexion {

    public static void main(String[] args) {
        String sql = """
                SELECT nom, capacite, disponible
                FROM salle
                ORDER BY id
                """;

        try (Connection connexion = DatabaseConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql);
             ResultSet resultat = requete.executeQuery()) {

            System.out.println("Base connectée : " + connexion.getCatalog());

            while (resultat.next()) {
                String nom = resultat.getString("nom");
                int capacite = resultat.getInt("capacite");
                boolean disponible = resultat.getBoolean("disponible");

                System.out.printf("%s | %d places | %s%n",
                        nom,
                        capacite,
                        disponible ? "En service" : "Hors service");
            }

        } catch (SQLException e) {
            System.err.println("Erreur JDBC : " + e.getMessage());
            System.err.println("Code SQLState : " + e.getSQLState());
        }
    }
}