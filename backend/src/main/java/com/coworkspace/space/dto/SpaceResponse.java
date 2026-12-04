package com.coworkspace.space.dto;

import com.coworkspace.space.Space;
import com.coworkspace.space.SpaceType;
import java.util.Comparator;
import java.util.List;

public record SpaceResponse(
        Long id,
        String name,
        SpaceType type,
        int capacity,
        String description,
        boolean active,
        Plan plan,
        List<EquipmentResponse> equipments) {

    /** Position et taille sur le plan (repère 1200 x 700). */
    public record Plan(int x, int y, int w, int h) {
    }

    public static SpaceResponse from(Space space) {
        return new SpaceResponse(
                space.getId(),
                space.getName(),
                space.getType(),
                space.getCapacity(),
                space.getDescription(),
                space.isActive(),
                new Plan(space.getPlanX(), space.getPlanY(), space.getPlanW(), space.getPlanH()),
                space.getEquipments().stream()
                        .map(EquipmentResponse::from)
                        .sorted(Comparator.comparing(EquipmentResponse::name))
                        .toList());
    }
}
