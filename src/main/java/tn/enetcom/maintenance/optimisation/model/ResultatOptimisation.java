package tn.enetcom.maintenance.optimisation.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Résultat non modifiable d'une exécution gloutonne ou FIFO du planning. */
public final class ResultatOptimisation {
    private final String algorithme;
    private final LocalDate datePlanifiee;
    private final List<PropositionAffectation> affectations;
    private final List<DemandeOptimisation> demandesRestantes;
    private final BigDecimal scoreTotal;
    private final int demandesCritiquesRestantes;

    public ResultatOptimisation(String algorithme, LocalDate datePlanifiee,
                                List<PropositionAffectation> affectations,
                                List<DemandeOptimisation> demandesRestantes,
                                BigDecimal scoreTotal, int demandesCritiquesRestantes) {
        this.algorithme = algorithme;
        this.datePlanifiee = datePlanifiee;
        this.affectations = Collections.unmodifiableList(new ArrayList<>(affectations));
        this.demandesRestantes = Collections.unmodifiableList(new ArrayList<>(demandesRestantes));
        this.scoreTotal = scoreTotal;
        this.demandesCritiquesRestantes = demandesCritiquesRestantes;
    }

    public String getAlgorithme() { return algorithme; }
    public LocalDate getDatePlanifiee() { return datePlanifiee; }
    public List<PropositionAffectation> getAffectations() { return affectations; }
    public List<DemandeOptimisation> getDemandesRestantes() { return demandesRestantes; }
    public BigDecimal getScoreTotal() { return scoreTotal; }
    public int getNombreDemandesAffectees() { return affectations.size(); }
    public int getDemandesCritiquesRestantes() { return demandesCritiquesRestantes; }
}
