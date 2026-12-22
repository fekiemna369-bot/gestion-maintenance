package tn.enetcom.maintenance.planning;

import org.junit.jupiter.api.*;
import tn.enetcom.maintenance.demande.exception.CompteRenduManquantException;
import tn.enetcom.maintenance.planning.service.WorkflowService;
import java.sql.*;
import java.time.*;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class WorkflowServiceTest {
    private String url;
    private WorkflowService workflow;
    private final LocalDate day=LocalDate.of(2026,12,20);

    private Connection connection() throws SQLException { return DriverManager.getConnection(url); }
    private void execute(String sql) throws SQLException {
        try (Connection c=connection(); Statement s=c.createStatement()) { s.execute(sql); }
    }
    private String value(String sql) throws SQLException {
        try (Connection c=connection(); Statement s=c.createStatement(); ResultSet r=s.executeQuery(sql)) {
            assertTrue(r.next()); return r.getString(1);
        }
    }
    @BeforeEach void setup() throws SQLException {
        url="jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1";
        workflow=new WorkflowService(this::connection);
        execute("CREATE TABLE UTILISATEURS(utilisateur_id INT PRIMARY KEY,role VARCHAR(40),actif BOOLEAN)");
        execute("CREATE TABLE TECHNICIENS(technicien_id INT PRIMARY KEY,utilisateur_id INT,capacite_journaliere_heures DECIMAL(4,2))");
        execute("CREATE TABLE TECHNICIEN_COMPETENCES(technicien_id INT,competence_id INT)");
        execute("CREATE TABLE INDISPONIBILITES(technicien_id INT,date_indisponible DATE)");
        execute("CREATE TABLE DEMANDES(demande_id INT AUTO_INCREMENT PRIMARY KEY,demandeur_id INT,equipement_id INT,competence_id INT,description TEXT,priorite VARCHAR(20),duree_estimee_heures DECIMAL(4,2),statut VARCHAR(20),date_signalement TIMESTAMP)");
        execute("CREATE TABLE PLANIFICATIONS(planification_id INT AUTO_INCREMENT PRIMARY KEY,responsable_id INT,date_planifiee DATE,statut VARCHAR(20),score_total DECIMAL,date_validation TIMESTAMP)");
        execute("CREATE TABLE AFFECTATIONS(affectation_id INT AUTO_INCREMENT PRIMARY KEY,planification_id INT,demande_id INT,technicien_id INT,date_intervention_prevue DATE,duree_estimee_heures DECIMAL(4,2),score_demande DECIMAL,statut VARCHAR(20))");
        execute("CREATE TABLE INTERVENTIONS(intervention_id INT AUTO_INCREMENT PRIMARY KEY,affectation_id INT UNIQUE,date_debut_reelle TIMESTAMP,date_fin_reelle TIMESTAMP,duree_reelle_heures DECIMAL(5,2),cause_panne TEXT,action_realisee TEXT)");
        execute("CREATE TABLE NOTIFICATIONS(notification_id INT AUTO_INCREMENT PRIMARY KEY,utilisateur_id INT,demande_id INT,affectation_id INT,type VARCHAR(40),message TEXT)");
        execute("CREATE TABLE JOURNAL_ACTIONS(journal_id INT AUTO_INCREMENT PRIMARY KEY,utilisateur_id INT,action VARCHAR(50),demande_id INT,details VARCHAR(500),date_action TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
        execute("INSERT INTO UTILISATEURS VALUES(1,'requester',TRUE),(2,'maintenance_manager',TRUE),(3,'technician',TRUE)");
        execute("INSERT INTO TECHNICIENS VALUES(1,3,8)");
        execute("INSERT INTO TECHNICIEN_COMPETENCES VALUES(1,1)");
    }
    @AfterEach void cleanup() throws SQLException { execute("SHUTDOWN"); }
    private int request(double hours) throws SQLException {
        return workflow.creer(1,1,1,"Panne","high",hours,day.atStartOfDay());
    }
    @Test void completeWorkflowStoresReportAndNotifications() throws SQLException {
        int id=request(3);
        workflow.affecter(2,id,1,day);
        workflow.demarrer(3,id,day.atTime(9,0));
        assertThrows(CompteRenduManquantException.class,()->workflow.terminer(3,id,"","Réparation",3,day.atTime(12,0)));
        assertThrows(IllegalArgumentException.class,()->workflow.terminer(3,id,"Câble","Remplacé",3,day.atTime(8,0)));
        workflow.terminer(3,id,"Câble","Remplacé",3,day.atTime(12,0));
        assertEquals("completed",value("SELECT statut FROM DEMANDES"));
        assertEquals("Remplacé",value("SELECT action_realisee FROM INTERVENTIONS"));
        assertEquals("3",value("SELECT COUNT(*) FROM NOTIFICATIONS"));
        assertEquals("4",value("SELECT COUNT(*) FROM JOURNAL_ACTIONS"));
    }
    @Test void editsOnlyOpenRequests() throws SQLException {
        int id=request(2);
        workflow.modifierDemande(1,id,1,1,"Panne modifiée","critical",4);
        assertEquals("critical",value("SELECT priorite FROM DEMANDES"));
        workflow.affecter(2,id,1,day);
        assertThrows(IllegalStateException.class,()->workflow.modifierDemande(1,id,1,1,"Autre","low",2));
    }
    @Test void capacityAndAvailabilityFailuresLeaveRequestsOpen() throws SQLException {
        int first=request(6), second=request(3);
        workflow.affecter(2,first,1,day);
        assertThrows(IllegalStateException.class,()->workflow.affecter(2,second,1,day));
        assertEquals("open",value("SELECT statut FROM DEMANDES WHERE demande_id="+second));
        execute("INSERT INTO INDISPONIBILITES VALUES(1,DATE '2026-12-21')");
        assertThrows(IllegalStateException.class,()->workflow.affecter(2,second,1,day.plusDays(1)));
        assertEquals("1",value("SELECT COUNT(*) FROM AFFECTATIONS"));
    }
    @Test void validatesDraftAndRejectsRepeatedValidation() throws SQLException {
        int id=request(4);
        execute("INSERT INTO PLANIFICATIONS VALUES(1,2,DATE '2026-12-20','proposed',0,NULL)");
        execute("INSERT INTO AFFECTATIONS VALUES(1,1,"+id+",1,DATE '2026-12-20',4,0,'proposed')");
        workflow.valider(2,1);
        assertEquals("assigned",value("SELECT statut FROM DEMANDES"));
        assertEquals("validated",value("SELECT statut FROM PLANIFICATIONS"));
        assertThrows(IllegalStateException.class,()->workflow.valider(2,1));
    }
}
