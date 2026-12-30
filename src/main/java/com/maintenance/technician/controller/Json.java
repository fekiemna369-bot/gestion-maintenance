package com.maintenance.technician.controller;

import com.maintenance.technician.model.Skill;
import com.maintenance.technician.model.Technician;
import com.maintenance.technician.model.Unavailability;
import com.maintenance.technician.service.TechnicianService.DailyLoad;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Petit convertisseur JSON écrit à la main, pour ne pas ajouter de bibliothèque (Gson, Jackson).
 * Si l'équipe utilise déjà Gson, on peut le remplacer par gson.toJson(...).
 */
final class Json {

    private Json() {
    }

    static String str(String s) {
        if (s == null) return "null";
        StringBuilder b = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"':  b.append("\\\""); break;
                case '\\': b.append("\\\\"); break;
                case '\n': b.append("\\n");  break;
                case '\r': b.append("\\r");  break;
                case '\t': b.append("\\t");  break;
                default:
                    if (c < 0x20) b.append(String.format("\\u%04x", (int) c));
                    else b.append(c);
            }
        }
        return b.append('"').toString();
    }

    static String num(BigDecimal n) {
        return n == null ? "null" : n.stripTrailingZeros().toPlainString();
    }

    static String date(LocalDate d) {
        return d == null ? "null" : str(d.toString());
    }

    static String skill(Skill s) {
        return "{\"id\":" + s.getId() + ",\"nom\":" + str(s.getName()) + "}";
    }

    static String skills(List<Skill> list) {
        return list.stream().map(Json::skill).collect(Collectors.joining(",", "[", "]"));
    }

    static String technician(Technician t) {
        return "{\"id\":" + t.getId()
             + ",\"utilisateurId\":" + t.getUserId()
             + ",\"prenom\":" + str(t.getFirstName())
             + ",\"nom\":" + str(t.getLastName())
             + ",\"email\":" + str(t.getEmail())
             + ",\"capacite\":" + num(t.getDailyCapacity())
             + ",\"competences\":" + skills(t.getSkills()) + "}";
    }

    static String technicians(List<Technician> list) {
        return list.stream().map(Json::technician).collect(Collectors.joining(",", "[", "]"));
    }

    static String candidates(List<Technician> list) {
        return list.stream().map(t -> "{\"utilisateurId\":" + t.getUserId()
                + ",\"prenom\":" + str(t.getFirstName())
                + ",\"nom\":" + str(t.getLastName())
                + ",\"email\":" + str(t.getEmail()) + "}")
            .collect(Collectors.joining(",", "[", "]"));
    }

    static String unavailability(Unavailability u) {
        return "{\"id\":" + u.getId()
             + ",\"technicienId\":" + u.getTechnicianId()
             + ",\"date\":" + date(u.getDate())
             + ",\"motif\":" + str(u.getReason()) + "}";
    }

    static String unavailabilities(List<Unavailability> list) {
        return list.stream().map(Json::unavailability).collect(Collectors.joining(",", "[", "]"));
    }

    static String dailyLoad(DailyLoad l) {
        return "{\"technicien\":" + technician(l.technician)
             + ",\"date\":" + date(l.date)
             + ",\"charge\":" + num(l.load)
             + ",\"capacite\":" + num(l.capacity)
             + ",\"restant\":" + num(l.getRemaining())
             + ",\"disponible\":" + l.available + "}";
    }

    static String dailyLoads(List<DailyLoad> list) {
        return list.stream().map(Json::dailyLoad).collect(Collectors.joining(",", "[", "]"));
    }

    static String dates(List<LocalDate> list) {
        return list.stream().map(Json::date).collect(Collectors.joining(",", "[", "]"));
    }

    static String message(String message) {
        return "{\"message\":" + str(message) + "}";
    }

    static String error(String rule, String message) {
        return "{\"erreur\":true,\"regle\":" + str(rule) + ",\"message\":" + str(message) + "}";
    }
}
