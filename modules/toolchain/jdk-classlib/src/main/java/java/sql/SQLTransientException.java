package java.sql;

public class SQLTransientException extends SQLException {

    public SQLTransientException() {
    }

    public SQLTransientException(String reason) {
        super(reason);
    }

    public SQLTransientException(String reason, Throwable cause) {
        super(reason, cause);
    }
}
