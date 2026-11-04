package coursework.courseworkprif.hibernate;

import jakarta.persistence.EntityManagerFactory;

import java.util.function.Supplier;

/**
 * The application's database connection. The CustomHibernate it hands out stays valid across
 * disconnect / connect, and fails with a clear message while disconnected.
 */
public final class DatabaseConnection {

    private final Supplier<EntityManagerFactory> factory;
    private final CustomHibernate db = new CustomHibernate(this::emf);
    private volatile EntityManagerFactory current;
    private volatile String url = "";

    public DatabaseConnection(Supplier<EntityManagerFactory> factory) {
        this.factory = factory;
    }

    /** Opens a new connection (closing an open one first). The exception message is the root cause. */
    public synchronized void connect() {
        disconnect();
        try {
            EntityManagerFactory created = factory.get();
            current = created;
            Object configured = created.getProperties().get("jakarta.persistence.jdbc.url");
            url = configured == null ? "unknown url" : configured.toString();
        } catch (RuntimeException e) {
            throw new IllegalStateException(rootMessage(e), e);
        }
    }

    public synchronized void disconnect() {
        EntityManagerFactory old = current;
        current = null;
        url = "";
        if (old != null && old.isOpen()) {
            old.close();
        }
    }

    public boolean isConnected() {
        EntityManagerFactory open = current;
        return open != null && open.isOpen();
    }

    public String url() {
        return url;
    }

    public CustomHibernate db() {
        return db;
    }

    public EntityManagerFactory emf() {
        return current;
    }

    private static String rootMessage(Throwable t) {
        while (t.getCause() != null && t.getCause() != t) {
            t = t.getCause();
        }
        return t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
    }
}
