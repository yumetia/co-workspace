package com.coworkspace.space.dto;

import com.coworkspace.space.Equipment;

public record EquipmentResponse(Long id, String name, String icon) {

    public static EquipmentResponse from(Equipment equipment) {
        return new EquipmentResponse(equipment.getId(), equipment.getName(), equipment.getIcon());
    }
}
