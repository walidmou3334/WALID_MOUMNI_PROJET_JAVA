package ma.ensa.reservation.model;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalTime;

public class Reservation implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private int id;
    private int idUtilisateur;
    private int idSalle;
    private LocalDate date;
    private LocalTime heureDebut;
    private LocalTime heureFin;
    private String motif;
    private String statut;

    public Reservation(int id, int idUtilisateur, int idSalle,
                       LocalDate date, LocalTime heureDebut,
                       LocalTime heureFin, String motif, String statut) {
        this.id = id;
        this.idUtilisateur = idUtilisateur;
        this.idSalle = idSalle;
        this.date = date;
        this.heureDebut = heureDebut;
        this.heureFin = heureFin;
        this.motif = motif;
        this.statut = statut;
    }

    public int getId() {
        return id;
    }

    public int getIdUtilisateur() {
        return idUtilisateur;
    }

    public int getIdSalle() {
        return idSalle;
    }

    public LocalDate getDate() {
        return date;
    }

    public LocalTime getHeureDebut() {
        return heureDebut;
    }

    public LocalTime getHeureFin() {
        return heureFin;
    }

    public String getMotif() {
        return motif;
    }

    public String getStatut() {
        return statut;
    }

    @Override
    public String toString() {
        return "Reservation #" + id
                + " | Salle " + idSalle
                + " | " + date
                + " | " + heureDebut + " - " + heureFin
                + " | " + motif
                + " | " + statut;
    }
}