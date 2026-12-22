package tn.enetcom.maintenance.planning.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import tn.enetcom.maintenance.planning.dao.PlanningDAO;
import tn.enetcom.maintenance.planning.service.PlanningService;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

@WebServlet("/api/planning")
public class PlanningController extends ApiLecture {
    private final PlanningService service=new PlanningService(new PlanningDAO());
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse resp) throws IOException {
        if (!responsable(req,resp)) return;
        try {
            String valeur=req.getParameter("date");
            LocalDate date=valeur==null ? LocalDate.now() : LocalDate.parse(valeur);
            json(resp,service.pourJour(date));
        } catch (DateTimeParseException ex) {
            resp.sendError(400,"Date attendue au format AAAA-MM-JJ");
        } catch (SQLException ex) {
            getServletContext().log("Lecture du planning impossible",ex);
            resp.sendError(500);
        }
    }
}

