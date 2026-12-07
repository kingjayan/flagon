package java.sql;

public class SQLException extends Exception {
    private final String sqlState;
    private final int vendorCode;
    private SQLException next;

    public SQLException(String reason, String sqlState, int vendorCode) {
        super(reason);
        this.sqlState = sqlState;
        this.vendorCode = vendorCode;
    }

    public SQLException(String reason, String sqlState) {
        this(reason, sqlState, 0);
    }

    public SQLException(String reason) {
        this(reason, null, 0);
    }

    public SQLException() {
        this(null, null, 0);
    }

    public SQLException(Throwable cause) {
        this(cause == null ? null : cause.toString(), null, 0);
        initCause(cause);
    }

    public SQLException(String reason, Throwable cause) {
        this(reason, null, 0);
        initCause(cause);
    }

    public String getSQLState() {
        return sqlState;
    }

    public int getErrorCode() {
        return vendorCode;
    }

    public SQLException getNextException() {
        return next;
    }

    public void setNextException(SQLException exception) {
        SQLException last = this;
        while (last.next != null) {
            last = last.next;
        }
        last.next = exception;
    }
}
