package tn.enetcom.maintenance.planning.service;

import java.sql.*;
import java.util.*;

/** Enregistre les événements métier dans la transaction qui les réalise. */
public final class JournalService {
    public void enregistrer(Connection c,int utilisateur,String action,Integer demande,String details) throws SQLException {
        try (PreparedStatement p=c.prepareStatement(
                "INSERT INTO JOURNAL_ACTIONS(utilisateur_id,action,demande_id,details) VALUES(?,?,?,?)")) {
            p.setInt(1,utilisateur); p.setString(2,action);
            if (demande==null) p.setNull(3,Types.INTEGER); else p.setInt(3,demande);
            p.setString(4,details); p.executeUpdate();
        }
    }
    public List<Map<String,Object>> lister(Connection c,Integer utilisateur) throws SQLException {
        String sql="""
            SELECT j.journal_id,j.utilisateur_id,u.prenom,u.nom,j.action,j.demande_id,j.details,j.date_action
            FROM JOURNAL_ACTIONS j JOIN UTILISATEURS u ON u.utilisateur_id=j.utilisateur_id
            WHERE (? IS NULL OR j.utilisateur_id=?) ORDER BY j.date_action DESC,j.journal_id DESC LIMIT 500
            """;
        try (PreparedStatement p=c.prepareStatement(sql)) {
            if (utilisateur==null) { p.setNull(1,Types.INTEGER); p.setNull(2,Types.INTEGER); }
            else { p.setInt(1,utilisateur); p.setInt(2,utilisateur); }
            try (ResultSet r=p.executeQuery()) {
                List<Map<String,Object>> rows=new ArrayList<>();
                while (r.next()) {
                    Map<String,Object> row=new LinkedHashMap<>();
                    row.put("id",r.getInt("journal_id")); row.put("utilisateurId",r.getInt("utilisateur_id"));
                    row.put("utilisateur",r.getString("prenom")+" "+r.getString("nom"));
                    row.put("action",r.getString("action")); int demandeId=r.getInt("demande_id"); row.put("demandeId",r.wasNull() ? null : demandeId);
                    row.put("details",r.getString("details")); row.put("date",r.getTimestamp("date_action").toLocalDateTime().toString());
                    rows.add(row);
                }
                return rows;
            }
        }
    }
}
