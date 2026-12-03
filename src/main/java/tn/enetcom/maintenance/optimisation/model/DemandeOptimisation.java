package tn.enetcom.maintenance.optimisation.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Données d'une demande ouverte prises en compte par le moteur d'optimisation. */
public final class DemandeOptimisation {
    private final int id;
    private final String competence;
    private final int poidsPriorite;
    private final boolean critique;
    private final BigDecimal dureeEstimeeHeures;
    private final LocalDate dateSignalement;

    public DemandeOptimisation(int id, String competence, int poidsPriorite,
                               boolean critique, BigDecimal dureeEstimeeHeures,
                               LocalDate dateSignalement) {
        if (id <= 0) throw new IllegalArgumentException("L'identifiant de la demande doit être positif.");
        if (competence == null || competence.isBlank()) {
            throw new IllegalArgumentException("La compétence requise est obligatoire.");
        }
        if (poidsPriorite <= 0) {
            throw new IllegalArgumentException("Le poids de priorité doit être positif.");
        }
        if (dureeEstimeeHeures == null
                || dureeEstimeeHeures.compareTo(BigDecimal.ONE) < 0
                || dureeEstimeeHeures.compareTo(BigDecimal.valueOf(8)) > 0) {
            throw new IllegalArgumentException("La durée estimée doit être comprise entre 1 et 8 heures.");
        }
        if (dateSignalement == null) {
            throw new IllegalArgumentException("La date de signalement est obligatoire.");
        }
        this.id = id;
        this.competence = competence.trim();
        this.poidsPriorite = poidsPriorite;
        this.critique = critique;
        this.dureeEstimeeHeures = dureeEstimeeHeures;
        this.dateSignalement = dateSignalement;
    }

    public int getId() { return id; }
    public String getCompetence() { return competence; }
    public int getPoidsPriorite() { return poidsPriorite; }
    public boolean isCritique() { return critique; }
    public BigDecimal getDureeEstimeeHeures() { return dureeEstimeeHeures; }
    public LocalDate getDateSignalement() { return dateSignalement; }
}
