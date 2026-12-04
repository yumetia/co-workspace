package com.coworkspace.space;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * Espace réservable : un poste en open space ou une salle de réunion.
 * planX / planY / planW / planH : position sur le plan (repère 1200 x 700).
 */
@Entity
@Table(name = "spaces")
public class Space {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SpaceType type;

    @Column(nullable = false)
    private int capacity;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "plan_x", nullable = false)
    private int planX;

    @Column(name = "plan_y", nullable = false)
    private int planY;

    @Column(name = "plan_w", nullable = false)
    private int planW;

    @Column(name = "plan_h", nullable = false)
    private int planH;

    @Column(nullable = false)
    private boolean active;

    @ManyToMany
    @JoinTable(name = "space_equipments",
            joinColumns = @JoinColumn(name = "space_id"),
            inverseJoinColumns = @JoinColumn(name = "equipment_id"))
    private Set<Equipment> equipments = new HashSet<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /** Réservé à JPA. */
    protected Space() {
    }

    public boolean hasAllEquipments(Set<Long> equipmentIds) {
        Set<Long> owned = new HashSet<>();
        equipments.forEach(equipment -> owned.add(equipment.getId()));
        return owned.containsAll(equipmentIds);
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public SpaceType getType() {
        return type;
    }

    public int getCapacity() {
        return capacity;
    }

    public String getDescription() {
        return description;
    }

    public int getPlanX() {
        return planX;
    }

    public int getPlanY() {
        return planY;
    }

    public int getPlanW() {
        return planW;
    }

    public int getPlanH() {
        return planH;
    }

    public boolean isActive() {
        return active;
    }

    public Set<Equipment> getEquipments() {
        return equipments;
    }
}
