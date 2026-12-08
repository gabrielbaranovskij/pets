package com.petcare.desktop.hibernate;

import jakarta.persistence.EntityManager;

import java.util.List;

/**
 * Create, read, update and delete for any entity class.
 */
public class GenericHibernate {

    protected final DatabaseConnection connection;

    public GenericHibernate(DatabaseConnection connection) {
        this.connection = connection;
    }

    public <T> T create(T entity) {
        EntityManager em = connection.createEntityManager();
        try {
            em.getTransaction().begin();
            em.persist(entity);
            em.getTransaction().commit();
            return entity;
        } catch (RuntimeException e) {
            rollback(em);
            throw new DataAccessException("create", entity.getClass(), e);
        } finally {
            em.close();
        }
    }

    public <T> T update(T entity) {
        EntityManager em = connection.createEntityManager();
        try {
            em.getTransaction().begin();
            T saved = em.merge(entity);
            em.getTransaction().commit();
            return saved;
        } catch (RuntimeException e) {
            rollback(em);
            throw new DataAccessException("update", entity.getClass(), e);
        } finally {
            em.close();
        }
    }

    public <T> void delete(Class<T> type, int id) {
        EntityManager em = connection.createEntityManager();
        try {
            em.getTransaction().begin();
            T found = em.find(type, id);
            if (found == null) {
                throw new DataAccessException(type.getSimpleName() + " with id " + id + " not found");
            }
            em.remove(found);
            em.getTransaction().commit();
        } catch (DataAccessException e) {
            rollback(em);
            throw e;
        } catch (RuntimeException e) {
            rollback(em);
            throw new DataAccessException("delete", type, e);
        } finally {
            em.close();
        }
    }

    public <T> T findById(Class<T> type, int id) {
        EntityManager em = connection.createEntityManager();
        try {
            return em.find(type, id);
        } catch (RuntimeException e) {
            throw new DataAccessException("find", type, e);
        } finally {
            em.close();
        }
    }

    public <T> List<T> findAll(Class<T> type) {
        EntityManager em = connection.createEntityManager();
        try {
            String jpql = "select e from " + type.getSimpleName() + " e order by e.id";
            return em.createQuery(jpql, type).getResultList();
        } catch (RuntimeException e) {
            throw new DataAccessException("find", type, e);
        } finally {
            em.close();
        }
    }

    protected void rollback(EntityManager em) {
        if (em.getTransaction().isActive()) {
            em.getTransaction().rollback();
        }
    }
}
