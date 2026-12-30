package tn.enetcom.maintenance.notification.dao;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class NotificationDAO {
    public void creer(Connection c, int utilisateur, int demande, Integer affectation,
                      String type, String message) throws SQLException {
        String sql="INSERT INTO NOTIFICATIONS(utilisateur_id,demande_id,affectation_id,type,message) VALUES(?,?,?,?,?)";
        try (PreparedStatement p=c.prepareStatement(sql)) {
            p.setInt(1,utilisateur); p.setInt(2,demande);
            if (affectation==null) p.setNull(3,Types.INTEGER); else p.setInt(3,affectation);
            p.setString(4,type); p.setString(5,message); p.executeUpdate();
        }
    }
    public List<Integer> responsables(Connection c) throws SQLException {
        List<Integer> ids=new ArrayList<>();
        try (PreparedStatement p=c.prepareStatement("SELECT utilisateur_id FROM UTILISATEURS WHERE role='maintenance_manager' AND actif=TRUE");
             ResultSet r=p.executeQuery()) {
            while(r.next()) ids.add(r.getInt(1));
        }
        return ids;
    }
    public int demandeur(Connection c,int demande) throws SQLException {
        return id(c,"SELECT demandeur_id FROM DEMANDES WHERE demande_id=?",demande);
    }
    public int technicien(Connection c,int affectation) throws SQLException {
        return id(c,"SELECT t.utilisateur_id FROM AFFECTATIONS a JOIN TECHNICIENS t ON t.technicien_id=a.technicien_id WHERE a.affectation_id=?",affectation);
    }
    private int id(Connection c,String sql,int id) throws SQLException {
        try (PreparedStatement p=c.prepareStatement(sql)) {
            p.setInt(1,id);
            try (ResultSet r=p.executeQuery()) {
                if (!r.next()) throw new SQLException("Destinataire introuvable");
                return r.getInt(1);
            }
        }
    }
    public record Courriel(int id,String email,String message) {}
    public Courriel prochain(Connection c) throws SQLException {
        String sql="""
            SELECT n.notification_id,u.email,n.message FROM NOTIFICATIONS n
            JOIN UTILISATEURS u ON u.utilisateur_id=n.utilisateur_id
            WHERE n.statut_envoi='pending' ORDER BY n.notification_id
            LIMIT 1 FOR UPDATE SKIP LOCKED
            """;
        try (Statement s=c.createStatement(); ResultSet r=s.executeQuery(sql)) {
            return r.next() ? new Courriel(r.getInt(1),r.getString(2),r.getString(3)) : null;
        }
    }
    public void marquer(Connection c,int id,boolean succes) throws SQLException {
        try (PreparedStatement p=c.prepareStatement("UPDATE NOTIFICATIONS SET statut_envoi=?,date_envoi=CASE WHEN ? THEN CURRENT_TIMESTAMP ELSE NULL END WHERE notification_id=?")) {
            p.setString(1,succes ? "sent" : "failed"); p.setBoolean(2,succes); p.setInt(3,id); p.executeUpdate();
        }
    }
}

