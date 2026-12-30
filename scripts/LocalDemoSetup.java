import maintenance.config.DBConnection;
import org.mindrot.jbcrypt.BCrypt;
import java.sql.*;
import java.util.*;

/** Adds repeatable local demo accounts, technician skills and equipment without deleting data. */
public class LocalDemoSetup {
    record Person(String first,String last,String email,String role,String[] skills) {}
    static final List<Person> PEOPLE=List.of(
        new Person("Mehdi","Manager","mehdi.local@example.test","maintenance_manager",new String[]{}),
        new Person("Rania","Demandeur","rania.local@example.test","requester",new String[]{}),
        new Person("Anis","Demandeur","anis.local@example.test","requester",new String[]{}),
        new Person("Sarra","Demandeur","sarra.local@example.test","requester",new String[]{}),
        new Person("Samir","Technicien","samir.local@example.test","technician",new String[]{"reseau","materiel"}),
        new Person("Hela","Technicien","hela.local@example.test","technician",new String[]{"materiel","logiciel"}),
        new Person("Walid","Technicien","walid.local@example.test","technician",new String[]{"logiciel"})
    );
    static final String[][] EQUIPMENT={
        {"serveur de fichiers","salle des serveurs"},{"imprimante","salle B"},
        {"projecteur","salle A"},{"point d'accès wifi","bloc C"},
        {"PC de la scolarité","administration"},{"poste de travail","salle C"}
    };
    public static void main(String[] args) throws Exception {
        String password=System.getenv("LOCAL_DEMO_PASSWORD");
        if(password==null || password.length()<10)
            throw new IllegalArgumentException("Le mot de passe temporaire doit contenir au moins 10 caractères.");
        String hash=BCrypt.hashpw(password,BCrypt.gensalt(12));
        try(Connection c=DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                Map<String,Integer> ids=new HashMap<>();
                for(Person p:PEOPLE) {
                    int id=user(c,p,hash);
                    ids.put(p.email(),id);
                    if(p.role().equals("technician")) {
                        int tech=technician(c,id);
                        for(String skill:p.skills()) addSkill(c,tech,skill);
                    }
                }
                for(String[] e:EQUIPMENT) addEquipment(c,e[0],e[1]);
                c.commit();
                System.out.println("Données locales prêtes. Comptes manager: mehdi.local@example.test, demandeurs: rania.local@example.test / anis.local@example.test / sarra.local@example.test, techniciens: samir.local@example.test / hela.local@example.test / walid.local@example.test.");
                System.out.println("Le mot de passe est celui saisi. Aucune donnée existante n’a été supprimée.");
            } catch(Exception e) { c.rollback(); throw e; }
        } catch(SQLException e) {
            System.err.printf("MySQL setup error (SQLState %s, code %d): %s%n",e.getSQLState(),e.getErrorCode(),e.getMessage());
            throw e;
        }
    }
    private static int user(Connection c,Person p,String hash) throws SQLException {
        try(PreparedStatement q=c.prepareStatement("SELECT utilisateur_id,role FROM UTILISATEURS WHERE email=?")) {
            q.setString(1,p.email());
            try(ResultSet r=q.executeQuery()) {
                if(r.next()) {
                    if(!r.getString("role").equals(p.role())) throw new SQLException("Rôle inattendu pour "+p.email());
                    int id=r.getInt("utilisateur_id");
                    try(PreparedStatement update=c.prepareStatement("UPDATE UTILISATEURS SET mot_de_passe_hash=?,actif=TRUE WHERE utilisateur_id=?")) {
                        update.setString(1,hash);update.setInt(2,id);update.executeUpdate();
                    }
                    return id;
                }
            }
        }
        try(PreparedStatement q=c.prepareStatement("INSERT INTO UTILISATEURS(nom,prenom,email,mot_de_passe_hash,role,actif) VALUES(?,?,?,?,?,TRUE)",Statement.RETURN_GENERATED_KEYS)) {
            q.setString(1,p.last());q.setString(2,p.first());q.setString(3,p.email());q.setString(4,hash);q.setString(5,p.role());q.executeUpdate();
            try(ResultSet r=q.getGeneratedKeys()){if(r.next())return r.getInt(1);}
        }
        throw new SQLException("Identifiant utilisateur manquant.");
    }
    private static int technician(Connection c,int user) throws SQLException {
        try(PreparedStatement q=c.prepareStatement("SELECT technicien_id FROM TECHNICIENS WHERE utilisateur_id=?")) {
            q.setInt(1,user);try(ResultSet r=q.executeQuery()){if(r.next())return r.getInt(1);}
        }
        try(PreparedStatement q=c.prepareStatement("INSERT INTO TECHNICIENS(utilisateur_id,capacite_journaliere_heures) VALUES(?,8)",Statement.RETURN_GENERATED_KEYS)) {
            q.setInt(1,user);q.executeUpdate();try(ResultSet r=q.getGeneratedKeys()){if(r.next())return r.getInt(1);}
        }
        throw new SQLException("Identifiant technicien manquant.");
    }
    private static void addSkill(Connection c,int tech,String name) throws SQLException {
        int competence;
        try(PreparedStatement q=c.prepareStatement("SELECT competence_id FROM COMPETENCES WHERE nom=?")) {
            q.setString(1,name);try(ResultSet r=q.executeQuery()){if(!r.next())throw new SQLException("Compétence absente: "+name);competence=r.getInt(1);}
        }
        try(PreparedStatement q=c.prepareStatement("INSERT IGNORE INTO TECHNICIEN_COMPETENCES(technicien_id,competence_id) VALUES(?,?)")) {
            q.setInt(1,tech);q.setInt(2,competence);q.executeUpdate();
        }
    }
    private static void addEquipment(Connection c,String name,String place) throws SQLException {
        try(PreparedStatement q=c.prepareStatement("INSERT INTO EQUIPEMENTS(designation,lieu) SELECT ?,? WHERE NOT EXISTS(SELECT 1 FROM EQUIPEMENTS WHERE designation=? AND lieu=?)")) {
            q.setString(1,name);q.setString(2,place);q.setString(3,name);q.setString(4,place);q.executeUpdate();
        }
    }
}
