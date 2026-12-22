package tn.enetcom.maintenance.planning.service;

import tn.enetcom.maintenance.common.Database;
import tn.enetcom.maintenance.optimisation.dao.SqlConnectionProvider;
import tn.enetcom.maintenance.demande.model.Demande;
import tn.enetcom.maintenance.demande.exception.*;
import tn.enetcom.maintenance.notification.dao.NotificationDAO;
import tn.enetcom.maintenance.notification.service.NotificationService;
import java.sql.*;
import java.time.*;
import java.util.*;

public class WorkflowService {
    private final SqlConnectionProvider connections;
    public WorkflowService() { this(Database::getConnection); }
    public WorkflowService(SqlConnectionProvider connections) { this.connections=Objects.requireNonNull(connections); }
    private final NotificationService notifications=new NotificationService(new NotificationDAO());
    private final JournalService journal=new JournalService();
    @FunctionalInterface private interface Operation<T> { T executer(Connection c) throws SQLException; }
    private <T> T transaction(Operation<T> op) throws SQLException {
        try (Connection c=connections.getConnection()) {
            c.setAutoCommit(false);
            try { T value=op.executer(c); c.commit(); return value; }
            catch (SQLException | RuntimeException e) { c.rollback(); throw e; }
        }
    }
    private static void parametres(PreparedStatement p,Object... values) throws SQLException {
        for (int i=0;i<values.length;i++) p.setObject(i+1,values[i]);
    }
    private static int modifier(Connection c,String sql,Object... values) throws SQLException {
        try (PreparedStatement p=c.prepareStatement(sql)) { parametres(p,values); return p.executeUpdate(); }
    }
    private static int inserer(Connection c,String sql,Object... values) throws SQLException {
        try (PreparedStatement p=c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)) {
            parametres(p,values); p.executeUpdate();
            try (ResultSet r=p.getGeneratedKeys()) {
                if (r.next()) return r.getInt(1);
                throw new SQLException("Identifiant non retourné");
            }
        }
    }
    public int creer(int utilisateur,int equipement,int competence,String description,
                     String priorite,double duree,LocalDateTime date) throws SQLException {
        if (utilisateur<=0 || equipement<=0 || competence<=0 || description==null || description.isBlank()
            || date==null || !Double.isFinite(duree) || duree<1 || duree>8)
            throw new ValidationException("Demande incomplète ou durée hors de 1 à 8 h.");
        String niveau=Demande.Priorite.valueOf(priorite.toUpperCase(Locale.ROOT)).name().toLowerCase(Locale.ROOT);
        return transaction(c -> {
            int id=inserer(c,"INSERT INTO DEMANDES(demandeur_id,equipement_id,competence_id,description,priorite,duree_estimee_heures,statut,date_signalement) VALUES(?,?,?,?,?,?,'open',?)",
                utilisateur,equipement,competence,description,niveau,duree,Timestamp.valueOf(date));
            notifications.demandeRecue(c,id);
            journal.enregistrer(c,utilisateur,"DEMANDE_CREEE",id,"Demande créée.");
            return id;
        });
    }
    private record DemandeLue(int competence,double duree,String priorite,LocalDate date,String statut) {}
    public void modifierDemande(int utilisateur,int id,int equipement,int competence,String description,String priorite,double duree) throws SQLException {
        if (equipement<=0 || competence<=0 || description==null || description.isBlank()
                || !Double.isFinite(duree) || duree<1 || duree>8 || priorite==null)
            throw new ValidationException("Demande incomplète ou durée hors de 1 à 8 h.");
        String niveau=Demande.Priorite.valueOf(priorite.toUpperCase(Locale.ROOT)).name().toLowerCase(Locale.ROOT);
        transaction(c -> {
            if (!demande(c,id).statut().equals("open"))
                throw new IllegalStateException("Seule une demande ouverte peut être modifiée.");
            modifier(c,"UPDATE DEMANDES SET equipement_id=?,competence_id=?,description=?,priorite=?,duree_estimee_heures=? WHERE demande_id=?",
                equipement,competence,description,niveau,duree,id);
            journal.enregistrer(c,utilisateur,"DEMANDE_MODIFIEE",id,"Demande ouverte modifiée.");
            return null;
        });
    }
    private DemandeLue demande(Connection c,int id) throws SQLException {
        try (PreparedStatement p=c.prepareStatement("SELECT competence_id,duree_estimee_heures,priorite,DATE(date_signalement) AS date_jour,statut FROM DEMANDES WHERE demande_id=? FOR UPDATE")) {
            p.setInt(1,id);
            try (ResultSet r=p.executeQuery()) {
                if (!r.next()) throw new DemandeNotFoundException(id);
                return new DemandeLue(r.getInt(1),r.getDouble(2),r.getString(3),r.getDate(4).toLocalDate(),r.getString(5));
            }
        }
    }
    private void verifierAffectation(Connection c,int tech,LocalDate date,DemandeLue d) throws SQLException {
        try (PreparedStatement p=c.prepareStatement("SELECT capacite_journaliere_heures FROM TECHNICIENS WHERE technicien_id=? FOR UPDATE")) {
            p.setInt(1,tech);
            try (ResultSet r=p.executeQuery()) {
                if (!r.next()) throw new IllegalArgumentException("Technicien introuvable.");
                double capacite=r.getDouble(1);
                try (PreparedStatement q=c.prepareStatement("SELECT 1 FROM TECHNICIEN_COMPETENCES WHERE technicien_id=? AND competence_id=?")) {
                    parametres(q,tech,d.competence());
                    try (ResultSet a=q.executeQuery()) { if (!a.next()) throw new IllegalStateException("Compétence manquante."); }
                }
                try (PreparedStatement q=c.prepareStatement("SELECT 1 FROM INDISPONIBILITES WHERE technicien_id=? AND date_indisponible=?")) {
                    parametres(q,tech,java.sql.Date.valueOf(date));
                    try (ResultSet a=q.executeQuery()) { if (a.next()) throw new IllegalStateException("Technicien indisponible."); }
                }
                try (PreparedStatement q=c.prepareStatement("SELECT COALESCE(SUM(a.duree_estimee_heures),0) FROM AFFECTATIONS a JOIN DEMANDES d ON d.demande_id=a.demande_id WHERE a.technicien_id=? AND a.date_intervention_prevue=? AND a.statut='validated' AND d.statut<>'cancelled'")) {
                    parametres(q,tech,java.sql.Date.valueOf(date));
                    try (ResultSet a=q.executeQuery()) {
                        a.next(); if (a.getDouble(1)+d.duree()>Math.min(8,capacite))
                            throw new IllegalStateException("Capacité journalière dépassée.");
                    }
                }
            }
        }
    }
    private int score(DemandeLue d,LocalDate date) {
        long jours=java.time.temporal.ChronoUnit.DAYS.between(d.date(),date);
        if (jours<0) throw new IllegalStateException("Demande signalée après la date prévue.");
        return Math.toIntExact((long)Indicateurs.poids(d.priorite())*(1+jours));
    }
    private void activer(Connection c,int affectation,int demande) throws SQLException {
        modifier(c,"UPDATE AFFECTATIONS SET statut='validated' WHERE affectation_id=?",affectation);
        modifier(c,"UPDATE DEMANDES SET statut='assigned' WHERE demande_id=?",demande);
        inserer(c,"INSERT INTO INTERVENTIONS(affectation_id) VALUES(?)",affectation);
        notifications.interventionAffectee(c,demande,affectation);
    }
    public int affecter(int responsable,int demande,int tech,LocalDate date) throws SQLException {
        Objects.requireNonNull(date);
        return transaction(c -> {
            DemandeLue d=demande(c,demande);
            if (!d.statut().equals("open")) throw new IllegalStateException("La demande doit être ouverte.");
            int score=score(d,date); verifierAffectation(c,tech,date,d);
            int plan=inserer(c,"INSERT INTO PLANIFICATIONS(responsable_id,date_planifiee,statut,score_total,date_validation) VALUES(?,?,'validated',?,CURRENT_TIMESTAMP)",responsable,java.sql.Date.valueOf(date),score);
            int a=inserer(c,"INSERT INTO AFFECTATIONS(planification_id,demande_id,technicien_id,date_intervention_prevue,duree_estimee_heures,score_demande,statut) VALUES(?,?,?,?,?,?,'proposed')",
                plan,demande,tech,java.sql.Date.valueOf(date),d.duree(),score);
            activer(c,a,demande);
            journal.enregistrer(c,responsable,"DEMANDE_AFFECTEE",demande,"Affectation manuelle au technicien #"+tech+".");
            return a;
        });
    }
    public void valider(int responsable,int plan) throws SQLException {
        transaction(c -> {
            LocalDate date;
            try (PreparedStatement p=c.prepareStatement("SELECT date_planifiee,statut FROM PLANIFICATIONS WHERE planification_id=? FOR UPDATE")) {
                p.setInt(1,plan);
                try (ResultSet r=p.executeQuery()) {
                    if (!r.next() || !r.getString(2).equals("proposed")) throw new IllegalStateException("Proposition introuvable ou déjà validée.");
                    date=r.getDate(1).toLocalDate();
                }
            }
            record Ligne(int id,int demande,int tech) {}
            List<Ligne> lignes=new ArrayList<>();
            try (PreparedStatement p=c.prepareStatement("SELECT affectation_id,demande_id,technicien_id FROM AFFECTATIONS WHERE planification_id=? AND statut='proposed' ORDER BY technicien_id,demande_id FOR UPDATE")) {
                p.setInt(1,plan);
                try (ResultSet r=p.executeQuery()) { while(r.next()) lignes.add(new Ligne(r.getInt(1),r.getInt(2),r.getInt(3))); }
            }
            if (lignes.isEmpty()) throw new IllegalStateException("Proposition vide.");
            int total=0;
            for (Ligne l:lignes) {
                DemandeLue d=demande(c,l.demande());
                if (!d.statut().equals("open")) throw new IllegalStateException("Une demande a changé de statut. Relancez le calcul.");
                verifierAffectation(c,l.tech(),date,d);
                int score=score(d,date); total+=score;
                modifier(c,"UPDATE AFFECTATIONS SET duree_estimee_heures=?,score_demande=?,date_intervention_prevue=? WHERE affectation_id=?",
                    d.duree(),score,java.sql.Date.valueOf(date),l.id());
                activer(c,l.id(),l.demande());
                journal.enregistrer(c,responsable,"DEMANDE_AFFECTEE",l.demande(),"Affectation validée au technicien #"+l.tech()+".");
            }
            modifier(c,"UPDATE PLANIFICATIONS SET statut='validated',score_total=?,date_validation=CURRENT_TIMESTAMP WHERE planification_id=?",total,plan);
            journal.enregistrer(c,responsable,"PLANNING_VALIDE",null,"Planification #"+plan+" validée.");
            return null;
        });
    }
    public void modifierProposition(int responsable,int plan,int demande,int tech) throws SQLException {
        transaction(c -> {
            try (PreparedStatement p=c.prepareStatement("SELECT date_planifiee FROM PLANIFICATIONS WHERE planification_id=? AND statut='proposed' FOR UPDATE")) {
                p.setInt(1,plan);
                try (ResultSet r=p.executeQuery()) {
                    if (!r.next()) throw new IllegalStateException("Proposition indisponible.");
                    LocalDate date=r.getDate(1).toLocalDate();
                    DemandeLue d=demande(c,demande);
                    if (!d.statut().equals("open")) throw new IllegalStateException("Demande fermée.");
                    if (modifier(c,"UPDATE AFFECTATIONS SET technicien_id=? WHERE planification_id=? AND demande_id=? AND statut='proposed'",tech,plan,demande)!=1)
                        throw new IllegalStateException("Ligne introuvable.");
                    // La validation finale vérifie la charge cumulée de toutes les lignes.
                    verifierAffectation(c,tech,date,d);
                    journal.enregistrer(c,responsable,"PROPOSITION_MODIFIEE",demande,"Technicien proposé #"+tech+" pour le planning #"+plan+".");
                }
            }
            return null;
        });
    }
    private int affectation(Connection c,int demande) throws SQLException {
        try (PreparedStatement p=c.prepareStatement("SELECT affectation_id FROM AFFECTATIONS WHERE demande_id=? AND statut='validated' ORDER BY affectation_id DESC LIMIT 1 FOR UPDATE")) {
            p.setInt(1,demande);
            try (ResultSet r=p.executeQuery()) {
                if (!r.next()) throw new IllegalStateException("Affectation introuvable.");
                return r.getInt(1);
            }
        }
    }
    public void demarrer(int utilisateur,int id,LocalDateTime debut) throws SQLException {
        Objects.requireNonNull(debut);
        transaction(c -> {
            if (!demande(c,id).statut().equals("assigned")) throw new IllegalStateException("Demande non assignée.");
            int a=affectation(c,id);
            modifier(c,"UPDATE INTERVENTIONS SET date_debut_reelle=? WHERE affectation_id=?",Timestamp.valueOf(debut),a);
            modifier(c,"UPDATE DEMANDES SET statut='in_progress' WHERE demande_id=?",id);
            journal.enregistrer(c,utilisateur,"INTERVENTION_DEMARREE",id,"Intervention démarrée.");
            return null;
        });
    }
    public void terminer(int utilisateur,int id,String cause,String action,double duree,LocalDateTime fin) throws SQLException {
        if (cause==null || cause.isBlank() || action==null || action.isBlank() || !Double.isFinite(duree) || duree<=0 || fin==null)
            throw new CompteRenduManquantException();
        transaction(c -> {
            if (!demande(c,id).statut().equals("in_progress")) throw new IllegalStateException("Demande hors intervention.");
            int a=affectation(c,id);
            try (PreparedStatement p=c.prepareStatement("SELECT date_debut_reelle FROM INTERVENTIONS WHERE affectation_id=? FOR UPDATE")) {
                p.setInt(1,a);
                try (ResultSet r=p.executeQuery()) {
                    if (!r.next() || r.getTimestamp(1)==null) throw new IllegalStateException("Début d’intervention introuvable.");
                    if (fin.isBefore(r.getTimestamp(1).toLocalDateTime()))
                        throw new IllegalArgumentException("La fin doit suivre le début de l’intervention.");
                }
            }
            int n=modifier(c,"UPDATE INTERVENTIONS SET date_fin_reelle=?,duree_reelle_heures=?,cause_panne=?,action_realisee=? WHERE affectation_id=?",
                Timestamp.valueOf(fin),duree,cause,action,a);
            if (n!=1) throw new IllegalStateException("Intervention introuvable.");
            modifier(c,"UPDATE DEMANDES SET statut='completed' WHERE demande_id=?",id);
            notifications.interventionTerminee(c,id,a);
            journal.enregistrer(c,utilisateur,"INTERVENTION_TERMINEE",id,"Compte rendu enregistré.");
            return null;
        });
    }
    public void annuler(int utilisateur,int id) throws SQLException {
        transaction(c -> {
            var d=demande(c,id);
            if (d.statut().equals("completed") || d.statut().equals("cancelled")) throw new IllegalStateException("Demande déjà clôturée.");
            modifier(c,"UPDATE DEMANDES SET statut='cancelled' WHERE demande_id=?",id);
            modifier(c,"UPDATE AFFECTATIONS SET statut='superseded' WHERE demande_id=? AND statut IN ('validated','proposed')",id);
            journal.enregistrer(c,utilisateur,"DEMANDE_ANNULEE",id,"Demande annulée.");
            return null;
        });
    }
}

