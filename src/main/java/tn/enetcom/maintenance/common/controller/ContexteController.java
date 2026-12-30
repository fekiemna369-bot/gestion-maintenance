package tn.enetcom.maintenance.common.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

@WebServlet("/api/contexte")
public class ContexteController extends HttpServlet {
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse resp) throws IOException {
        HttpSession s=req.getSession(false);
        if (s==null || s.getAttribute("userId")==null) { resp.sendError(401); return; }
        resp.setContentType("application/json;charset=UTF-8");
        resp.getWriter().write(new com.google.gson.Gson().toJson(
            java.util.Map.of("role",String.valueOf(s.getAttribute("role")).toUpperCase(java.util.Locale.ROOT))));
    }
}
