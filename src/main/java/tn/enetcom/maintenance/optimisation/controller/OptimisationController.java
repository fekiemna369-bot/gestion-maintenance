package tn.enetcom.maintenance.optimisation.controller;

import com.google.gson.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import tn.enetcom.maintenance.common.Database;
import tn.enetcom.maintenance.optimisation.service.OptimisationIntegrationService;
import tn.enetcom.maintenance.planning.service.WorkflowService;
import java.io.IOException;
import java.sql.*;
import java.time.*;
import java.util.*;

@WebServlet("/api/optimisation/*")
public class OptimisationController extends HttpServlet {
    private final WorkflowService workflow=new WorkflowService();
    private final Gson json=new GsonBuilder().registerTypeAdapter(LocalDate.class,
        (JsonSerializer<LocalDate>)(d,t,c)->new JsonPrimitive(d.toString())).create();
    private Integer responsable(HttpServletRequest req) {
        HttpSession s=req.getSession(false);
        if (s==null || !(s.getAttribute("userId") instanceof Number id)
            || !"MAINTENANCE_MANAGER".equalsIgnoreCase(String.valueOf(s.getAttribute("role")))) return null;
        return id.intValue();
    }
    private void repondre(HttpServletResponse resp,Object o) throws IOException {
        resp.setContentType("application/json;charset=UTF-8"); resp.getWriter().write(json.toJson(o));
    }
    private void erreur(HttpServletResponse resp,Exception e) throws IOException {
        if (e instanceof SQLException) {
            getServletContext().log("Planification impossible",e); resp.setStatus(500);
            repondre(resp,Map.of("message","Opération de planification indisponible."));
        } else {
            resp.setStatus(e instanceof IllegalStateException ? 409 : 400);
            repondre(resp,Map.of("message",String.valueOf(e.getMessage())));
        }
    }
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse resp) throws IOException {
        if (responsable(req)==null) { resp.sendError(403); return; }
        try {
            String path=req.getPathInfo();
            if ("/comparer".equals(path)) {
                var date=LocalDate.parse(req.getParameter("date"));
                repondre(resp,OptimisationIntegrationService.depuisBaseDeDonnees().comparer(date));
            } else if ("/brouillons".equals(path)) {
                List<Map<String,Object>> plans=new ArrayList<>();
                try (Connection c=Database.getConnection();
                     PreparedStatement p=c.prepareStatement("""
                        SELECT p.planification_id,p.date_planifiee,p.score_total,a.demande_id,
                          a.technicien_id,u.prenom FROM PLANIFICATIONS p
                        JOIN AFFECTATIONS a ON a.planification_id=p.planification_id AND a.statut='proposed'
                        JOIN TECHNICIENS t ON t.technicien_id=a.technicien_id
                        JOIN UTILISATEURS u ON u.utilisateur_id=t.utilisateur_id
                        WHERE p.statut='proposed' ORDER BY p.planification_id DESC,a.demande_id
                        """); ResultSet r=p.executeQuery()) {
                    Map<Integer,Map<String,Object>> groupes=new LinkedHashMap<>();
                    while(r.next()) {
                        int id=r.getInt(1);
                        var plan=groupes.computeIfAbsent(id,k->{
                            var m=new LinkedHashMap<String,Object>(); m.put("id",k); m.put("lignes",new ArrayList<Map<String,Object>>()); return m;
                        });
                        plan.put("date",r.getDate(2).toString()); plan.put("score",r.getBigDecimal(3));
                        @SuppressWarnings("unchecked") var lignes=(List<Map<String,Object>>)plan.get("lignes");
                        lignes.add(Map.of("demandeId",r.getInt(4),"technicienId",r.getInt(5),"technicien",r.getString(6)));
                    }
                    plans.addAll(groupes.values());
                }
                repondre(resp,plans);
            } else resp.sendError(404);
        } catch (Exception e) { erreur(resp,e); }
    }
    @Override protected void doPost(HttpServletRequest req,HttpServletResponse resp) throws IOException {
        Integer user=responsable(req); if (user==null) { resp.sendError(403); return; }
        try {
            String path=req.getPathInfo();
            JsonObject body=JsonParser.parseReader(req.getReader()).getAsJsonObject();
            if ("/proposer".equals(path)) {
                var date=LocalDate.parse(body.get("date").getAsString());
                String methode=body.get("methode").getAsString();
                var service=OptimisationIntegrationService.depuisBaseDeDonnees();
                var comparaison=service.comparer(date);
                var resultat=switch(methode) {
                    case "GREEDY" -> comparaison.getGlouton();
                    case "FIFO" -> comparaison.getFifo();
                    default -> throw new IllegalArgumentException("Méthode inconnue.");
                };
                if (resultat.getAffectations().isEmpty()) throw new IllegalStateException("Aucune affectation possible.");
                repondre(resp,Map.of("id",service.enregistrerBrouillon(user,resultat)));
            } else if (path!=null && path.matches("/[0-9]+/(valider|modifier)")) {
                var parts=path.split("/"); int id=Integer.parseInt(parts[1]);
                if (parts[2].equals("valider")) workflow.valider(user,id);
                else workflow.modifierProposition(user,id,body.get("demandeId").getAsInt(),body.get("technicienId").getAsInt());
                repondre(resp,Map.of("ok",true));
            } else resp.sendError(404);
        } catch (Exception e) { erreur(resp,e); }
    }
}
