package coursework.courseworkprif.hibernate;

public class DataAccessException extends RuntimeException {

    public DataAccessException(String operation, Class<?> type, Throwable cause) {
        super(operation + " " + type.getSimpleName() + " failed: " + rootMessage(cause), cause);
    }

    public DataAccessException(String message) {
        super(message);
    }

    private static String rootMessage(Throwable t) {
        while (t.getCause() != null && t.getCause() != t) {
            t = t.getCause();
        }
        return t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
    }
}
