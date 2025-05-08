package com.fleet.repository;

import com.fleet.domain.Accessory;
import com.fleet.domain.RecordStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AccessoryRepository extends JpaRepository<Accessory, Long> {

    List<Accessory> findByStatusOrderByNameAsc(RecordStatus status);

    Optional<Accessory> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    @Query("""
            select distinct a from Accessory a
            left join fetch a.brand
            left join fetch a.category
            where a.status <> com.fleet.domain.RecordStatus.DELETED
              and (:q is null or :q = '' or lower(a.name) like lower(concat('%', :q, '%')))
            """)
    Page<Accessory> search(@Param("q") String query, Pageable pageable);

    @Query("select a from Accessory a left join fetch a.vendors where a.id = :id")
    Optional<Accessory> findByIdWithVendors(@Param("id") Long id);
}
