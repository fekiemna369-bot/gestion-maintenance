package tn.enetcom.maintenance.common;

import java.sql.Connection;
import java.sql.SQLException;

public final class Database {
    private Database() {}
    public static Connection getConnection() throws SQLException {
        return maintenance.config.DBConnection.getConnection();
    }
}
