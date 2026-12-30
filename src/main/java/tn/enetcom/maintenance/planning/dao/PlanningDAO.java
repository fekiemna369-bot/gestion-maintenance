package tn.enetcom.maintenance.planning.dao;

import tn.enetcom.maintenance.planning.model.EntreePlanning;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

public class PlanningDAO {
    public List<EntreePlanning> pourJour(LocalDate date) throws SQLException {
        String sql = """
            SELECT t.technicien_id, u.prenom, u.nom, i.motif,
                   a.demande_id, e.designation, d.statut, a.duree_estimee_heures,
                   (SELECT COALESCE(SUM(x.duree_estimee_heures), 0)
                    FROM AFFECTATIONS x JOIN DEMANDES dx ON dx.demande_id=x.demande_id
                    WHERE x.technicien_id=t.technicien_id AND x.date_intervention_prevue=?
                      AND x.statut='validated' AND dx.statut <> 'cancelled') AS charge
            FROM TECHNICIENS t JOIN UTILISATEURS u ON u.utilisateur_id=t.utilisateur_id
            LEFT JOIN INDISPONIBILITES i ON i.technicien_id=t.technicien_id AND i.date_indisponible=?
            LEFT JOIN AFFECTATIONS a ON a.technicien_id=t.technicien_id
              AND a.date_intervention_prevue=? AND a.statut='validated'
              AND EXISTS (SELECT 1 FROM DEMANDES da WHERE da.demande_id=a.demande_id AND da.statut <> 'cancelled')
            LEFT JOIN DEMANDES d ON d.demande_id=a.demande_id
            LEFT JOIN EQUIPEMENTS e ON e.equipement_id=d.equipement_id
            ORDER BY u.prenom, u.nom, a.demande_id
            """;
        List<EntreePlanning> resultat = new ArrayList<>();
        try (Connection c=ConnexionPlanning.ouvrir(); PreparedStatement p=c.prepareStatement(sql)) {
            for (int i=1;i<=3;i++) p.setDate(i, java.sql.Date.valueOf(date));
            try (ResultSet r=p.executeQuery()) {
                while (r.next()) {
                    int valeur=r.getInt("demande_id");
                    Integer demande=r.wasNull() ? null : valeur;
                    resultat.add(new EntreePlanning(r.getInt("technicien_id"),
                        r.getString("prenom")+" "+r.getString("nom"), date,
                        r.getString("motif")!=null, r.getString("motif"), r.getDouble("charge"),
                        demande, r.getString("designation"), r.getString("statut"),
                        demande==null ? null : r.getDouble("duree_estimee_heures")));
                }
            }
        }
        return resultat;
    }
}

