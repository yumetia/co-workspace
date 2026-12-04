package com.coworkspace.space;

import com.coworkspace.common.config.AppProperties;
import com.coworkspace.common.exception.NotFoundException;
import com.coworkspace.space.SpaceStatusCalculator.Slot;
import com.coworkspace.space.dto.EquipmentResponse;
import com.coworkspace.space.dto.SpaceResponse;
import com.coworkspace.space.dto.SpaceStatusResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Consultation des espaces, de leurs équipements et de leur statut actuel. */
@Service
public class SpaceService {

    private final SpaceRepository spaceRepository;
    private final EquipmentRepository equipmentRepository;
    private final Clock clock;
    private final AppProperties properties;

    public SpaceService(SpaceRepository spaceRepository, EquipmentRepository equipmentRepository,
                        Clock clock, AppProperties properties) {
        this.spaceRepository = spaceRepository;
        this.equipmentRepository = equipmentRepository;
        this.clock = clock;
        this.properties = properties;
    }

    /** Filtrage en mémoire : une cinquantaine d'espaces, chargés en une requête avec leurs équipements. */
    @Transactional(readOnly = true)
    public List<SpaceResponse> list(SpaceFilter filter) {
        return spaceRepository.findAllByOrderByNameAsc().stream()
                .filter(filter::matches)
                .map(SpaceResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public SpaceResponse get(Long id) {
        return spaceRepository.findWithEquipmentsById(id)
                .map(SpaceResponse::from)
                .orElseThrow(() -> new NotFoundException("Espace introuvable."));
    }

    @Transactional(readOnly = true)
    public List<EquipmentResponse> equipments() {
        return equipmentRepository.findAllByOrderByNameAsc().stream().map(EquipmentResponse::from).toList();
    }

    /** Statut de chaque espace maintenant, en tenant compte des réservations jusqu'à minuit (heure de Paris). */
    @Transactional(readOnly = true)
    public List<SpaceStatusResponse> statuses() {
        Instant now = clock.instant();
        Instant endOfDay = LocalDate.ofInstant(now, properties.zoneId()).plusDays(1)
                .atStartOfDay(properties.zoneId()).toInstant();
        Map<Long, List<Slot>> slotsBySpace = spaceRepository.findReservedSlots(now, endOfDay).stream()
                .collect(Collectors.groupingBy(SpaceRepository.ReservedSlot::getSpaceId,
                        Collectors.mapping(slot -> new Slot(slot.getStartAt(), slot.getEndAt()), Collectors.toList())));

        return spaceRepository.findAll().stream()
                .map(space -> {
                    var result = SpaceStatusCalculator.compute(space.isActive(),
                            slotsBySpace.getOrDefault(space.getId(), List.of()), now);
                    return new SpaceStatusResponse(space.getId(), result.status(), result.until());
                })
                .toList();
    }
}
