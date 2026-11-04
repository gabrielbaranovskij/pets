package coursework.courseworkprif.hibernate;

import coursework.courseworkprif.model.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

public class CustomHibernate extends GenericHibernate {

    public enum ServiceRemoval { DELETED, DEACTIVATED }

    public CustomHibernate(EntityManagerFactory entityManagerFactory) {
        super(entityManagerFactory);
    }

    public CustomHibernate(java.util.function.Supplier<EntityManagerFactory> entityManagerFactory) {
        super(entityManagerFactory);
    }

    public Optional<User> findUserByUsername(String username) {
        return findWhere(User.class, "e.username = :u", Map.of("u", username)).stream().findFirst();
    }

    public ServiceRemoval deleteOrDeactivateService(int serviceId) {
        return inTransaction("delete", PetService.class, em -> {
            PetService service = em.find(PetService.class, serviceId);
            if (service == null) {
                throw new DataAccessException("delete PetService failed: id " + serviceId + " not found");
            }
            if (countReservations(em, serviceId) > 0) {
                service.setActive(false);
                return ServiceRemoval.DEACTIVATED;
            }
            em.remove(service);
            return ServiceRemoval.DELETED;
        });
    }

    public Reservation createReservation(Reservation reservation) {
        return inTransaction("create", Reservation.class, em -> {
            PetOwner owner = em.find(PetOwner.class, reservation.getPetOwner().getId());
            PetService service = em.find(PetService.class, reservation.getService().getId());
            if (owner.isBlocked()) {
                throw new IllegalStateException("Blocked owner cannot make reservations");
            }
            if (!service.isActive() || service.isTemporarilyUnavailable()) {
                throw new IllegalStateException("Service is not available for reservation");
            }
            em.persist(reservation);
            return reservation;
        });
    }

    /** Saves an edited (detached) reservation and records a StatusChange when the status differs from the stored one. */
    public Reservation updateReservation(Reservation edited) {
        return inTransaction("update", Reservation.class, em -> {
            Reservation stored = em.find(Reservation.class, edited.getId());
            if (stored == null) {
                throw new DataAccessException("update Reservation failed: id " + edited.getId() + " not found");
            }
            ReservationStatus oldStatus = stored.getStatus();
            Reservation merged = em.merge(edited);
            if (oldStatus != merged.getStatus()) {
                StatusChange change = new StatusChange();
                change.setOldStatus(oldStatus);
                change.setNewStatus(merged.getStatus());
                change.setChangedAt(LocalDateTime.now());
                change.setReservation(merged);
                em.persist(change);
            }
            return merged;
        });
    }

    public Review createReview(Review review) {
        return inTransaction("create", Review.class, em -> {
            Reservation reservation = em.find(Reservation.class, review.getReservation().getId());
            int authorId = review.getAuthor().getId();
            if (reservation.getStatus() != ReservationStatus.COMPLETED) {
                throw new IllegalStateException("Reservation must be COMPLETED before it can be reviewed");
            }
            if (!takesPart(reservation, authorId)) {
                throw new IllegalStateException("Only the reservation's owner or caretaker can review it");
            }
            if (alreadyReviewed(em, reservation.getId(), authorId)) {
                throw new IllegalStateException("This author already reviewed this reservation");
            }
            em.persist(review);
            return review;
        });
    }

    private boolean takesPart(Reservation reservation, int userId) {
        return reservation.getPetOwner().getId() == userId
                || (reservation.getCaretaker() != null && reservation.getCaretaker().getId() == userId);
    }

    private long countReservations(EntityManager em, int serviceId) {
        return em.createQuery("select count(r) from Reservation r where r.service.id = :id", Long.class)
                .setParameter("id", serviceId).getSingleResult();
    }

    private boolean alreadyReviewed(EntityManager em, int reservationId, int authorId) {
        return em.createQuery("select count(r) from Review r where r.reservation.id = :id and r.author.id = :a", Long.class)
                .setParameter("id", reservationId).setParameter("a", authorId).getSingleResult() > 0;
    }
}
