package com.fleet.repository;

import com.fleet.domain.RecordStatus;
import com.fleet.domain.VehicleLog;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VehicleLogRepository extends JpaRepository<VehicleLog, Long> {

    @Query("""
            select l from VehicleLog l
            left join fetch l.employee
            where l.vehicle.id = :vehicleId and l.status = :status
            order by l.loggedAt desc
            """)
    List<VehicleLog> findForVehicle(@Param("vehicleId") Long vehicleId, @Param("status") RecordStatus status);

    @Query("""
            select l from VehicleLog l
            join fetch l.vehicle v
            left join fetch l.employee
            where l.status <> com.fleet.domain.RecordStatus.DELETED
              and (:q is null or :q = ''
                   or lower(v.registrationNumber) like lower(concat('%', :q, '%'))
                   or lower(coalesce(l.note, '')) like lower(concat('%', :q, '%')))
            """)
    Page<VehicleLog> search(@Param("q") String query, Pageable pageable);
}
