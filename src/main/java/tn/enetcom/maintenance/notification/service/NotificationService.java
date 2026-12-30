package tn.enetcom.maintenance.notification.service;

import tn.enetcom.maintenance.notification.dao.NotificationDAO;
import tn.enetcom.maintenance.planning.dao.ConnexionPlanning;
import java.sql.*;

public class NotificationService {
    private final NotificationDAO dao;
    public NotificationService(NotificationDAO dao) { this.dao=dao; }

    // Call these methods with the transaction used for the corresponding business change.
    public void demandeRecue(Connection c,int demande) throws SQLException {
        for (int id:dao.responsables(c))
            dao.creer(c,id,demande,null,"DEMANDE_RECUE","Nouvelle demande #"+demande+" reçue.");
    }
    public void interventionAffectee(Connection c,int demande,int affectation) throws SQLException {
        dao.creer(c,dao.technicien(c,affectation),demande,affectation,
            "AFFECTATION","Une intervention vous a été affectée pour la demande #"+demande+".");
    }
    public void interventionTerminee(Connection c,int demande,int affectation) throws SQLException {
        dao.creer(c,dao.demandeur(c,demande),demande,affectation,
            "INTERVENTION_TERMINEE","L’intervention de la demande #"+demande+" est terminée.");
    }
    public boolean envoyerSuivante() throws SQLException {
        try (Connection c=ConnexionPlanning.ouvrir()) {
            c.setAutoCommit(false);
            try {
                var mail=dao.prochain(c);
                if (mail==null) { c.commit(); return false; }
                boolean succes;
                try { CourrielSender.envoyer(mail.email(),mail.message()); succes=true; }
                catch (Exception ex) { succes=false; }
                dao.marquer(c,mail.id(),succes);
                c.commit();
                return true;
            } catch (SQLException ex) { c.rollback(); throw ex; }
        }
    }
}

