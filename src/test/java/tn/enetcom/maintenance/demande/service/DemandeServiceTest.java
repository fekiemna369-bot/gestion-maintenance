package tn.enetcom.maintenance.demande.service;

import org.junit.jupiter.api.Test;
import tn.enetcom.maintenance.demande.dao.DemandeDAO;
import tn.enetcom.maintenance.demande.model.Demande;
import tn.enetcom.maintenance.demande.exception.*;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class DemandeServiceTest {
    static class Memo implements DemandeDAO {
        final Map<Integer,Demande> data=new HashMap<>();
        public Demande findById(int id) { return data.get(id); }
        public List<Demande> findAll() { return new ArrayList<>(data.values()); }
        public List<Demande> findByDemandeur(int id) {
            return findAll().stream().filter(d->d.getDemandeurId()==id).toList();
        }
        public List<Demande> findByStatut(Demande.Statut s) {
            return findAll().stream().filter(d->d.getStatut()==s).toList();
        }
        public int insert(Demande d) { int id=data.size()+1; d.setId(id); data.put(id,d); return id; }
        public boolean updateStatut(int id,Demande.Statut s) {
            if (!data.containsKey(id)) return false;
            data.get(id).setStatut(s); return true;
        }
        public boolean update(Demande d) { return data.replace(d.getId(),d)!=null; }
    }
    @Test void cycleEtCompteRendu() throws Exception {
        var dao=new Memo(); var service=new DemandeService(dao);
        var date=LocalDateTime.of(2026,11,2,9,0);
        var d=service.creer(1,1,1,"Écran",Demande.Priorite.NORMAL,2,date);
        assertEquals(Demande.Statut.OPEN,d.getStatut());
        assertThrows(TransitionInterditeException.class,()->service.demarrer(d.getId()));
        dao.updateStatut(d.getId(),Demande.Statut.ASSIGNED);
        service.demarrer(d.getId());
        assertThrows(CompteRenduManquantException.class,()->service.terminer(d.getId(),"","",0,null));
        assertEquals(Demande.Statut.IN_PROGRESS,d.getStatut());
        service.terminer(d.getId(),"Alimentation","Remplacement",2,date.plusDays(7));
        assertEquals(Demande.Statut.COMPLETED,d.getStatut());
    }
    @Test void dureeEtAnnulation() throws Exception {
        var service=new DemandeService(new Memo()); var date=LocalDateTime.of(2026,11,2,9,0);
        assertThrows(ValidationException.class,()->service.creer(1,1,1,"Panne",Demande.Priorite.NORMAL,10,date));
        var d=service.creer(1,1,1,"Panne",Demande.Priorite.NORMAL,1,date);
        service.annuler(d.getId(),"DEMANDEUR");
        assertEquals(Demande.Statut.CANCELLED,d.getStatut());
    }
}

