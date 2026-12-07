package java.sql;

public interface Clob {
    long length() throws SQLException;

    String getSubString(long position, int length) throws SQLException;
}
