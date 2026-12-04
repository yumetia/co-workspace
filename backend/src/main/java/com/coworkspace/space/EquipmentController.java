package com.coworkspace.space;

import com.coworkspace.space.dto.EquipmentResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/equipments")
public class EquipmentController {

    private final SpaceService spaceService;

    public EquipmentController(SpaceService spaceService) {
        this.spaceService = spaceService;
    }

    @GetMapping
    public List<EquipmentResponse> list() {
        return spaceService.equipments();
    }
}
