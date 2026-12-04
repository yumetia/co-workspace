package com.coworkspace.reservation;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    /** Identifiant qui ne correspond à aucune réservation : « n'exclure personne ». */
    long NO_EXCLUSION = 0L;

    /**
     * Une réservation confirmée du même espace chevauche-t-elle [start, end) ?
     * Deux créneaux bout à bout (11h-12h puis 12h-13h) ne se chevauchent pas.
     */
    @Query("""
            SELECT count(r) > 0 FROM Reservation r
            WHERE r.space.id = :spaceId
              AND r.status = com.coworkspace.reservation.ReservationStatus.CONFIRMED
              AND r.startAt < :end AND r.endAt > :start
              AND r.id <> :excludedId
            """)
    boolean existsOverlap(@Param("spaceId") Long spaceId, @Param("start") Instant start,
                          @Param("end") Instant end, @Param("excludedId") Long excludedId);

    /** Réservations confirmées d'un espace qui chevauchent [from, to) : sert à repérer les dates prises d'une série. */
    @Query("""
            SELECT r FROM Reservation r
            WHERE r.space.id = :spaceId
              AND r.status = com.coworkspace.reservation.ReservationStatus.CONFIRMED
              AND r.startAt < :to AND r.endAt > :from
            """)
    List<Reservation> findConfirmedOverlapping(@Param("spaceId") Long spaceId, @Param("from") Instant from,
                                               @Param("to") Instant to);

    @EntityGraph(attributePaths = {"space", "user"})
    Optional<Reservation> findDetailedById(Long id);

    /** Calendrier : réservations confirmées de tous les espaces sur [from, to). */
    @EntityGraph(attributePaths = {"space", "user"})
    @Query("""
            SELECT r FROM Reservation r
            WHERE r.status = com.coworkspace.reservation.ReservationStatus.CONFIRMED
              AND r.startAt < :to AND r.endAt > :from
            ORDER BY r.startAt
            """)
    List<Reservation> findCalendar(@Param("from") Instant from, @Param("to") Instant to);

    /** Calendrier d'un seul espace sur [from, to). */
    @EntityGraph(attributePaths = {"space", "user"})
    @Query("""
            SELECT r FROM Reservation r
            WHERE r.status = com.coworkspace.reservation.ReservationStatus.CONFIRMED
              AND r.space.id = :spaceId
              AND r.startAt < :to AND r.endAt > :from
            ORDER BY r.startAt
            """)
    List<Reservation> findCalendarOfSpace(@Param("spaceId") Long spaceId, @Param("from") Instant from,
                                          @Param("to") Instant to);

    /** À venir : confirmées et pas encore terminées, de la plus proche à la plus lointaine. */
    @EntityGraph(attributePaths = {"space", "user"})
    @Query("""
            SELECT r FROM Reservation r
            WHERE r.user.id = :userId
              AND r.status = com.coworkspace.reservation.ReservationStatus.CONFIRMED
              AND r.endAt > :now
            ORDER BY r.startAt ASC
            """)
    List<Reservation> findUpcoming(@Param("userId") Long userId, @Param("now") Instant now);

    /** Historique : terminées ou annulées, de la plus récente à la plus ancienne. */
    @EntityGraph(attributePaths = {"space", "user"})
    @Query("""
            SELECT r FROM Reservation r
            WHERE r.user.id = :userId
              AND (r.status = com.coworkspace.reservation.ReservationStatus.CANCELLED OR r.endAt <= :now)
            ORDER BY r.startAt DESC
            """)
    List<Reservation> findPast(@Param("userId") Long userId, @Param("now") Instant now);

    /** Occurrences d'une série encore annulables : confirmées et pas encore commencées. */
    @EntityGraph(attributePaths = {"space", "user"})
    @Query("""
            SELECT r FROM Reservation r
            WHERE r.series.id = :seriesId
              AND r.status = com.coworkspace.reservation.ReservationStatus.CONFIRMED
              AND r.startAt > :now
            ORDER BY r.startAt
            """)
    List<Reservation> findCancellableInSeries(@Param("seriesId") Long seriesId, @Param("now") Instant now);
}
