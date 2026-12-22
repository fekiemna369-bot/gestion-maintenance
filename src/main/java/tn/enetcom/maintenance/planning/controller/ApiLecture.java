package tn.enetcom.maintenance.planning.controller;

import com.google.gson.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.time.LocalDate;

public abstract class ApiLecture extends HttpServlet {
    private static final Gson JSON=new GsonBuilder()
        .registerTypeAdapter(LocalDate.class,(JsonSerializer<LocalDate>)(d,t,c) -> new JsonPrimitive(d.toString()))
        .create();
    protected boolean responsable(HttpServletRequest req,HttpServletResponse resp) throws IOException {
        HttpSession session=req.getSession(false);
        if (session==null || session.getAttribute("userId")==null) {
            resp.sendError(401); return false;
        }
        String role=String.valueOf(session.getAttribute("role"));
        if (!role.equalsIgnoreCase("maintenance_manager") && !role.equalsIgnoreCase("RESPONSABLE")
            && !role.equalsIgnoreCase("MAINTENANCE_MANAGER")) {
            resp.sendError(403); return false;
        }
        return true;
    }
    protected void json(HttpServletResponse resp,Object value) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control","no-store");
        JSON.toJson(value,resp.getWriter());
    }
}

