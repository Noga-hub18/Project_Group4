package server.dao;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnector {
    // The URL of the database, including the port and database name. :jdbc:mysql://<host>:<port>/<schema_name>
    private static final String URL      = "jdbc:mysql://localhost:3306/crisissync_proto";


    //TODO make sure this is not hardcoded in production, but read from a config file or environment variable.
    private static final String USER     = "root";
    // Set once when the server starts, then used by every connection.

    //TODO make sure this is not hardcoded in production, but read from a config file or environment variable.
    private static String PASSWORD       = null ;

    // Saves the DB password. Called once at server startup.
    public static void setPassword(String password) {
        PASSWORD = password;
    }

    // Returns a new connection to the database. The caller must close it.
    public Connection getConnection() throws SQLException {
        if (PASSWORD == null) {
            throw new IllegalStateException("DB password was not set");
        }
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
