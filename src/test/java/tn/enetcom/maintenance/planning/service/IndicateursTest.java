package tn.enetcom.maintenance.planning.service;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class IndicateursTest {
    @Test void delaisCalendairesDuScenarioSix() {
        var debut=LocalDate.of(2026,11,2);
        var fin=LocalDate.of(2026,11,9);
        assertEquals(7,Indicateurs.jours(debut,fin));
        assertTrue(Indicateurs.dansDelai("normal",debut,fin));
        assertFalse(Indicateurs.dansDelai("normal",debut,fin.plusDays(1)));
        assertFalse(Indicateurs.dansDelai("normal",fin,debut));
    }
    @Test void priorites() {
        assertEquals(8,Indicateurs.poids("critical"));
        assertEquals(4,Indicateurs.poids("high"));
        assertEquals(2,Indicateurs.poids("normal"));
        assertEquals(1,Indicateurs.poids("low"));
        assertEquals(1,Indicateurs.delaiMax("critical"));
        assertEquals(3,Indicateurs.delaiMax("high"));
        assertEquals(14,Indicateurs.delaiMax("low"));
        assertThrows(IllegalArgumentException.class,()->Indicateurs.poids("unknown"));
    }
}

