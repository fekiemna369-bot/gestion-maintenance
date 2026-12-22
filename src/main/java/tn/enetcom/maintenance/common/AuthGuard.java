package tn.enetcom.maintenance.common;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

public final class AuthGuard {

    private AuthGuard() {}

    public static boolean requireRole(HttpServletRequest req, HttpServletResponse resp, String role)
        throws IOException {
        var session=req.getSession(false);
        if (session==null || session.getAttribute("userId")==null) {
            resp.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return false;
        }
        String actual=String.valueOf(session.getAttribute("role"));
        boolean manager=actual.equalsIgnoreCase("maintenance_manager") || actual.equalsIgnoreCase("responsable");
        boolean requiredManager=role.equalsIgnoreCase("maintenance_manager") || role.equalsIgnoreCase("responsable");
        if (!(requiredManager && manager)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN,"Accès réservé au responsable de maintenance.");
            return false;
        }
        return true;
    }
}
