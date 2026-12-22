package tn.enetcom.maintenance.planning.controller;

import com.google.gson.Gson;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import tn.enetcom.maintenance.common.Database;
import tn.enetcom.maintenance.planning.service.JournalService;
import java.io.IOException;
import java.sql.SQLException;

@WebServlet("/api/journal")
public class JournalController extends ApiLecture {
    private final JournalService journal=new JournalService();
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse resp) throws IOException {
        if (!responsable(req,resp)) return;
        try {
            String raw=req.getParameter("utilisateurId");
            Integer id=raw==null || raw.isBlank() ? null : Integer.valueOf(raw);
            try (var c=Database.getConnection()) {
                resp.setContentType("application/json;charset=UTF-8");
                resp.getWriter().write(new Gson().toJson(journal.lister(c,id)));
            }
        } catch (NumberFormatException e) { resp.sendError(400,"Identifiant utilisateur invalide."); }
        catch (SQLException e) { getServletContext().log("Lecture du journal impossible",e); resp.sendError(500); }
    }
}
