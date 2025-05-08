package com.fleet.repository;

import com.fleet.domain.FuelType;
import com.fleet.domain.RecordStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FuelTypeRepository extends JpaRepository<FuelType, Long> {

    List<FuelType> findByStatusOrderByNameAsc(RecordStatus status);

    Optional<FuelType> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    @Query("""
            select f from FuelType f
            where f.status <> com.fleet.domain.RecordStatus.DELETED
              and (:q is null or :q = '' or lower(f.name) like lower(concat('%', :q, '%')))
            """)
    Page<FuelType> search(@Param("q") String query, Pageable pageable);
}
