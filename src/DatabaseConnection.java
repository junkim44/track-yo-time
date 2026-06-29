import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {
    private static final String URL = "jdbc:mariadb://localhost:3306/track_yo_time";
    private static final String USER = "track_app_user";
    private static final String PASSWORD = "password1234";
    private static Connection conn = null;

    // Static method to get connection
    public static Connection getConn() throws SQLException {
        // if connection doesn't exist, create new one
        if (conn == null || conn.isClosed()) {
            try {
                // force driver registration
                Class.forName("org.mariadb.jdbc.Driver");
                conn = DriverManager.getConnection(URL, USER, PASSWORD);
            } catch (ClassNotFoundException e) {
                throw new SQLException("MariaDB JDBC Driver not found!", e);
            }
        }
        return conn;
    }

    // helper method to close the connection
    public static void closeConn(){
        if (conn != null) {
            try {
                if (!conn.isClosed()) {
                    conn.close();
                    System.out.println("Database connection closed cleanly");
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }
}
