package tn.enetcom.maintenance.optimisation.dao;

import java.sql.Connection;
import java.sql.SQLException;

/** Fournit une connexion JDBC à partir de la configuration commune de la base de données. */
@FunctionalInterface
public interface SqlConnectionProvider {
    Connection getConnection() throws SQLException;
}
