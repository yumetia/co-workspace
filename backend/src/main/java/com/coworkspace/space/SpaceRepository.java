package com.coworkspace.space;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpaceRepository extends JpaRepository<Space, Long> {

    @EntityGraph(attributePaths = "equipments")
    List<Space> findAllByOrderByNameAsc();

    @EntityGraph(attributePaths = "equipments")
    Optional<Space> findWithEquipmentsById(Long id);

    /** Créneau réservé d'un espace, lu directement dans la table des réservations. */
    interface ReservedSlot {
        Long getSpaceId();

        Instant getStartAt();

        Instant getEndAt();
    }

    /** Réservations confirmées pas encore terminées et qui commencent avant {@code until}. */
    @Query(value = """
            SELECT space_id AS spaceId, start_at AS startAt, end_at AS endAt
            FROM reservations
            WHERE status = 'CONFIRMED' AND end_at > :now AND start_at < :until
            """, nativeQuery = true)
    List<ReservedSlot> findReservedSlots(@Param("now") Instant now, @Param("until") Instant until);
}
