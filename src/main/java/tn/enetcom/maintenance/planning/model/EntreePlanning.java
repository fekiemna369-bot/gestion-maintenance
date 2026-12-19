package tn.enetcom.maintenance.planning.model;

import java.time.LocalDate;

public record EntreePlanning(int technicienId, String technicien, LocalDate date,
        boolean indisponible, String motif, double chargeHeures,
        Integer demandeId, String equipement, String statut, Double dureeHeures) {}

