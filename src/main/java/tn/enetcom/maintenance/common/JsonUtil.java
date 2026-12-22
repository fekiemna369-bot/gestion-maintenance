package tn.enetcom.maintenance.common;

import tn.enetcom.maintenance.equipement.model.Equipement;
import java.util.List;
import java.time.LocalDateTime;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import tn.enetcom.maintenance.demande.model.Demande;

public final class JsonUtil {
    private static final Gson JSON = new GsonBuilder()
            .registerTypeAdapter(LocalDateTime.class,
                (JsonSerializer<LocalDateTime>) (date, type, context) -> new JsonPrimitive(date.toString()))
            .create();

    private JsonUtil() {}

    public static String demandeToJson(Demande demande) {
        return JSON.toJson(demande);
    }

    public static String demandesToJson(List<Demande> demandes) {
        return JSON.toJson(demandes);
    }

    public static String equipementToJson(Equipement e) {
        return "{\"id\":" + e.getId()
                + ",\"designation\":\"" + esc(e.getDesignation())
                + "\",\"lieu\":\"" + esc(e.getLieu()) + "\"}";
    }

    public static String equipementsToJson(List<Equipement> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(equipementToJson(list.get(i)));
        }
        return sb.append(']').toString();
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("\\","\\\\").replace("\"","\\\"");
    }
}