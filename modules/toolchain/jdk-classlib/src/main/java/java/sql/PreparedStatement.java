package java.sql;

import java.io.Reader;

public interface PreparedStatement extends Statement {
    int executeUpdate() throws SQLException;

    void addBatch() throws SQLException;

    int[] executeBatch() throws SQLException;

    void clearParameters() throws SQLException;

    ResultSetMetaData getMetaData() throws SQLException;

    void setNull(int index, int sqlType) throws SQLException;

    void setString(int index, String value) throws SQLException;

    void setNString(int index, String value) throws SQLException;

    void setObject(int index, Object value) throws SQLException;

    void setTimestamp(int index, Timestamp value) throws SQLException;

    void setClob(int index, Reader reader) throws SQLException;

    void setNClob(int index, Reader reader) throws SQLException;
}
