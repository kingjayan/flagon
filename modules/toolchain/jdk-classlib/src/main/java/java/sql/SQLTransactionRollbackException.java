package java.sql;

public class SQLTransactionRollbackException extends SQLTransientException {

    public SQLTransactionRollbackException() {
    }

    public SQLTransactionRollbackException(String reason) {
        super(reason);
    }

    public SQLTransactionRollbackException(String reason, Throwable cause) {
        super(reason, cause);
    }
}
