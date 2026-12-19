package tn.enetcom.maintenance.notification.model;

public record Notification(int id, int utilisateurId, Integer demandeId, Integer affectationId,
        String type, String message, String statutEnvoi) {}

