package tn.enetcom.maintenance.demande.controller;

import com.google.gson.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import tn.enetcom.maintenance.common.Database;
import tn.enetcom.maintenance.demande.dao.DemandeDAOImpl;
import tn.enetcom.maintenance.demande.model.Demande;
import tn.enetcom.maintenance.demande.service.DemandeService;
import tn.enetcom.maintenance.planning.service.WorkflowService;
import tn.enetcom.maintenance.equipement.dao.EquipementDAOImpl;
import tn.enetcom.maintenance.equipement.service.EquipementService;
import java.io.IOException;
import java.sql.*;
import java.time.*;
import java.util.*;

@WebServlet("/api/demandes/*")
public class DemandeController extends HttpServlet {
    private final DemandeService demandes=new DemandeService(new DemandeDAOImpl());
    private final WorkflowService workflow=new WorkflowService();

    private record Session(int id,String role) {}
    private Session session(HttpServletRequest req) {
        HttpSession s=req.getSession(false);
        if (s==null || !(s.getAttribute("userId") instanceof Number id)) return null;
        return new Session(id.intValue(),String.valueOf(s.getAttribute("role")).toUpperCase(Locale.ROOT));
    }
    private boolean manager(Session s) { return s.role().equals("MAINTENANCE_MANAGER"); }
    private boolean requester(Session s) { return s.role().equals("REQUESTER"); }
    private boolean technician(Session s) { return s.role().equals("TECHNICIAN"); }
    private boolean affectee(int demande,int utilisateur) throws SQLException {
        try (Connection c=Database.getConnection(); PreparedStatement p=c.prepareStatement("""
            SELECT 1 FROM AFFECTATIONS a JOIN TECHNICIENS t ON t.technicien_id=a.technicien_id
            WHERE a.demande_id=? AND t.utilisateur_id=? AND a.statut='validated'
            """)) {
            p.setInt(1,demande); p.setInt(2,utilisateur);
            try (ResultSet r=p.executeQuery()) { return r.next(); }
        }
    }
    private boolean visible(Session s,Demande d) throws SQLException {
        return manager(s) || requester(s) && d.getDemandeurId()==s.id()
            || technician(s) && affectee(d.getId(),s.id());
    }
    private void json(HttpServletResponse resp,Object value) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        resp.getWriter().write(new Gson().toJson(value));
    }
    private JsonObject corps(HttpServletRequest req) throws IOException {
        JsonElement e=JsonParser.parseReader(req.getReader());
        if (!e.isJsonObject()) throw new IllegalArgumentException("Objet JSON attendu.");
        return e.getAsJsonObject();
    }
    private String texte(JsonObject b,String key) {
        if (!b.has(key) || b.get(key).isJsonNull()) throw new IllegalArgumentException("Champ manquant : "+key);
        return b.get(key).getAsString();
    }
    private int entier(JsonObject b,String key) { return Integer.parseInt(texte(b,key)); }
    private double nombre(JsonObject b,String key) { return Double.parseDouble(texte(b,key)); }
    private int id(String path) {
        if (path==null || !path.matches("/[0-9]+(?:/[a-z]+)?")) throw new IllegalArgumentException("Route inconnue.");
        return Integer.parseInt(path.split("/")[1]);
    }
    private void erreur(HttpServletResponse resp,Exception ex) throws IOException {
        if (ex instanceof tn.enetcom.maintenance.demande.exception.DemandeNotFoundException) resp.setStatus(404);
        else if (ex instanceof IllegalStateException || ex instanceof tn.enetcom.maintenance.demande.exception.TransitionInterditeException) resp.setStatus(409);
        else if (ex instanceof SQLException) { resp.setStatus(500); getServletContext().log("Opération demande impossible",ex); }
        else resp.setStatus(400);
        json(resp,Map.of("message",ex instanceof SQLException ? "Opération indisponible." : String.valueOf(ex.getMessage())));
    }
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse resp) throws IOException {
        Session s=session(req); if (s==null) { resp.sendError(401); return; }
        try {
            String path=req.getPathInfo();
            if ("/equipements".equals(path)) {
                resp.setContentType("application/json;charset=UTF-8");
                resp.getWriter().write(tn.enetcom.maintenance.common.JsonUtil.equipementsToJson(
                    new EquipementService(new EquipementDAOImpl()).listerParLieu(null)));
                return;
            }
            if (path==null || path.equals("/")) {
                List<Demande> result=new ArrayList<>();
                for (Demande d:demandes.listerToutes()) if (visible(s,d)) result.add(d);
                resp.setContentType("application/json;charset=UTF-8");
                resp.getWriter().write(tn.enetcom.maintenance.common.JsonUtil.demandesToJson(result));
            } else {
                Demande d=demandes.get(id(path));
                if (!visible(s,d)) { resp.sendError(403); return; }
                resp.setContentType("application/json;charset=UTF-8");
                resp.getWriter().write(tn.enetcom.maintenance.common.JsonUtil.demandeToJson(d));
            }
        } catch (Exception ex) { erreur(resp,ex); }
    }
    @Override protected void doPost(HttpServletRequest req,HttpServletResponse resp) throws IOException {
        Session s=session(req); if (s==null) { resp.sendError(401); return; }
        try {
            String path=req.getPathInfo();
            if (path==null || path.equals("/")) {
                if (!requester(s)) { resp.sendError(403); return; }
                JsonObject b=corps(req);
                int id=workflow.creer(s.id(),entier(b,"equipementId"),entier(b,"competenceId"),
                    texte(b,"description"),texte(b,"priorite"),nombre(b,"dureeEstimeeHeures"),
                    LocalDateTime.parse(texte(b,"dateSignalement")));
                resp.setStatus(201); json(resp,Map.of("id",id)); return;
            }
            int id=id(path);
            String[] parts=path.split("/");
            if (parts.length!=3) { resp.sendError(404); return; }
            Demande d=demandes.get(id);
            if (!visible(s,d)) { resp.sendError(403); return; }
            switch (parts[2]) {
                case "assigner" -> {
                    if (!manager(s)) { resp.sendError(403); return; }
                    JsonObject b=corps(req);
                    int a=workflow.affecter(s.id(),id,entier(b,"technicienId"),LocalDate.parse(texte(b,"date")));
                    json(resp,Map.of("affectationId",a));
                }
                case "demarrer" -> {
                    if (!technician(s)) { resp.sendError(403); return; }
                    JsonObject b=corps(req);
                    LocalDateTime debut=b.has("dateDebut") ? LocalDateTime.parse(texte(b,"dateDebut")) : LocalDateTime.now();
                    workflow.demarrer(s.id(),id,debut); json(resp,Map.of("ok",true));
                }
                case "terminer" -> {
                    if (!technician(s)) { resp.sendError(403); return; }
                    JsonObject b=corps(req);
                    workflow.terminer(s.id(),id,texte(b,"causePanne"),texte(b,"actionRealisee"),
                        nombre(b,"dureeReelleHeures"),LocalDateTime.parse(texte(b,"dateFin")));
                    json(resp,Map.of("ok",true));
                }
                case "annuler" -> {
                    if (!manager(s) && !(requester(s) && d.getStatut()!=Demande.Statut.IN_PROGRESS)) { resp.sendError(403); return; }
                    workflow.annuler(s.id(),id); json(resp,Map.of("ok",true));
                }
                default -> resp.sendError(404);
            }
        } catch (Exception ex) { erreur(resp,ex); }
    }
    @Override protected void doPut(HttpServletRequest req,HttpServletResponse resp) throws IOException {
        Session s=session(req); if (s==null) { resp.sendError(401); return; }
        try {
            int id=id(req.getPathInfo()); Demande d=demandes.get(id);
            if (!visible(s,d) || (!manager(s) && !requester(s))) { resp.sendError(403); return; }
            if (d.getStatut()!=Demande.Statut.OPEN) throw new IllegalStateException("Seule une demande ouverte peut être modifiée.");
            JsonObject b=corps(req);
            workflow.modifierDemande(s.id(),id,
                b.has("equipementId") ? entier(b,"equipementId") : d.getEquipementId(),
                b.has("competenceId") ? entier(b,"competenceId") : d.getCompetenceId(),
                b.has("description") ? texte(b,"description") : d.getDescription(),
                b.has("priorite") ? texte(b,"priorite") : d.getPriorite().name(),
                b.has("dureeEstimeeHeures") ? nombre(b,"dureeEstimeeHeures") : d.getDureeEstimeeHeures());
            json(resp,Map.of("ok",true));
        } catch (Exception ex) { erreur(resp,ex); }
    }
}
