package tn.enetcom.maintenance.optimisation.service;

import tn.enetcom.maintenance.optimisation.model.ComparaisonOptimisation;
import tn.enetcom.maintenance.optimisation.model.DemandeOptimisation;
import tn.enetcom.maintenance.optimisation.model.PropositionAffectation;
import tn.enetcom.maintenance.optimisation.model.ResultatOptimisation;
import tn.enetcom.maintenance.optimisation.model.TechnicienCandidat;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Construit une proposition de planning journalier sans l'enregistrer ni la valider en base. */
public final class OptimisationService {
    public ResultatOptimisation optimiserGlouton(LocalDate datePlanifiee,
                                                  Collection<DemandeOptimisation> demandesOuvertes,
                                                  FournisseurTechniciensEligibles techniciens)
            throws SQLException {
        return optimiser(datePlanifiee, demandesOuvertes, techniciens, true);
    }

    public ResultatOptimisation optimiserFifo(LocalDate datePlanifiee,
                                               Collection<DemandeOptimisation> demandesOuvertes,
                                               FournisseurTechniciensEligibles techniciens)
            throws SQLException {
        return optimiser(datePlanifiee, demandesOuvertes, techniciens, false);
    }

    public ComparaisonOptimisation comparer(LocalDate datePlanifiee,
                                             Collection<DemandeOptimisation> demandesOuvertes,
                                             FournisseurTechniciensEligibles techniciens)
            throws SQLException {
        ResultatOptimisation glouton = optimiserGlouton(datePlanifiee, demandesOuvertes, techniciens);
        ResultatOptimisation fifo = optimiserFifo(datePlanifiee, demandesOuvertes, techniciens);
        return new ComparaisonOptimisation(glouton, fifo);
    }

    private ResultatOptimisation optimiser(LocalDate datePlanifiee,
                                            Collection<DemandeOptimisation> demandesOuvertes,
                                            FournisseurTechniciensEligibles fournisseur,
                                            boolean glouton) throws SQLException {
        if (datePlanifiee == null) throw new IllegalArgumentException("La date planifiée est obligatoire.");
        if (demandesOuvertes == null) throw new IllegalArgumentException("La liste des demandes est obligatoire.");
        if (fournisseur == null) throw new IllegalArgumentException("Le fournisseur de techniciens est obligatoire.");

        List<DemandeOptimisation> demandes = new ArrayList<>();
        Set<Integer> ids = new HashSet<>();
        for (DemandeOptimisation demande : demandesOuvertes) {
            if (demande == null) throw new IllegalArgumentException("La liste contient une demande vide.");
            // Les demandes signalées après cette date ne sont pas admissibles au planning.
            if (demande.getDateSignalement().isAfter(datePlanifiee)) continue;
            if (!ids.add(demande.getId())) {
                throw new IllegalArgumentException("Identifiant de demande en double : " + demande.getId());
            }
            demandes.add(demande);
        }

        Map<Integer, BigDecimal> scores = new HashMap<>();
        for (DemandeOptimisation demande : demandes) scores.put(demande.getId(), calculerScore(demande, datePlanifiee));

        Comparator<DemandeOptimisation> ordre;
        if (glouton) {
            ordre = Comparator
                    .comparing((DemandeOptimisation d) -> scores.get(d.getId()), Comparator.reverseOrder())
                    .thenComparing(DemandeOptimisation::getDateSignalement)
                    .thenComparingInt(DemandeOptimisation::getId);
        } else {
            ordre = Comparator.comparing(DemandeOptimisation::getDateSignalement)
                    .thenComparingInt(DemandeOptimisation::getId);
        }
        demandes.sort(ordre);

        Map<Integer, BigDecimal> chargeProposee = new HashMap<>();
        List<PropositionAffectation> affectations = new ArrayList<>();
        List<DemandeOptimisation> demandesRestantes = new ArrayList<>();
        BigDecimal scoreTotal = BigDecimal.ZERO;
        int demandesCritiquesRestantes = 0;

        for (DemandeOptimisation demande : demandes) {
            List<TechnicienCandidat> eligibles = fournisseur.trouverEligibles(
                    demande.getCompetence(), datePlanifiee, demande.getDureeEstimeeHeures(),
                    new HashMap<>(chargeProposee));
            if (eligibles == null) {
                throw new IllegalStateException("Le fournisseur de techniciens a retourné une liste vide (null).");
            }
            if (eligibles.isEmpty()) {
                demandesRestantes.add(demande);
                if (demande.isCritique()) demandesCritiquesRestantes++;
                continue;
            }

            // M3 retourne les candidats dans l'ordre requis : charge, puis prénom.
            TechnicienCandidat choisi = eligibles.get(0);
            affectations.add(new PropositionAffectation(demande.getId(), choisi.getId(),
                    choisi.getPrenom(), demande.getDureeEstimeeHeures(), scores.get(demande.getId())));
            chargeProposee.merge(choisi.getId(), demande.getDureeEstimeeHeures(), BigDecimal::add);
            scoreTotal = scoreTotal.add(scores.get(demande.getId()));
        }

        return new ResultatOptimisation(glouton ? "GREEDY" : "FIFO", datePlanifiee,
                affectations, demandesRestantes, scoreTotal, demandesCritiquesRestantes);
    }

    private BigDecimal calculerScore(DemandeOptimisation demande, LocalDate datePlanifiee) {
        long joursAttente = ChronoUnit.DAYS.between(demande.getDateSignalement(), datePlanifiee);
        return BigDecimal.valueOf(demande.getPoidsPriorite())
                .multiply(BigDecimal.valueOf(1L + joursAttente));
    }
}
