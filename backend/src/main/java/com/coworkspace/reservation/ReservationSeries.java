package com.coworkspace.reservation;

import com.coworkspace.space.Space;
import com.coworkspace.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import org.hibernate.annotations.CreationTimestamp;

/** Série hebdomadaire (ex. tous les mardis de 9h à 12h) : chaque occurrence est une {@link Reservation}. */
@Entity
@Table(name = "reservation_series")
public class ReservationSeries {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "space_id", nullable = false)
    private Space space;

    /** 1 = lundi … 7 = dimanche (norme ISO, colonne SMALLINT). */
    @Column(name = "day_of_week", nullable = false)
    private short dayOfWeek;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** Réservé à JPA. */
    protected ReservationSeries() {
    }

    public static ReservationSeries create(User user, Space space, LocalDate firstDate, LocalDate lastDate,
                                          LocalTime startTime, LocalTime endTime) {
        ReservationSeries series = new ReservationSeries();
        series.user = user;
        series.space = space;
        series.dayOfWeek = (short) firstDate.getDayOfWeek().getValue();
        series.startDate = firstDate;
        series.endDate = lastDate;
        series.startTime = startTime;
        series.endTime = endTime;
        return series;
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
}
