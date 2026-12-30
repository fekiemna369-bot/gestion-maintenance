package tn.enetcom.maintenance.statistique.model;

import java.util.Map;
import java.util.List;

public record TableauBord(long total, long enAttente, Map<String, Long> parStatut,
        Map<String, Long> parCategorie, Map<String, Long> parPriorite,
        Double delaiMoyenJours, Double respectDelaisPourcent,
        List<EquipementFrequence> equipements) {
    public record EquipementFrequence(int id, String designation, long nombre) {}
}

