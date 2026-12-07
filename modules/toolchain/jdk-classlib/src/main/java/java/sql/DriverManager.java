package java.sql;

import java.util.Properties;

// a page loads no jdbc drivers
public final class DriverManager {
    private DriverManager() {
    }

    public static Connection getConnection(String url, Properties info) throws SQLException {
        throw new SQLException("No suitable driver found for " + url, "08001");
    }

    public static Connection getConnection(String url, String user, String password)
            throws SQLException {
        return getConnection(url, new Properties());
    }

    public static Connection getConnection(String url) throws SQLException {
        return getConnection(url, new Properties());
    }

    public static void setLoginTimeout(int seconds) {
    }

    public static int getLoginTimeout() {
        return 0;
    }
}
