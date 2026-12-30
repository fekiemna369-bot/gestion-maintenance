package tn.enetcom.maintenance.optimisation.service;

import com.maintenance.technician.model.Skill;
import com.maintenance.technician.repository.TechnicianRepository;
import com.maintenance.technician.service.TechnicianService;
import tn.enetcom.maintenance.common.Database;
import tn.enetcom.maintenance.demande.dao.DemandeDAO;
import tn.enetcom.maintenance.demande.dao.DemandeDAOImpl;
import tn.enetcom.maintenance.demande.model.Demande;
import tn.enetcom.maintenance.optimisation.dao.PlanificationDAO;
import tn.enetcom.maintenance.optimisation.model.ComparaisonOptimisation;
import tn.enetcom.maintenance.optimisation.model.DemandeOptimisation;
import tn.enetcom.maintenance.optimisation.model.ResultatOptimisation;
import tn.enetcom.maintenance.optimisation.model.TechnicienCandidat;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Relie les algorithmes M5 aux demandes M4 et aux règles techniciens M3. */
public final class OptimisationIntegrationService {
    private final DemandeDAO demandes;
    private final TechnicianService techniciens;
    private final OptimisationService moteur;
    private final PlanificationDAO planifications;

    public OptimisationIntegrationService(DemandeDAO demandes, TechnicianService techniciens) {
        this(demandes, techniciens, new OptimisationService(),
                new PlanificationDAO(Database::getConnection));
    }

    /** Crée les services intégrés avec la connexion JDBC commune de l'application. */
    public static OptimisationIntegrationService depuisBaseDeDonnees() {
        TechnicianRepository technicienRepository = new TechnicianRepository(Database::getConnection);
        return new OptimisationIntegrationService(new DemandeDAOImpl(),
                new TechnicianService(technicienRepository));
    }

    public OptimisationIntegrationService(DemandeDAO demandes, TechnicianService techniciens,
                                          OptimisationService moteur, PlanificationDAO planifications) {
        if (demandes == null || techniciens == null || moteur == null || planifications == null) {
            throw new IllegalArgumentException("Les dépendances d'intégration sont obligatoires.");
        }
        this.demandes = demandes;
        this.techniciens = techniciens;
        this.moteur = moteur;
        this.planifications = planifications;
    }

    /** Calcule les deux propositions M5 à partir des demandes M4 ouvertes à la date choisie. */
    public ComparaisonOptimisation comparer(LocalDate datePlanifiee) throws SQLException {
        if (datePlanifiee == null) throw new IllegalArgumentException("La date de planification est obligatoire.");
        Map<Integer, String> nomsCompetences = techniciens.getAllSkills().stream()
                .collect(Collectors.toMap(Skill::getId, Skill::getName));
        List<DemandeOptimisation> ouvertes = demandes.findByStatut(Demande.Statut.OPEN).stream()
                .filter(d -> !d.getDateSignalement().toLocalDate().isAfter(datePlanifiee))
                .map(d -> convertir(d, nomsCompetences))
                .collect(Collectors.toList());
        return moteur.comparer(datePlanifiee, ouvertes, this::trouverTechniciensEligibles);
    }

    /** Enregistre la proposition choisie comme brouillon ; les demandes restent ouvertes jusqu'à validation. */
    public int enregistrerBrouillon(int responsableId, ResultatOptimisation proposition) throws SQLException {
        return planifications.enregistrerProposition(responsableId, proposition);
    }

    private DemandeOptimisation convertir(Demande demande, Map<Integer, String> nomsCompetences) {
        String competence = nomsCompetences.get(demande.getCompetenceId());
        if (competence == null) {
            throw new IllegalStateException("Compétence introuvable pour la demande " + demande.getId()
                    + " (competence_id=" + demande.getCompetenceId() + ").");
        }
        return new DemandeOptimisation(demande.getId(), competence,
                demande.getPriorite().getPoids(), demande.getPriorite() == Demande.Priorite.CRITICAL,
                BigDecimal.valueOf(demande.getDureeEstimeeHeures()),
                demande.getDateSignalement().toLocalDate());
    }

    private List<TechnicienCandidat> trouverTechniciensEligibles(
            String competence, LocalDate date, BigDecimal duree,
            Map<Integer, BigDecimal> chargeDejaProposee) throws SQLException {
        Map<Integer, BigDecimal> charge = chargeDejaProposee == null ? new HashMap<>() : chargeDejaProposee;
        return techniciens.findEligible(competence, date, duree, charge).stream()
                .map(t -> new TechnicienCandidat(t.getId(), t.getFirstName()))
                .collect(Collectors.toList());
    }
}
