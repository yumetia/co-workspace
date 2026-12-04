package com.coworkspace.reservation;

import com.coworkspace.common.exception.BusinessException;
import com.coworkspace.common.exception.ConflictException;
import com.coworkspace.common.exception.ForbiddenException;
import com.coworkspace.common.exception.NotFoundException;
import com.coworkspace.reservation.ReservationRules.Period;
import com.coworkspace.reservation.dto.ReservationRequest;
import com.coworkspace.reservation.dto.ReservationResponse;
import com.coworkspace.reservation.event.ReservationCancelledEvent;
import com.coworkspace.reservation.event.ReservationCreatedEvent;
import com.coworkspace.reservation.event.ReservationUpdatedEvent;
import com.coworkspace.space.Space;
import com.coworkspace.space.SpaceRepository;
import com.coworkspace.user.Role;
import com.coworkspace.user.User;
import com.coworkspace.user.UserRepository;
import java.time.Clock;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Création, modification et annulation des réservations.
 * Deux protections contre les doubles réservations : la vérification ci-dessous (message clair),
 * puis la contrainte d'exclusion PostgreSQL si deux demandes arrivent exactement en même temps.
 */
@Service
public class ReservationService {

    static final String SPACE_UNAVAILABLE = "Cet espace n'est pas disponible à la réservation.";
    static final String NOT_YOURS = "Vous ne pouvez gérer que vos propres réservations.";
    static final String NOT_FOUND = "Réservation introuvable.";

    private final ReservationRepository reservationRepository;
    private final SpaceRepository spaceRepository;
    private final UserRepository userRepository;
    private final ReservationRules rules;
    private final Clock clock;
    private final ApplicationEventPublisher events;

    public ReservationService(ReservationRepository reservationRepository, SpaceRepository spaceRepository,
                              UserRepository userRepository, ReservationRules rules, Clock clock,
                              ApplicationEventPublisher events) {
        this.reservationRepository = reservationRepository;
        this.spaceRepository = spaceRepository;
        this.userRepository = userRepository;
        this.rules = rules;
        this.clock = clock;
        this.events = events;
    }

    @Transactional
    public List<ReservationResponse> create(Long userId, ReservationRequest request) {
        User user = findUser(userId);
        Period period = rules.validate(request.date(), request.startTime(), request.endTime());
        Space space = findBookableSpace(request.spaceId());
        requireFree(space, period, ReservationRepository.NO_EXCLUSION);

        Reservation reservation = Reservation.create(user, space, request.title(), request.visibilityOrDefault(),
                period.start(), period.end());
        saveOrConflict(space, () -> reservationRepository.saveAndFlush(reservation));

        events.publishEvent(new ReservationCreatedEvent(user.getEmail(), user.getFirstName(), space.getName(),
                reservation.getTitle(), reservation.getStartAt(), reservation.getEndAt()));
        return List.of(ReservationResponse.from(reservation));
    }

    @Transactional(readOnly = true)
    public ReservationResponse get(Long userId, Long reservationId) {
        Reservation reservation = findReservation(reservationId);
        requireCanManage(findUser(userId), reservation);
        return ReservationResponse.from(reservation);
    }

    @Transactional
    public ReservationResponse update(Long userId, Long reservationId, ReservationRequest request) {
        Reservation reservation = findReservation(reservationId);
        requireCanManage(findUser(userId), reservation);
        Period period = rules.validate(request.date(), request.startTime(), request.endTime());
        Space space = findBookableSpace(request.spaceId());
        requireFree(space, period, reservation.getId());

        reservation.reschedule(space, request.title(), request.visibilityOrDefault(), period.start(), period.end(),
                clock.instant());
        saveOrConflict(space, reservationRepository::flush);

        User owner = reservation.getUser();
        events.publishEvent(new ReservationUpdatedEvent(owner.getEmail(), owner.getFirstName(), space.getName(),
                reservation.getTitle(), reservation.getStartAt(), reservation.getEndAt()));
        return ReservationResponse.from(reservation);
    }

    @Transactional
    public void cancel(Long userId, Long reservationId) {
        Reservation reservation = findReservation(reservationId);
        requireCanManage(findUser(userId), reservation);
        reservation.cancel(clock.instant());

        User owner = reservation.getUser();
        events.publishEvent(new ReservationCancelledEvent(owner.getEmail(), owner.getFirstName(),
                reservation.getSpace().getName(), reservation.getTitle(), reservation.getStartAt(),
                reservation.getEndAt()));
    }

    private void requireFree(Space space, Period period, Long excludedId) {
        if (reservationRepository.existsOverlap(space.getId(), period.start(), period.end(), excludedId)) {
            throw slotTaken(space);
        }
    }

    /** Si une autre demande a pris le créneau entre la vérification et l'écriture, la base refuse. */
    private static void saveOrConflict(Space space, Runnable write) {
        try {
            write.run();
        } catch (DataIntegrityViolationException e) {
            throw slotTaken(space);
        }
    }

    private static ConflictException slotTaken(Space space) {
        return new ConflictException("Ce créneau est déjà réservé pour " + space.getName() + ".");
    }

    private static void requireCanManage(User actor, Reservation reservation) {
        if (actor.getRole() != Role.ADMIN && !reservation.isOwnedBy(actor.getId())) {
            throw new ForbiddenException(NOT_YOURS);
        }
    }

    private Space findBookableSpace(Long spaceId) {
        Space space = spaceRepository.findById(spaceId)
                .orElseThrow(() -> new NotFoundException("Espace introuvable."));
        if (!space.isActive()) {
            throw new BusinessException(SPACE_UNAVAILABLE);
        }
        return space;
    }

    private Reservation findReservation(Long reservationId) {
        return reservationRepository.findDetailedById(reservationId)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId).orElseThrow(() -> new NotFoundException("Utilisateur introuvable."));
    }
}
