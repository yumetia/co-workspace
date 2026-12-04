package com.coworkspace.reservation;

import com.coworkspace.common.security.CurrentUserId;
import com.coworkspace.reservation.dto.ReservationRequest;
import com.coworkspace.reservation.dto.ReservationResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Réservations : chacun gère les siennes, un admin peut gérer toutes les réservations. */
@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    /** Renvoie la liste des réservations créées (une seule, ou toutes les occurrences d'une série). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public List<ReservationResponse> create(@CurrentUserId Long userId,
                                            @Valid @RequestBody ReservationRequest request) {
        return reservationService.create(userId, request);
    }

    @GetMapping("/{id}")
    public ReservationResponse get(@CurrentUserId Long userId, @PathVariable Long id) {
        return reservationService.get(userId, id);
    }

    @PutMapping("/{id}")
    public ReservationResponse update(@CurrentUserId Long userId, @PathVariable Long id,
                                      @Valid @RequestBody ReservationRequest request) {
        return reservationService.update(userId, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@CurrentUserId Long userId, @PathVariable Long id) {
        reservationService.cancel(userId, id);
    }
}
