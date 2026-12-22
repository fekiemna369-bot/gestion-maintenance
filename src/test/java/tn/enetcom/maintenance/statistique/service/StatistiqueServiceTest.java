package tn.enetcom.maintenance.statistique.service;

import org.junit.jupiter.api.Test;
import tn.enetcom.maintenance.statistique.dao.StatistiqueDAO;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class StatistiqueServiceTest {
    @Test void scenarioSix() {
        var t=new StatistiqueDAO.Termine("normal",LocalDate.of(2026,11,2),LocalDate.of(2026,11,9));
        var result=StatistiqueService.assembler(Map.of("open",4L,"assigned",3L,"in_progress",1L,"completed",1L),
            Map.of("materiel",4L,"reseau",4L,"logiciel",1L),Map.of(),List.of(t),List.of());
        assertEquals(9,result.total());
        assertEquals(4,result.enAttente());
        assertEquals(7.0,result.delaiMoyenJours().doubleValue());
        assertEquals(100.0,result.respectDelaisPourcent().doubleValue());
    }
    @Test void aucuneInterventionTerminee() {
        var result=StatistiqueService.assembler(Map.of(),Map.of(),Map.of(),List.of(),List.of());
        assertEquals(0,result.total());
        assertNull(result.delaiMoyenJours());
        assertNull(result.respectDelaisPourcent());
    }
}
