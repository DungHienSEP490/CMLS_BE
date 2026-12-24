package com.fpt.cmls.modules.dispatch.model.entity;

import com.fpt.cmls.modules.fleet.model.entity.Driver;
import com.fpt.cmls.modules.fleet.model.entity.Vehicle;
import com.fpt.cmls.modules.user.model.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Immutable;

import java.time.Instant;

@Entity
@Table(name = "trip_reassignment_logs")
@Immutable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TripReassignmentLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trip_id", nullable = false)
    private DeliveryTrip trip;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "old_vehicle_id", nullable = false)
    private Vehicle oldVehicle;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "new_vehicle_id", nullable = false)
    private Vehicle newVehicle;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "old_driver_id", nullable = false)
    private Driver oldDriver;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "new_driver_id", nullable = false)
    private Driver newDriver;

    @Column(name = "reason", nullable = false, columnDefinition = "TEXT")
    private String reason;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reassigned_by", nullable = false)
    private User reassignedBy;

    @Column(name = "reassigned_at", nullable = false, updatable = false)
    private Instant reassignedAt;

    @PrePersist
    protected void onCreate() {
        if (reassignedAt == null) {
            reassignedAt = Instant.now();
        }
    }
}
