package maintenance.utilisateur.controller;

import maintenance.utilisateur.dao.UserDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.SQLException;

@WebServlet("/app/profil/modifier")
public class ProfileEditServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final UserDAO USER_DAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.getRequestDispatcher("/WEB-INF/views/profil-modifier.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        String nom = value(request, "nom");
        String prenom = value(request, "prenom");
        String email = value(request, "email").toLowerCase();

        request.setAttribute("nom", nom);
        request.setAttribute("prenom", prenom);
        request.setAttribute("email", email);
        if (nom.isBlank() || prenom.isBlank() || email.isBlank()
                || nom.length() > 100 || prenom.length() > 100 || email.length() > 255
                || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            request.setAttribute("error", "Vérifiez le nom, le prénom et l'adresse e-mail.");
            doGet(request, response);
            return;
        }

        HttpSession session = request.getSession(false);
        long userId = ((Number) session.getAttribute("userId")).longValue();
        try {
            USER_DAO.updateProfile(userId, nom, prenom, email);
            session.setAttribute("nom", nom);
            session.setAttribute("prenom", prenom);
            session.setAttribute("email", email);
            response.sendRedirect(response.encodeRedirectURL(
                    request.getContextPath() + "/app/profil?updated=1"));
        } catch (SQLException e) {
            if (e.getSQLState() != null && e.getSQLState().startsWith("23")) {
                request.setAttribute("error", "Cette adresse e-mail est déjà utilisée.");
                doGet(request, response);
                return;
            }
            throw new ServletException("Impossible de modifier le profil", e);
        }
    }

    private static String value(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        return value == null ? "" : value.trim();
    }
}
