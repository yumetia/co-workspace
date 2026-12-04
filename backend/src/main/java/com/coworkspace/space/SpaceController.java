package com.coworkspace.space;

import com.coworkspace.space.dto.SpaceResponse;
import com.coworkspace.space.dto.SpaceStatusResponse;
import java.util.List;
import java.util.Set;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Espaces réservables, visibles par tous les membres connectés. */
@RestController
@RequestMapping("/api/spaces")
public class SpaceController {

    private final SpaceService spaceService;

    public SpaceController(SpaceService spaceService) {
        this.spaceService = spaceService;
    }

    /** Exemple : {@code /api/spaces?type=MEETING_ROOM&equipment=4&equipment=7&minCapacity=6}. */
    @GetMapping
    public List<SpaceResponse> list(@RequestParam(required = false) SpaceType type,
                                    @RequestParam(name = "equipment", required = false) Set<Long> equipmentIds,
                                    @RequestParam(required = false) Integer minCapacity) {
        return spaceService.list(new SpaceFilter(type, equipmentIds, minCapacity));
    }

    @GetMapping("/status")
    public List<SpaceStatusResponse> statuses() {
        return spaceService.statuses();
    }

    @GetMapping("/{id}")
    public SpaceResponse get(@PathVariable Long id) {
        return spaceService.get(id);
    }
}
