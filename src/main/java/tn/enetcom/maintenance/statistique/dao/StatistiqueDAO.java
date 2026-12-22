package tn.enetcom.maintenance.statistique.dao;

import tn.enetcom.maintenance.statistique.model.TableauBord;
import java.sql.*;
import java.util.*;

public class StatistiqueDAO {
    public record Termine(String priorite, java.time.LocalDate signalement, java.time.LocalDate fin) {}
    public Map<String,Long> repartition(Connection c, String colonne) throws SQLException {
        if (!Set.of("statut","priorite","competence_id").contains(colonne))
            throw new IllegalArgumentException("Colonne inconnue");
        String sql=colonne.equals("competence_id")
            ? "SELECT c.nom AS cle, COUNT(*) AS n FROM DEMANDES d JOIN COMPETENCES c ON c.competence_id=d.competence_id GROUP BY c.nom"
            : "SELECT "+colonne+" AS cle, COUNT(*) AS n FROM DEMANDES GROUP BY "+colonne;
        Map<String,Long> map=new LinkedHashMap<>();
        try (Statement s=c.createStatement(); ResultSet r=s.executeQuery(sql)) {
            while(r.next()) map.put(r.getString("cle"),r.getLong("n"));
        }
        return map;
    }
    public List<Termine> terminees(Connection c) throws SQLException {
        String sql="""
            SELECT d.priorite, DATE(d.date_signalement) AS signalement, DATE(i.date_fin_reelle) AS fin
            FROM DEMANDES d JOIN AFFECTATIONS a ON a.demande_id=d.demande_id
            JOIN INTERVENTIONS i ON i.affectation_id=a.affectation_id
            WHERE d.statut='completed' AND i.date_fin_reelle IS NOT NULL
              AND a.statut='validated'
            """;
        List<Termine> liste=new ArrayList<>();
        try (Statement s=c.createStatement(); ResultSet r=s.executeQuery(sql)) {
            while(r.next()) liste.add(new Termine(r.getString("priorite"),
                r.getDate("signalement").toLocalDate(),r.getDate("fin").toLocalDate()));
        }
        return liste;
    }
    public List<TableauBord.EquipementFrequence> frequences(Connection c) throws SQLException {
        String sql="""
            SELECT e.equipement_id,e.designation,COUNT(*) AS n FROM DEMANDES d
            JOIN EQUIPEMENTS e ON e.equipement_id=d.equipement_id
            GROUP BY e.equipement_id,e.designation ORDER BY n DESC,e.designation
            """;
        List<TableauBord.EquipementFrequence> liste=new ArrayList<>();
        try (Statement s=c.createStatement(); ResultSet r=s.executeQuery(sql)) {
            while(r.next()) liste.add(new TableauBord.EquipementFrequence(
                r.getInt(1),r.getString(2),r.getLong(3)));
        }
        return liste;
    }
}

