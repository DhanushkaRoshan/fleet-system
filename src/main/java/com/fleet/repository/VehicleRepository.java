package com.fleet.repository;

import com.fleet.domain.RecordStatus;
import com.fleet.domain.Vehicle;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    Optional<Vehicle> findByRegistrationNumberIgnoreCase(String registrationNumber);

    /**
     * Detail view load. open-in-view is off, so the lazy category and fuel type have to be
     * fetched here rather than left as proxies for the template to trip over.
     */
    @Query("""
            select v from Vehicle v
            left join fetch v.category
            left join fetch v.fuelType
            where v.id = :id
            """)
    Optional<Vehicle> findDetailById(@Param("id") Long id);

    boolean existsByRegistrationNumberIgnoreCase(String registrationNumber);

    boolean existsByRegistrationNumberIgnoreCaseAndIdNot(String registrationNumber, Long id);

    long countByStatus(RecordStatus status);

    List<Vehicle> findByStatusOrderByRegistrationNumberAsc(RecordStatus status);

    @Query("""
            select v from Vehicle v
            left join fetch v.category
            left join fetch v.fuelType
            where v.status <> com.fleet.domain.RecordStatus.DELETED
              and (:q is null or :q = ''
                   or lower(v.registrationNumber) like lower(concat('%', :q, '%'))
                   or lower(coalesce(v.make, '')) like lower(concat('%', :q, '%'))
                   or lower(coalesce(v.model, '')) like lower(concat('%', :q, '%'))
                   or lower(coalesce(v.chassisNumber, '')) like lower(concat('%', :q, '%')))
            """)
    Page<Vehicle> search(@Param("q") String query, Pageable pageable);

    @Query("""
            select v from Vehicle v
            where v.status = com.fleet.domain.RecordStatus.ACTIVE
              and ((v.insuranceExpiryDate is not null and v.insuranceExpiryDate <= :cutoff)
                or (v.licenceExpiryDate is not null and v.licenceExpiryDate <= :cutoff))
            order by
              case when v.insuranceExpiryDate is null then v.licenceExpiryDate
                   when v.licenceExpiryDate is null then v.insuranceExpiryDate
                   when v.insuranceExpiryDate < v.licenceExpiryDate then v.insuranceExpiryDate
                   else v.licenceExpiryDate end asc
            """)
    List<Vehicle> findExpiringBefore(@Param("cutoff") LocalDate cutoff, Pageable pageable);

    @Query("select coalesce(sum(v.purchasePrice), 0) from Vehicle v where v.status = com.fleet.domain.RecordStatus.ACTIVE")
    java.math.BigDecimal totalFleetPurchaseValue();
}
