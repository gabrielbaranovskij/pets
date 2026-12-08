package com.petcare.desktop.hibernate;

import com.petcare.desktop.model.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Queries and operations that only make sense for specific entities.
 * A "company" parameter of null means "all companies" (administrator).
 */
public class CustomHibernate extends GenericHibernate {

    public CustomHibernate(DatabaseConnection connection) {
        super(connection);
    }

    public User findUserByUsername(String username) {
        List<User> found = query(User.class, "select u from User u where u.username = :username",
                Map.of("username", username));
        return found.isEmpty() ? null : found.get(0);
    }

    public List<PetService> getServices(Company company) {
        if (company == null) {
            return findAll(PetService.class);
        }
        return query(PetService.class, "select s from PetService s where s.company.id = :companyId order by s.id",
                Map.of("companyId", company.getId()));
    }

    public List<Caretaker> getCaretakers(Company company) {
        if (company == null) {
            return findAll(Caretaker.class);
        }
        return query(Caretaker.class, "select c from Caretaker c where c.company.id = :companyId order by c.id",
                Map.of("companyId", company.getId()));
    }

    /** Filtered read: every argument may be null, then that filter is not used. */
    public List<Reservation> getReservations(Company company, ReservationStatus status, PetService service) {
        String jpql = "select r from Reservation r where 1 = 1";
        Map<String, Object> params = new HashMap<>();
        if (company != null) {
            jpql += " and r.service.company.id = :companyId";
            params.put("companyId", company.getId());
        }
        if (status != null) {
            jpql += " and r.status = :status";
            params.put("status", status);
        }
        if (service != null) {
            jpql += " and r.service.id = :serviceId";
            params.put("serviceId", service.getId());
        }
        jpql += " order by r.startTime desc";
        return query(Reservation.class, jpql, params);
    }

    /** Reservations that overlap the given day (all statuses). */
    public List<Reservation> getReservationsOnDate(LocalDate date) {
        return query(Reservation.class,
                "select r from Reservation r where r.startTime < :dayEnd and r.endTime > :dayStart",
                Map.of("dayStart", date.atStartOfDay(), "dayEnd", date.plusDays(1).atStartOfDay()));
    }

    public List<Message> getMessages(Reservation reservation) {
        return query(Message.class, "select m from Message m where m.reservation.id = :id order by m.sentAt",
                Map.of("id", reservation.getId()));
    }

    public List<Review> getReviews(Company company) {
        if (company == null) {
            return findAll(Review.class);
        }
        return query(Review.class,
                "select r from Review r where r.reservation.service.company.id = :companyId order by r.id",
                Map.of("companyId", company.getId()));
    }

    /** Comments without a parent; their replies are read through comment.getReplies(). */
    public List<Comment> getTopLevelComments(Company company) {
        if (company == null) {
            return query(Comment.class, "select c from Comment c where c.parent is null order by c.id", Map.of());
        }
        return query(Comment.class,
                "select c from Comment c left join c.caretaker ct where c.parent is null"
                        + " and (c.company.id = :companyId or ct.company.id = :companyId) order by c.id",
                Map.of("companyId", company.getId()));
    }

    /**
     * Requirement 7: a service with reservations is never deleted, only marked inactive.
     * Returns true if the service was deleted, false if it was marked inactive.
     */
    public boolean deleteServiceOrMarkInactive(int serviceId) {
        EntityManager em = connection.createEntityManager();
        try {
            em.getTransaction().begin();
            PetService service = em.find(PetService.class, serviceId);
            if (service == null) {
                throw new DataAccessException("Service with id " + serviceId + " not found");
            }
            long reservationCount = em.createQuery(
                            "select count(r) from Reservation r where r.service.id = :id", Long.class)
                    .setParameter("id", serviceId)
                    .getSingleResult();
            boolean deleted = reservationCount == 0;
            if (deleted) {
                em.remove(service);
            } else {
                service.setActive(false);
            }
            em.getTransaction().commit();
            return deleted;
        } catch (DataAccessException e) {
            rollback(em);
            throw e;
        } catch (RuntimeException e) {
            rollback(em);
            throw new DataAccessException("delete", PetService.class, e);
        } finally {
            em.close();
        }
    }

    /** Saves the new status together with a StatusChange history row. */
    public void changeReservationStatus(int reservationId, ReservationStatus newStatus) {
        EntityManager em = connection.createEntityManager();
        try {
            em.getTransaction().begin();
            Reservation reservation = em.find(Reservation.class, reservationId);
            reservation.changeStatus(newStatus);
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            rollback(em);
            throw new DataAccessException("change status of", Reservation.class, e);
        } finally {
            em.close();
        }
    }

    /** Marks as read every message of the reservation that was sent by someone else. */
    public void markMessagesRead(Reservation reservation, User reader) {
        EntityManager em = connection.createEntityManager();
        try {
            em.getTransaction().begin();
            em.createQuery("update Message m set m.readAt = :now where m.reservation.id = :reservationId"
                            + " and m.sender.id <> :readerId and m.readAt is null")
                    .setParameter("now", LocalDateTime.now())
                    .setParameter("reservationId", reservation.getId())
                    .setParameter("readerId", reader.getId())
                    .executeUpdate();
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            rollback(em);
            throw new DataAccessException("mark read", Message.class, e);
        } finally {
            em.close();
        }
    }

    private <T> List<T> query(Class<T> type, String jpql, Map<String, Object> params) {
        EntityManager em = connection.createEntityManager();
        try {
            TypedQuery<T> query = em.createQuery(jpql, type);
            for (String name : params.keySet()) {
                query.setParameter(name, params.get(name));
            }
            return query.getResultList();
        } catch (RuntimeException e) {
            throw new DataAccessException("find", type, e);
        } finally {
            em.close();
        }
    }
}
