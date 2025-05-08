package com.fleet.repository;

import com.fleet.domain.Maintenance;
import com.fleet.domain.MaintenanceType;
import com.fleet.domain.RecordStatus;
import com.fleet.repository.projection.CostByType;
import com.fleet.repository.projection.CostByVehicle;
import com.fleet.repository.projection.MonthlyCost;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MaintenanceRepository extends JpaRepository<Maintenance, Long> {

    @Query("""
            select m from Maintenance m
            join fetch m.vehicle v
            left join fetch m.accessory
            left join fetch m.vendor
            where m.status <> com.fleet.domain.RecordStatus.DELETED
              and (:type is null or m.type = :type)
              and (:from is null or m.performedOn >= :from)
              and (:to is null or m.performedOn <= :to)
              and (:q is null or :q = ''
                   or lower(v.registrationNumber) like lower(concat('%', :q, '%'))
                   or lower(coalesce(m.description, '')) like lower(concat('%', :q, '%'))
                   or lower(coalesce(m.referenceNumber, '')) like lower(concat('%', :q, '%')))
            """)
    Page<Maintenance> search(@Param("q") String query,
                             @Param("type") MaintenanceType type,
                             @Param("from") LocalDate from,
                             @Param("to") LocalDate to,
                             Pageable pageable);

    List<Maintenance> findByVehicleIdAndStatusOrderByPerformedOnDesc(Long vehicleId, RecordStatus status);

    @Query("""
            select coalesce(sum(m.totalPrice), 0) from Maintenance m
            where m.status = com.fleet.domain.RecordStatus.ACTIVE
              and (:from is null or m.performedOn >= :from)
              and (:to is null or m.performedOn <= :to)
            """)
    BigDecimal totalSpend(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
            select m.type as type, count(m) as entryCount, coalesce(sum(m.totalPrice), 0) as total
            from Maintenance m
            where m.status = com.fleet.domain.RecordStatus.ACTIVE
              and (:from is null or m.performedOn >= :from)
              and (:to is null or m.performedOn <= :to)
            group by m.type
            order by sum(m.totalPrice) desc
            """)
    List<CostByType> spendByType(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
            select v.id as vehicleId, v.registrationNumber as registrationNumber,
                   count(m) as entryCount, coalesce(sum(m.totalPrice), 0) as total
            from Maintenance m join m.vehicle v
            where m.status = com.fleet.domain.RecordStatus.ACTIVE
              and (:from is null or m.performedOn >= :from)
              and (:to is null or m.performedOn <= :to)
            group by v.id, v.registrationNumber
            order by sum(m.totalPrice) desc
            """)
    List<CostByVehicle> spendByVehicle(@Param("from") LocalDate from,
                                       @Param("to") LocalDate to,
                                       Pageable pageable);

    @Query("""
            select year(m.performedOn) as yearValue, month(m.performedOn) as monthValue,
                   coalesce(sum(m.totalPrice), 0) as total
            from Maintenance m
            where m.status = com.fleet.domain.RecordStatus.ACTIVE
              and m.performedOn >= :from
            group by year(m.performedOn), month(m.performedOn)
            order by year(m.performedOn), month(m.performedOn)
            """)
    List<MonthlyCost> monthlySpendSince(@Param("from") LocalDate from);
}
