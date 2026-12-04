package com.coworkspace.reservation;

import com.coworkspace.common.config.AppProperties;
import com.coworkspace.common.exception.BusinessException;
import com.coworkspace.common.exception.ConflictException;
import com.coworkspace.common.exception.ForbiddenException;
import com.coworkspace.common.exception.NotFoundException;
import com.coworkspace.common.exception.SeriesConflictException;
import com.coworkspace.reservation.ReservationRules.Period;
import com.coworkspace.reservation.dto.CalendarEntryResponse;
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
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Création (simple ou récurrente), modification, annulation et consultation des réservations.
 * Deux protections contre les doubles réservations : la vérification ci-dessous (message clair),
 * puis la contrainte d'exclusion PostgreSQL si deux demandes arrivent exactement en même temps.
 */
@Service
public class ReservationService {

    static final String SPACE_UNAVAILABLE = "Cet espace n'est pas disponible à la réservation.";
    static final String NOT_YOURS = "Vous ne pouvez gérer que vos propres réservations.";
    static final String NOT_FOUND = "Réservation introuvable.";
    static final String SERIES_NOTHING_LEFT = "Cette série n'a plus de réservation à venir.";
    static final int MAX_CALENDAR_DAYS = 31;
    static final String INVALID_RANGE = "La période demandée doit compter entre 1 et " + MAX_CALENDAR_DAYS + " jours.";

    private final ReservationRepository reservationRepository;
    private final ReservationSeriesRepository seriesRepository;
    private final SpaceRepository spaceRepository;
    private final UserRepository userRepository;
    private final ReservationRules rules;
    private final Clock clock;
    private final ZoneId zone;
    private final ApplicationEventPublisher events;

    public ReservationService(ReservationRepository reservationRepository,
                              ReservationSeriesRepository seriesRepository, SpaceRepository spaceRepository,
                              UserRepository userRepository, ReservationRules rules, Clock clock,
                              AppProperties properties, ApplicationEventPublisher events) {
        this.reservationRepository = reservationRepository;
        this.seriesRepository = seriesRepository;
        this.spaceRepository = spaceRepository;
        this.userRepository = userRepository;
        this.rules = rules;
        this.clock = clock;
        this.zone = properties.zoneId();
        this.events = events;
    }

    /**
     * Crée une réservation, ou toutes les occurrences d'une série hebdomadaire.
     * Série : tout ou rien. Si une seule date est prise, rien n'est créé et les dates en conflit sont renvoyées.
     * Seule la première occurrence doit respecter la limite des 30 jours.
     */
    @Transactional
    public List<ReservationResponse> create(Long userId, ReservationRequest request) {
        User user = findUser(userId);
        List<LocalDate> dates = occurrenceDates(request.date(), request.occurrences());
        List<Period> periods = new ArrayList<>();
        for (int i = 0; i < dates.size(); i++) {
            periods.add(rules.validate(dates.get(i), request.startTime(), request.endTime(), i == 0));
        }
        Space space = findBookableSpace(request.spaceId());

        List<LocalDate> conflicts = conflictingDates(space, dates, periods);
        if (!conflicts.isEmpty()) {
            throw dates.size() == 1 ? slotTaken(space) : new SeriesConflictException(conflicts);
        }

        ReservationSeries series = dates.size() == 1 ? null : seriesRepository.save(ReservationSeries.create(
                user, space, dates.getFirst(), dates.getLast(), request.startTime(), request.endTime()));
        List<Reservation> reservations = periods.stream()
                .map(period -> Reservation.create(user, space, series, request.title(),
                        request.visibilityOrDefault(), period.start(), period.end()))
                .toList();
        saveOrConflict(space, () -> reservationRepository.saveAllAndFlush(reservations));

        Reservation first = reservations.getFirst();
        events.publishEvent(new ReservationCreatedEvent(user.getEmail(), user.getFirstName(), space.getName(),
                first.getTitle(), first.getStartAt(), first.getEndAt(), reservations.size()));
        return reservations.stream().map(ReservationResponse::from).toList();
    }

    /** La même date, chaque semaine : {@code count} dates en tout, la première comprise. */
    static List<LocalDate> occurrenceDates(LocalDate first, int count) {
        return IntStream.range(0, count).mapToObj(first::plusWeeks).toList();
    }

