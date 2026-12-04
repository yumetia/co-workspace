package com.coworkspace.space.dto;

import com.coworkspace.space.SpaceStatus;
import java.time.Instant;

/** {@code until} : fin de la réservation en cours, ou début de la prochaine ; null sinon. */
public record SpaceStatusResponse(Long spaceId, SpaceStatus status, Instant until) {
}
