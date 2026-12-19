package tn.enetcom.maintenance.planning.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class ConnexionPlanning {
    private ConnexionPlanning() {}
    public static Connection ouvrir() throws SQLException {
        return DriverManager.getConnection(
            System.getenv().getOrDefault("MAINTENANCE_DB_URL", "jdbc:mysql://localhost:3306/gestion_maintenance"),
            System.getenv().getOrDefault("MAINTENANCE_DB_USER", "root"),
            System.getenv().getOrDefault("MAINTENANCE_DB_PASSWORD", ""));
    }
}

