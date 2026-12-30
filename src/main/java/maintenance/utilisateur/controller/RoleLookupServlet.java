package maintenance.utilisateur.controller;

import maintenance.utilisateur.dao.UserDAO;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;
import java.util.Optional;

@WebServlet("/login/role")
public class RoleLookupServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final UserDAO USER_DAO = new UserDAO();
    private static final Map<String, String> LABELS = Map.of(
            "maintenance_manager", "Responsable",
            "requester", "Demandeur",
            "technician", "Technicien");

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");

        String email = request.getParameter("email");
        if (email == null || email.isBlank()) {
            response.setStatus(HttpServletResponse.SC_NO_CONTENT);
            return;
        }

        try {
            Optional<String> role = USER_DAO.findRoleByEmail(email);
            String label = role.map(LABELS::get).orElse(null);
            if (label == null) {
                response.setStatus(HttpServletResponse.SC_NO_CONTENT);
                return;
            }
            response.setContentType("text/plain");
            response.getWriter().write(label);
        } catch (SQLException e) {
            throw new ServletException("Impossible de récupérer le rôle du compte", e);
        }
    }
}