    /** Une seule requête pour toute la série, puis comparaison exacte occurrence par occurrence. */
    private List<LocalDate> conflictingDates(Space space, List<LocalDate> dates, List<Period> periods) {
        List<Reservation> existing = reservationRepository.findConfirmedOverlapping(space.getId(),
                periods.getFirst().start(), periods.getLast().end());
        List<LocalDate> conflicts = new ArrayList<>();
        for (int i = 0; i < periods.size(); i++) {
            Period period = periods.get(i);
            boolean taken = existing.stream().anyMatch(other ->
                    other.getStartAt().isBefore(period.end()) && other.getEndAt().isAfter(period.start()));
            if (taken) {
                conflicts.add(dates.get(i));
            }
        }
        return conflicts;
    }

    @Transactional(readOnly = true)
    public ReservationResponse get(Long userId, Long reservationId) {
        Reservation reservation = findReservation(reservationId);
        requireCanManage(findUser(userId), reservation.isOwnedBy(userId));
        return ReservationResponse.from(reservation);
    }

    /** Modifie une seule réservation (même si elle fait partie d'une série). */
    @Transactional
    public ReservationResponse update(Long userId, Long reservationId, ReservationRequest request) {
        Reservation reservation = findReservation(reservationId);
        requireCanManage(findUser(userId), reservation.isOwnedBy(userId));
        Period period = rules.validate(request.date(), request.startTime(), request.endTime());
        Space space = findBookableSpace(request.spaceId());
        if (reservationRepository.existsOverlap(space.getId(), period.start(), period.end(), reservation.getId())) {
            throw slotTaken(space);
        }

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
        requireCanManage(findUser(userId), reservation.isOwnedBy(userId));
        reservation.cancel(clock.instant());
        publishCancelled(List.of(reservation));
    }

    /** Annule les occurrences pas encore commencées ; les passées restent dans l'historique. */
    @Transactional
    public void cancelSeries(Long userId, Long seriesId) {
        ReservationSeries series = seriesRepository.findById(seriesId)
                .orElseThrow(() -> new NotFoundException("Série introuvable."));
        requireCanManage(findUser(userId), series.isOwnedBy(userId));
        Instant now = clock.instant();
        List<Reservation> cancellable = reservationRepository.findCancellableInSeries(seriesId, now);
        if (cancellable.isEmpty()) {
            throw new ConflictException(SERIES_NOTHING_LEFT);
        }
        cancellable.forEach(reservation -> reservation.cancel(now));
        publishCancelled(cancellable);
    }

    /**
     * Réservations confirmées du {@code from} (inclus) au {@code to} (exclu), dates de Paris.
     * Le titre d'une réservation privée d'un autre membre est masqué, sauf pour un admin.
     */
    @Transactional(readOnly = true)
    public List<CalendarEntryResponse> calendar(Long userId, LocalDate from, LocalDate to, Long spaceId) {
        long days = ChronoUnit.DAYS.between(from, to);
        if (days < 1 || days > MAX_CALENDAR_DAYS) {
            throw new BusinessException(INVALID_RANGE);
        }
        boolean admin = findUser(userId).getRole() == Role.ADMIN;
        Instant start = from.atStartOfDay(zone).toInstant();
        Instant end = to.atStartOfDay(zone).toInstant();
        List<Reservation> reservations = spaceId == null
                ? reservationRepository.findCalendar(start, end)
                : reservationRepository.findCalendarOfSpace(spaceId, start, end);
        return reservations.stream().map(r -> CalendarEntryResponse.from(r, userId, admin)).toList();
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> mine(Long userId, HistoryScope scope) {
        Instant now = clock.instant();
        List<Reservation> reservations = scope == HistoryScope.UPCOMING
                ? reservationRepository.findUpcoming(userId, now)
                : reservationRepository.findPast(userId, now);
        return reservations.stream().map(ReservationResponse::from).toList();
    }

    private void publishCancelled(List<Reservation> cancelled) {
        Reservation first = cancelled.getFirst();
        User owner = first.getUser();
        events.publishEvent(new ReservationCancelledEvent(owner.getEmail(), owner.getFirstName(),
                first.getSpace().getName(), first.getTitle(), first.getStartAt(), first.getEndAt(), cancelled.size()));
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

    private static void requireCanManage(User actor, boolean actorIsOwner) {
        if (!actorIsOwner && actor.getRole() != Role.ADMIN) {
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
