package tn.enetcom.maintenance.planning.service;

import tn.enetcom.maintenance.planning.dao.PlanningDAO;
import tn.enetcom.maintenance.planning.model.EntreePlanning;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class PlanningService {
    private final PlanningDAO dao;
    public PlanningService(PlanningDAO dao) { this.dao=dao; }
    public List<EntreePlanning> pourJour(LocalDate date) throws SQLException {
        if (date==null) throw new IllegalArgumentException("Date obligatoire");
        return dao.pourJour(date);
    }
}

