package tn.enetcom.maintenance.optimisation.service;

import tn.enetcom.maintenance.optimisation.model.TechnicienCandidat;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Interface d'adaptation vers M3. L'implémentation appelle
 * TechnicianService.findEligible(...).
 * Les candidats retournés sont triés par charge journalière prévisionnelle,
 * puis par prénom.
 */
@FunctionalInterface
public interface FournisseurTechniciensEligibles {
    List<TechnicienCandidat> trouverEligibles(String competence, LocalDate date,
                                               BigDecimal dureeHeures,
                                               Map<Integer, BigDecimal> chargeDejaProposee)
            throws SQLException;
}
