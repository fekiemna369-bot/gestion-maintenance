package tn.enetcom.maintenance.planning.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public final class Indicateurs {
    private Indicateurs() {}
    public static int poids(String priorite) {
        return switch (priorite) {
            case "critical" -> 8;
            case "high" -> 4;
            case "normal" -> 2;
            case "low" -> 1;
            default -> throw new IllegalArgumentException("Priorité inconnue");
        };
    }
    public static int delaiMax(String priorite) {
        return switch (priorite) {
            case "critical" -> 1;
            case "high" -> 3;
            case "normal" -> 7;
            case "low" -> 14;
            default -> throw new IllegalArgumentException("Priorité inconnue");
        };
    }
    public static long jours(LocalDate signalement, LocalDate fin) {
        return ChronoUnit.DAYS.between(signalement, fin);
    }
    public static boolean dansDelai(String priorite, LocalDate signalement, LocalDate fin) {
        long jours = jours(signalement, fin);
        return jours >= 0 && jours <= delaiMax(priorite);
    }
}

