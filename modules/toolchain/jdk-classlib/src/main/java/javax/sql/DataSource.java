package javax.sql;

import java.sql.Connection;
import java.sql.SQLException;

public interface DataSource {
    Connection getConnection() throws SQLException;

    Connection getConnection(String user, String password) throws SQLException;
}
