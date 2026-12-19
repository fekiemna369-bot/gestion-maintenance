package tn.enetcom.maintenance.statistique.service;

import tn.enetcom.maintenance.planning.dao.ConnexionPlanning;
import tn.enetcom.maintenance.planning.service.Indicateurs;
import tn.enetcom.maintenance.statistique.dao.StatistiqueDAO;
import tn.enetcom.maintenance.statistique.model.TableauBord;
import java.sql.*;
import java.util.*;

public class StatistiqueService {
    private final StatistiqueDAO dao;
    public StatistiqueService(StatistiqueDAO dao) { this.dao=dao; }
    public TableauBord calculer() throws SQLException {
        try (Connection c=ConnexionPlanning.ouvrir()) {
            var statuts=dao.repartition(c,"statut");
            var categories=dao.repartition(c,"competence_id");
            var priorites=dao.repartition(c,"priorite");
            return assembler(statuts,categories,priorites,dao.terminees(c),dao.frequences(c));
        }
    }
    public static TableauBord assembler(Map<String,Long> statuts, Map<String,Long> categories,
            Map<String,Long> priorites, List<StatistiqueDAO.Termine> terminees,
            List<TableauBord.EquipementFrequence> equipements) {
        long jours=0, respect=0;
        for (var t:terminees) {
            jours+=Indicateurs.jours(t.signalement(),t.fin());
            if (Indicateurs.dansDelai(t.priorite(),t.signalement(),t.fin())) respect++;
        }
        int n=terminees.size();
        return new TableauBord(statuts.values().stream().mapToLong(Long::longValue).sum(),
            statuts.getOrDefault("open",0L),statuts,categories,priorites,
            n==0 ? null : (double)jours/n, n==0 ? null : 100.0*respect/n,equipements);
    }
}
