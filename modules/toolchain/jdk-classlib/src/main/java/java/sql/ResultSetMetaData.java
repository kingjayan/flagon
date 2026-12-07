package java.sql;

public interface ResultSetMetaData {
    int getColumnCount() throws SQLException;

    String getCatalogName(int column) throws SQLException;

    String getSchemaName(int column) throws SQLException;

    String getTableName(int column) throws SQLException;

    String getColumnName(int column) throws SQLException;

    String getColumnLabel(int column) throws SQLException;

    int getColumnType(int column) throws SQLException;

    String getColumnTypeName(int column) throws SQLException;

    String getColumnClassName(int column) throws SQLException;

    int getColumnDisplaySize(int column) throws SQLException;

    int getPrecision(int column) throws SQLException;

    int getScale(int column) throws SQLException;
}
