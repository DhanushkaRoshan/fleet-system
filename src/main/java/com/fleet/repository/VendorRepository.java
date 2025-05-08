package com.fleet.repository;

import com.fleet.domain.RecordStatus;
import com.fleet.domain.Vendor;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VendorRepository extends JpaRepository<Vendor, Long> {

    List<Vendor> findByStatusOrderByNameAsc(RecordStatus status);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    @Query("""
            select v from Vendor v
            where v.status <> com.fleet.domain.RecordStatus.DELETED
              and (:q is null or :q = ''
                   or lower(v.name) like lower(concat('%', :q, '%'))
                   or lower(coalesce(v.email, '')) like lower(concat('%', :q, '%'))
                   or lower(coalesce(v.telephone, '')) like lower(concat('%', :q, '%')))
            """)
    Page<Vendor> search(@Param("q") String query, Pageable pageable);
}
