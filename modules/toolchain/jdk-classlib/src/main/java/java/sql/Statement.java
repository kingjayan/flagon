package java.sql;

public interface Statement extends AutoCloseable {
    boolean execute(String sql) throws SQLException;

    int executeUpdate(String sql) throws SQLException;

    @Override
    void close() throws SQLException;

    boolean isClosed() throws SQLException;
}
