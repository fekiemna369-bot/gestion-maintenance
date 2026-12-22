package tn.enetcom.maintenance.optimisation.dao;

import tn.enetcom.maintenance.optimisation.model.PropositionAffectation;
import tn.enetcom.maintenance.optimisation.model.ResultatOptimisation;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** Enregistre un résultat d'optimisation comme brouillon à examiner par le responsable. */
public final class PlanificationDAO {
    private final SqlConnectionProvider connections;

    public PlanificationDAO(SqlConnectionProvider connections) {
        if (connections == null) throw new IllegalArgumentException("Le fournisseur de connexion est obligatoire.");
        this.connections = connections;
    }

    /**
     * Enregistre les lignes affectées avec le statut 'proposed'. Les demandes restent
     * inchangées ; une action distincte doit valider le planning et mettre à jour
     * leurs statuts dans une même transaction.
     *
     * @return le nouvel identifiant de planification
     */
    public int enregistrerProposition(int responsableId, ResultatOptimisation resultat) throws SQLException {
        if (responsableId <= 0) throw new IllegalArgumentException("L'identifiant du responsable doit être positif.");
        if (resultat == null) throw new IllegalArgumentException("Le résultat d'optimisation est obligatoire.");

        try (Connection connection = connections.getConnection()) {
            boolean autoCommitInitial = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                int planificationId = insererPlanification(connection, responsableId, resultat);
                insererAffectations(connection, planificationId, resultat);
                connection.commit();
                return planificationId;
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(autoCommitInitial);
            }
        }
    }

    private int insererPlanification(Connection connection, int responsableId,
                                     ResultatOptimisation resultat) throws SQLException {
        String sql = "INSERT INTO PLANIFICATIONS "
                + "(responsable_id, date_planifiee, statut, score_total) "
                + "VALUES (?, ?, 'proposed', ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, responsableId);
            statement.setDate(2, java.sql.Date.valueOf(resultat.getDatePlanifiee()));
            statement.setBigDecimal(3, resultat.getScoreTotal());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        }
        throw new SQLException("La base n'a pas retourné l'identifiant de la planification.");
    }

    private void insererAffectations(Connection connection, int planificationId,
                                     ResultatOptimisation resultat) throws SQLException {
        String sql = "INSERT INTO AFFECTATIONS "
                + "(planification_id, demande_id, technicien_id, date_intervention_prevue, "
                + "duree_estimee_heures, score_demande, statut) "
                + "VALUES (?, ?, ?, ?, ?, ?, 'proposed')";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (PropositionAffectation affectation : resultat.getAffectations()) {
                statement.setInt(1, planificationId);
                statement.setInt(2, affectation.getDemandeId());
                statement.setInt(3, affectation.getTechnicienId());
                statement.setDate(4, java.sql.Date.valueOf(resultat.getDatePlanifiee()));
                statement.setBigDecimal(5, affectation.getDureeHeures());
                statement.setBigDecimal(6, affectation.getScoreDemande());
                statement.addBatch();
            }
            if (!resultat.getAffectations().isEmpty()) statement.executeBatch();
        }
    }
}
