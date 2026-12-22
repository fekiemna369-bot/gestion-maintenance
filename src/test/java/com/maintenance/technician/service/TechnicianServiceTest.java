package com.maintenance.technician.service;

import com.maintenance.technician.model.*;
import com.maintenance.technician.repository.TechnicianRepository;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class TechnicianServiceTest {
    private final LocalDate day=LocalDate.of(2026,11,23);
    private Technician technicien(int id,String name,String... skills) {
        var t=new Technician(id,id,name,"Test",BigDecimal.valueOf(8));
        t.setSkills(Arrays.stream(skills).map(s->new Skill(1,s)).toList());
        return t;
    }
    private TechnicianService service() {
        var list=List.of(technicien(1,"Samir","reseau","materiel"),
            technicien(2,"Hela","materiel","logiciel"),technicien(3,"Walid","logiciel"));
        var repo=new TechnicianRepository(()->{ throw new java.sql.SQLException("Unexpected database access"); }) {
            @Override public List<Technician> findAll() { return list; }
            @Override public Optional<Technician> findById(int id) {
                return list.stream().filter(t->t.getId()==id).findFirst();
            }
            @Override public boolean isUnavailable(int id,LocalDate date) { return id==2 && date.equals(day); }
            @Override public BigDecimal sumDailyLoad(int id,LocalDate date) {
                return id==1 ? BigDecimal.valueOf(6) : BigDecimal.ZERO;
            }
        };
        return new TechnicianService(repo);
    }
    @Test void conflitsDuScenarioTrois() {
        var s=service();
        var skill=assertThrows(ConflictException.class,()->s.checkCanAssign(3,"reseau",day,BigDecimal.valueOf(3)));
        assertEquals(ConflictException.Rule.COMPETENCE_MANQUANTE,skill.getRule());
        var absence=assertThrows(ConflictException.class,()->s.checkCanAssign(2,"materiel",day,BigDecimal.valueOf(2)));
        assertEquals(ConflictException.Rule.TECHNICIEN_INDISPONIBLE,absence.getRule());
        var capacity=assertThrows(ConflictException.class,()->s.checkCanAssign(1,"reseau",day,BigDecimal.valueOf(3)));
        assertEquals(ConflictException.Rule.CAPACITE_DEPASSEE,capacity.getRule());
        assertDoesNotThrow(()->s.checkCanAssign(1,"reseau",day,BigDecimal.valueOf(2)));
    }
    @Test void candidatsRespectentAbsencesEtChargeProposee() throws Exception {
        var s=service();
        assertTrue(s.findEligible("reseau",day,BigDecimal.valueOf(3)).isEmpty());
        assertTrue(s.findEligible("materiel",day,BigDecimal.valueOf(2),Map.of(1,BigDecimal.ONE)).isEmpty());
        assertEquals(3,s.findEligible("logiciel",day,BigDecimal.valueOf(4)).get(0).getId());
    }
}
