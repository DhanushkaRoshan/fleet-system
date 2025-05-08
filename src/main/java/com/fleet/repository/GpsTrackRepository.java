package com.fleet.repository;

import com.fleet.domain.GpsTrack;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GpsTrackRepository extends JpaRepository<GpsTrack, Long> {

    Optional<GpsTrack> findFirstByVehicleIdOrderByRecordedAtDesc(Long vehicleId);

    /**
     * Fetches the vehicle eagerly: open-in-view is off, so a proxy left here would blow up
     * when the controller serialises the row after the transaction has closed.
     */
    @Query("""
            select g from GpsTrack g join fetch g.vehicle
            where g.vehicle.id = :vehicleId and g.recordedAt between :from and :to
            order by g.recordedAt asc
            """)
    List<GpsTrack> findHistory(@Param("vehicleId") Long vehicleId,
                               @Param("from") Instant from,
                               @Param("to") Instant to);

    /**
     * Latest fix per vehicle, for the live map. The subquery picks the newest
     * {@code recorded_at} per vehicle and the outer query fetches that row.
     */
    @Query("""
            select g from GpsTrack g join fetch g.vehicle v
            where g.recordedAt = (
                select max(g2.recordedAt) from GpsTrack g2 where g2.vehicle = g.vehicle
            )
            and v.status = com.fleet.domain.RecordStatus.ACTIVE
            order by v.registrationNumber
            """)
    List<GpsTrack> findLatestPerVehicle();

    @Query("select g from GpsTrack g join fetch g.vehicle where g.vehicle.id = :vehicleId order by g.recordedAt desc")
    List<GpsTrack> findRecent(@Param("vehicleId") Long vehicleId, Pageable pageable);
}
