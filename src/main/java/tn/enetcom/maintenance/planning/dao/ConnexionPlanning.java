package tn.enetcom.maintenance.planning.dao;

import java.sql.Connection;
import java.sql.SQLException;
import tn.enetcom.maintenance.common.Database;

public final class ConnexionPlanning {
    private ConnexionPlanning() {}
    public static Connection ouvrir() throws SQLException { return Database.getConnection(); }
}

