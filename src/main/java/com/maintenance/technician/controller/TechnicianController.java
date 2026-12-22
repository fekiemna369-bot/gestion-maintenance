package com.maintenance.technician.controller;

import com.maintenance.technician.model.Technician;
import com.maintenance.technician.repository.TechnicianRepository;
import com.maintenance.technician.service.ConflictException;
import com.maintenance.technician.service.TechnicianService;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Contrôleur du module techniciens (Jakarta EE). Répond en JSON aux pages HTML/JS.
 *
 * Lecture (GET) :
 *   /api/techniciens                                  liste des techniciens
 *   /api/techniciens/{id}                             un technicien
 *   /api/techniciens/competences                      les 3 compétences
 *   /api/techniciens/candidats                        comptes technicien sans fiche (pour « Ajouter »)
 *   /api/techniciens/charge?date=2026-11-16           charge de tous les techniciens ce jour
 *   /api/techniciens/{id}/disponibilite?date=...      disponible ? charge ? capacité restante ?
 *   /api/techniciens/{id}/indisponibilites?du=&au=    indisponibilités (bornes facultatives)
 *
 * Écriture (POST, formulaire classique, réservé au responsable) :
 *   /api/techniciens                                  ajouter : utilisateurId, capacite, competences (plusieurs)
 *   /api/techniciens/{id}/modifier                    capacite, competences (plusieurs)
 *   /api/techniciens/{id}/supprimer
 *   /api/techniciens/{id}/indisponibilites            du, au (facultatif), motif
 *   /api/techniciens/indisponibilites/{id}/supprimer
 *
 * On utilise POST + /modifier et /supprimer plutôt que PUT/DELETE, car les servlets ne lisent
 * pas automatiquement les paramètres de formulaire envoyés en PUT/DELETE.
 */
@WebServlet("/api/techniciens/*")
public class TechnicianController extends HttpServlet {

    // ---- À aligner avec le module 1 (authentification) ----
    static final String SESSION_USER_ID = "userId";   // Long (posé par M1) : UTILISATEURS.utilisateur_id
    static final String SESSION_ROLE = "role";        // String  : UTILISATEURS.role
    static final String ROLE_MANAGER = "maintenance_manager";
    static final String ROLE_TECHNICIAN = "technician";

    private TechnicianService service;

