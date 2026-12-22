package tn.enetcom.maintenance.optimisation.service;

import org.junit.jupiter.api.Test;
import tn.enetcom.maintenance.optimisation.model.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class OptimisationServiceTest {
    private static final LocalDate NOV16=LocalDate.of(2026,11,16);
    private static DemandeOptimisation demande(int id,String skill,int poids,int heures,int jour) {
        return new DemandeOptimisation(id,skill,poids,poids==8,BigDecimal.valueOf(heures),
            LocalDate.of(2026,11,jour));
    }
    private static final Map<Integer,String> NOMS=Map.of(1,"Samir",2,"Hela",3,"Walid");
    private static final Map<Integer,Set<String>> SKILLS=Map.of(
        1,Set.of("reseau","materiel"),2,Set.of("materiel","logiciel"),3,Set.of("logiciel"));
    private final FournisseurTechniciensEligibles candidats=(skill,date,duree,charge) -> {
        var ids=new ArrayList<>(NOMS.keySet());
        ids.removeIf(id -> !SKILLS.get(id).contains(skill)
            || charge.getOrDefault(id,BigDecimal.ZERO).add(duree).compareTo(BigDecimal.valueOf(8))>0);
        ids.sort(Comparator.comparing((Integer id)->charge.getOrDefault(id,BigDecimal.ZERO))
            .thenComparing(NOMS::get));
        return ids.stream().map(id->new TechnicienCandidat(id,NOMS.get(id))).toList();
    };
    @Test void scenarioCinq() throws Exception {
        var demandes=List.of(demande(5,"materiel",1,4,9),demande(6,"reseau",8,6,13),
            demande(7,"materiel",2,3,10),demande(8,"logiciel",4,5,12),
            demande(9,"reseau",2,4,11),demande(10,"reseau",4,3,20));
        var comparaison=new OptimisationService().comparer(NOV16,demandes,candidats);
        var glouton=comparaison.getGlouton();
        assertEquals(66,glouton.getScoreTotal().intValue());
        assertEquals(54,comparaison.getFifo().getScoreTotal().intValue());
        assertEquals(0,glouton.getDemandesCritiquesRestantes());
        assertEquals(1,comparaison.getFifo().getDemandesCritiquesRestantes());
        assertEquals(List.of(6,8,7),glouton.getAffectations().stream()
            .map(PropositionAffectation::getDemandeId).toList());
    }
    @Test void scenarioSept() throws Exception {
        var r=new OptimisationService().optimiserGlouton(NOV16.plusDays(1),
            List.of(demande(5,"materiel",8,4,9),demande(9,"reseau",2,4,11)),candidats);
        assertEquals(86,r.getScoreTotal().intValue());
        assertEquals(List.of(2,1),r.getAffectations().stream()
            .map(PropositionAffectation::getTechnicienId).toList());
    }
}

