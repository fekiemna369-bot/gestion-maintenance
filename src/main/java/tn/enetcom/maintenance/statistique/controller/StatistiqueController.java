package tn.enetcom.maintenance.statistique.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import tn.enetcom.maintenance.planning.controller.ApiLecture;
import tn.enetcom.maintenance.statistique.dao.StatistiqueDAO;
import tn.enetcom.maintenance.statistique.service.StatistiqueService;
import java.io.IOException;
import java.sql.SQLException;

@WebServlet("/api/statistiques")
public class StatistiqueController extends ApiLecture {
    private final StatistiqueService service=new StatistiqueService(new StatistiqueDAO());
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse resp) throws IOException {
        if (!responsable(req,resp)) return;
        try { json(resp,service.calculer()); }
        catch (SQLException ex) {
            getServletContext().log("Calcul des statistiques impossible",ex);
            resp.sendError(500);
        }
    }
}

