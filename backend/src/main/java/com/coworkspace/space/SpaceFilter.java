package com.coworkspace.space;

import java.util.Set;

/**
 * Critères de recherche d'espaces, tous facultatifs et combinables.
 * Un espace doit posséder TOUS les équipements demandés.
 */
public record SpaceFilter(SpaceType type, Set<Long> equipmentIds, Integer minCapacity) {

    public SpaceFilter {
        equipmentIds = equipmentIds == null ? Set.of() : Set.copyOf(equipmentIds);
    }

    public boolean matches(Space space) {
        return (type == null || space.getType() == type)
                && (minCapacity == null || space.getCapacity() >= minCapacity)
                && space.hasAllEquipments(equipmentIds);
    }
}
