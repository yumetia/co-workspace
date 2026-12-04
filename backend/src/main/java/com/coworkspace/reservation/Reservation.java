package com.coworkspace.reservation;

import com.coworkspace.common.exception.BusinessException;
import com.coworkspace.common.exception.ConflictException;
import com.coworkspace.space.Space;
import com.coworkspace.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * Réservation d'un espace par un membre, sur un créneau [startAt, endAt) d'une seule journée.
 * Une réservation annulée est conservée pour l'historique (statut CANCELLED).
 */
@Entity
@Table(name = "reservations")
public class Reservation {

    static final String ALREADY_CANCELLED = "Cette réservation est déjà annulée.";
    static final String ALREADY_STARTED_CANCEL = "Une réservation passée ou en cours ne peut plus être annulée.";
    static final String ALREADY_STARTED_UPDATE = "Une réservation passée ou en cours ne peut plus être modifiée.";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "space_id", nullable = false)
    private Space space;

    /** Série récurrente dont fait partie cette réservation (null pour une réservation simple). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "series_id")
    private ReservationSeries series;

    @Column(nullable = false)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Visibility visibility;

    @Column(name = "start_at", nullable = false)
    private Instant startAt;

    @Column(name = "end_at", nullable = false)
    private Instant endAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReservationStatus status;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "reminder_sent_at")
    private Instant reminderSentAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /** Réservé à JPA. */
    protected Reservation() {
    }

    /** Les règles du créneau (horaires, conflits) sont vérifiées par le service avant l'appel. */
    public static Reservation create(User user, Space space, ReservationSeries series, String title,
                                     Visibility visibility, Instant startAt, Instant endAt) {
        Reservation reservation = new Reservation();
        reservation.series = series;
        reservation.user = user;
        reservation.space = space;
        reservation.title = title.trim();
        reservation.visibility = visibility;
        reservation.startAt = startAt;
        reservation.endAt = endAt;
        reservation.status = ReservationStatus.CONFIRMED;
        return reservation;
    }

    public void reschedule(Space space, String title, Visibility visibility, Instant startAt, Instant endAt,
                           Instant now) {
        requireNotStarted(now, ALREADY_STARTED_UPDATE);
        this.space = space;
        this.title = title.trim();
        this.visibility = visibility;
        this.startAt = startAt;
        this.endAt = endAt;
    }

    public void cancel(Instant now) {
        requireNotStarted(now, ALREADY_STARTED_CANCEL);
        status = ReservationStatus.CANCELLED;
        cancelledAt = now;
    }

    private void requireNotStarted(Instant now, String startedMessage) {
        if (status == ReservationStatus.CANCELLED) {
            throw new ConflictException(ALREADY_CANCELLED);
        }
        if (!startAt.isAfter(now)) {
            throw new BusinessException(startedMessage);
        }
    }

    public boolean isOwnedBy(Long userId) {
        return user.getId().equals(userId);
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public Space getSpace() {
        return space;
    }

    public ReservationSeries getSeries() {
        return series;
    }

    public String getTitle() {
        return title;
    }

    public Visibility getVisibility() {
        return visibility;
    }

    public Instant getStartAt() {
        return startAt;
    }

    public Instant getEndAt() {
        return endAt;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public Instant getCancelledAt() {
        return cancelledAt;
    }
}
