package coursework.courseworkprif.hibernate;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Generic CRUD for every entity; each call uses its own short-lived EntityManager and transaction.
 * Components: add a part with parent.addX(part) then update(parent) (cascade inserts it);
 * remove with parent.removeX(part) then update(parent) (orphanRemoval deletes it), or delete(Part.class, id).
 * Deleting a parent deletes its composition parts. Returned objects are detached: lazy collections
 * are only usable on objects built in memory or returned by create/update.
 */
public class GenericHibernate {

    public static final String NOT_CONNECTED = "Not connected to the database. Use Data > Connect.";

    private final Supplier<EntityManagerFactory> entityManagerFactory;

    public GenericHibernate(EntityManagerFactory entityManagerFactory) {
        this(() -> entityManagerFactory);
    }

    /** The supplier is asked on every call, so the factory can be closed and replaced (disconnect / connect). */
    public GenericHibernate(Supplier<EntityManagerFactory> entityManagerFactory) {
        this.entityManagerFactory = entityManagerFactory;
    }

    public <T> T create(T entity) {
        return inTransaction("create", entity.getClass(), em -> {
            em.persist(entity);
            return entity;
        });
    }

    public <T> T findById(Class<T> type, Object id) {
        return inTransaction("find", type, em -> em.find(type, id));
    }

    public <T> List<T> findAll(Class<T> type) {
        return findWhere(type, "1 = 1", Map.of());
    }

    public <T> List<T> findWhere(Class<T> type, String jpqlCondition, Map<String, Object> params) {
        return inTransaction("find", type, em -> {
            var query = em.createQuery("select e from " + type.getSimpleName() + " e where " + jpqlCondition, type);
            params.forEach(query::setParameter);
            return query.getResultList();
        });
    }

    /** All rows ordered by id, with the given to-one attributes loaded so detached rows can be displayed. */
    public <T> List<T> findAllFetching(Class<T> type, List<String> attributes) {
        return findWhereFetching(type, "1 = 1", Map.of(), attributes);
    }

    /**
     * Filtered read in the database. The condition may only contain attribute paths and named parameters;
     * every value goes through params (bound, never concatenated).
     */
    public <T> List<T> findWhereFetching(Class<T> type, String jpqlCondition, Map<String, Object> params,
                                         List<String> attributes) {
        String joins = attributes.stream().map(a -> " left join fetch e." + a).collect(Collectors.joining());
        return inTransaction("find", type, em -> {
            var query = em.createQuery("select distinct e from " + type.getSimpleName() + " e" + joins
                    + " where " + jpqlCondition + " order by e.id", type);
            params.forEach(query::setParameter);
            return query.getResultList();
        });
    }

    public <T> T update(T entity) {
        return inTransaction("update", entity.getClass(), em -> em.merge(entity));
    }

    public <T> void delete(Class<T> type, Object id) {
        inTransaction("delete", type, em -> {
            T found = em.find(type, id);
            if (found == null) {
                throw new DataAccessException("delete " + type.getSimpleName() + " failed: id " + id + " not found");
            }
            em.remove(found);
            return null;
        });
    }

    protected <R> R inTransaction(String operation, Class<?> type, Function<EntityManager, R> work) {
        EntityManagerFactory factory = entityManagerFactory.get();
        if (factory == null || !factory.isOpen()) {
            throw new IllegalStateException(NOT_CONNECTED);
        }
        EntityManager em = factory.createEntityManager();
        try {
            em.getTransaction().begin();
            R result = work.apply(em);
            em.getTransaction().commit();
            return result;
        } catch (DataAccessException | IllegalStateException e) {
            rollbackIfActive(em);
            throw e;
        } catch (RuntimeException e) {
            rollbackIfActive(em);
            throw new DataAccessException(operation, type, e);
        } finally {
            em.close();
        }
    }

    private void rollbackIfActive(EntityManager em) {
        if (em.getTransaction().isActive()) {
            em.getTransaction().rollback();
        }
    }
}