    @Override
    public void init() throws ServletException {
        // Paramètres de connexion lus dans web.xml (<context-param>), avec des valeurs par défaut.
        ServletContext ctx = getServletContext();
        String url = param(ctx, "db.url", "jdbc:mysql://localhost:3306/gestion_maintenance");
        String user = param(ctx, "db.user", "root");
        String password = param(ctx, "db.password", "");
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new ServletException("Driver MySQL introuvable : ajoutez mysql-connector-j dans WEB-INF/lib", e);
        }
        TechnicianRepository repo = new TechnicianRepository(() -> DriverManager.getConnection(url, user, password));
        service = new TechnicianService(repo);
    }

    // ================================================================ GET

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(req, resp, () -> {
            String[] p = path(req);
            String role = role(req);

            // /api/techniciens/competences
            if (p.length == 1 && p[0].equals("competences")) {
                requireLoggedIn(req);
                return ok(resp, Json.skills(service.getAllSkills()));
            }

            // /api/techniciens/candidats
            if (p.length == 1 && p[0].equals("candidats")) {
                requireManager(req);
                return ok(resp, Json.candidates(service.getCandidates()));
            }

            // /api/techniciens/charge?date=...
            if (p.length == 1 && p[0].equals("charge")) {
                requireManager(req);
                return ok(resp, Json.dailyLoads(service.getLoadsForDay(dateParam(req, "date", true))));
            }

            // /api/techniciens
            if (p.length == 0) {
                requireManager(req);
                return ok(resp, Json.technicians(service.getAllTechnicians()));
            }

            int id = intSegment(p[0]);
            requireManagerOrSelf(req, id);

            // /api/techniciens/{id}
            if (p.length == 1) {
                return ok(resp, Json.technician(service.getTechnician(id)));
            }

            // /api/techniciens/{id}/disponibilite?date=...
            if (p.length == 2 && p[1].equals("disponibilite")) {
                LocalDate date = dateParam(req, "date", true);
                boolean available = service.isAvailable(id, date);
                String json = "{\"technicienId\":" + id
                        + ",\"date\":" + Json.date(date)
                        + ",\"disponible\":" + available
                        + ",\"charge\":" + Json.num(service.getDailyLoad(id, date))
                        + ",\"restant\":" + Json.num(service.getRemainingCapacity(id, date)) + "}";
                return ok(resp, json);
            }

            // /api/techniciens/{id}/indisponibilites?du=&au=
            if (p.length == 2 && p[1].equals("indisponibilites")) {
                return ok(resp, Json.unavailabilities(service.getUnavailabilities(
                        id, dateParam(req, "du", false), dateParam(req, "au", false))));
            }

            throw new NotFound();
        });
    }

    // ================================================================ POST

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.setCharacterEncoding("UTF-8");
        handle(req, resp, () -> {
            requireManager(req);
            String[] p = path(req);

            // POST /api/techniciens  -> ajouter
            if (p.length == 0) {
                int userId = intParam(req, "utilisateurId");
                int id = service.createTechnician(userId, decimalParam(req, "capacite"), skillIds(req));
                resp.setStatus(HttpServletResponse.SC_CREATED);
                return write(resp, Json.technician(service.getTechnician(id)));
            }

            // POST /api/techniciens/indisponibilites/{id}/supprimer
            if (p.length == 3 && p[0].equals("indisponibilites") && p[2].equals("supprimer")) {
                service.deleteUnavailability(intSegment(p[1]));
                return ok(resp, Json.message("Indisponibilité supprimée."));
            }

            if (p.length != 2) throw new NotFound();
            int id = intSegment(p[0]);

            switch (p[1]) {
                case "modifier": {
                    // competences absent du formulaire = on ne touche pas aux compétences
                    List<Integer> skills = req.getParameterValues("competences") == null
                            && req.getParameter("competencesVides") == null ? null : skillIds(req);
                    service.updateTechnician(id, decimalParam(req, "capacite"), skills);
                    return ok(resp, Json.technician(service.getTechnician(id)));
                }
                case "supprimer":
                    service.deleteTechnician(id);
                    return ok(resp, Json.message("Technicien supprimé."));

                case "indisponibilites": {
                    LocalDate from = dateParam(req, "du", true);
                    LocalDate to = dateParam(req, "au", false);
                    List<LocalDate> daysWithWork =
                            service.declareUnavailability(id, from, to, req.getParameter("motif"));
                    String warning = daysWithWork.isEmpty() ? null
                            : "Attention : ce technicien a déjà des interventions ces jours-là, à réaffecter.";
                    return ok(resp, "{\"message\":\"Indisponibilité enregistrée.\""
                            + ",\"joursAvecInterventions\":" + Json.dates(daysWithWork)
                            + ",\"avertissement\":" + Json.str(warning) + "}");
                }
                default:
                    throw new NotFound();
            }
        });
    }

    // ================================================================ gestion des erreurs

    @FunctionalInterface
    private interface Action {
        Void run() throws Exception;
    }

    /** Toutes les réponses passent ici : les exceptions deviennent un JSON d'erreur avec le bon code HTTP. */
    private void handle(HttpServletRequest req, HttpServletResponse resp, Action action) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        try {
            action.run();
        } catch (ConflictException e) {
            int status = e.getRule() == ConflictException.Rule.DONNEE_INVALIDE
                    ? HttpServletResponse.SC_BAD_REQUEST
                    : HttpServletResponse.SC_CONFLICT;
            fail(resp, status, e.getRule().name(), e.getMessage());
        } catch (Unauthorized e) {
            fail(resp, HttpServletResponse.SC_UNAUTHORIZED, "NON_CONNECTE", "Vous devez être connecté.");
        } catch (Forbidden e) {
            fail(resp, HttpServletResponse.SC_FORBIDDEN, "ACCES_REFUSE",
                    "Accès refusé : cet écran est réservé au responsable de maintenance.");
        } catch (NotFound e) {
            fail(resp, HttpServletResponse.SC_NOT_FOUND, "INTROUVABLE", "Route inconnue.");
        } catch (BadRequest e) {
            fail(resp, HttpServletResponse.SC_BAD_REQUEST, "DONNEE_INVALIDE", e.getMessage());
        } catch (SQLException e) {
            log("Erreur SQL module techniciens", e);
            fail(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "ERREUR_BASE",
                    "Erreur de base de données.");
        } catch (Exception e) {
            log("Erreur module techniciens", e);
            fail(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "ERREUR_SERVEUR", "Erreur interne.");
        }
    }

    private static class Unauthorized extends RuntimeException { }
    private static class Forbidden extends RuntimeException { }
    private static class NotFound extends RuntimeException { }
    private static class BadRequest extends RuntimeException {
        BadRequest(String message) { super(message); }
    }

    // ================================================================ contrôle des rôles

    private String role(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        return s == null ? null : (String) s.getAttribute(SESSION_ROLE);
    }

    private void requireLoggedIn(HttpServletRequest req) {
        if (role(req) == null) throw new Unauthorized();
    }

    private void requireManager(HttpServletRequest req) {
        requireLoggedIn(req);
        if (!ROLE_MANAGER.equals(role(req))) throw new Forbidden();
    }

    /** Le responsable voit tout ; un technicien ne voit que sa propre fiche. */
    private void requireManagerOrSelf(HttpServletRequest req, int technicianId) throws SQLException {
        requireLoggedIn(req);
        String role = role(req);
        if (ROLE_MANAGER.equals(role)) return;
        if (ROLE_TECHNICIAN.equals(role)) {
            // M1 stocke userId en long : on passe par Number pour éviter ClassCastException
            Object attr = req.getSession(false).getAttribute(SESSION_USER_ID);
            Integer userId = attr == null ? null : ((Number) attr).intValue();
            Optional<Technician> me = userId == null ? Optional.empty() : service.getTechnicianByUserId(userId);
            if (me.isPresent() && me.get().getId() == technicianId) return;
        }
        throw new Forbidden();
    }

    // ================================================================ lecture des paramètres

    private static String[] path(HttpServletRequest req) {
        String info = req.getPathInfo();
        if (info == null || info.equals("/")) return new String[0];
        return info.replaceAll("^/+|/+$", "").split("/+");
    }

    private static int intSegment(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            throw new NotFound();
        }
    }

    private static int intParam(HttpServletRequest req, String name) {
        String v = req.getParameter(name);
        if (v == null || v.isBlank()) throw new BadRequest("Le champ " + name + " est obligatoire.");
        try {
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            throw new BadRequest("Le champ " + name + " doit être un nombre entier.");
        }
    }

    private static BigDecimal decimalParam(HttpServletRequest req, String name) {
        String v = req.getParameter(name);
        if (v == null || v.isBlank()) return null;
        try {
            return new BigDecimal(v.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new BadRequest("Le champ " + name + " doit être un nombre.");
        }
    }

    private static LocalDate dateParam(HttpServletRequest req, String name, boolean required) {
        String v = req.getParameter(name);
        if (v == null || v.isBlank()) {
            if (required) throw new BadRequest("Le champ " + name + " est obligatoire (format AAAA-MM-JJ).");
            return null;
        }
        try {
            return LocalDate.parse(v.trim());
        } catch (DateTimeParseException e) {
            throw new BadRequest("Le champ " + name + " doit être une date au format AAAA-MM-JJ.");
        }
    }

    /** competences=1&competences=2 (cases à cocher avec le même name). */
    private static List<Integer> skillIds(HttpServletRequest req) {
        List<Integer> ids = new ArrayList<>();
        String[] values = req.getParameterValues("competences");
        if (values == null) return ids;
        for (String v : values) {
            try {
                ids.add(Integer.parseInt(v.trim()));
            } catch (NumberFormatException e) {
                throw new BadRequest("Compétence invalide : " + v);
            }
        }
        return ids;
    }

    private static String param(ServletContext ctx, String name, String defaultValue) {
        String v = ctx.getInitParameter(name);
        return v == null ? defaultValue : v;
    }

    // ================================================================ écriture de la réponse

    private static Void ok(HttpServletResponse resp, String json) throws IOException {
        resp.setStatus(HttpServletResponse.SC_OK);
        return write(resp, json);
    }

    private static Void write(HttpServletResponse resp, String json) throws IOException {
        resp.getWriter().write(json);
        return null;
    }

    private static void fail(HttpServletResponse resp, int status, String rule, String message) throws IOException {
        resp.setStatus(status);
        resp.getWriter().write(Json.error(rule, message));
    }
}
