package com.coworkspace.reservation;

import java.time.Instant;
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

    @EntityGraph(attributePaths = {"space", "user"})
    Optional<Reservation> findDetailedById(Long id);
}
