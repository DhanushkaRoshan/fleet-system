package com.fleet.repository;

import com.fleet.domain.Employee;
import com.fleet.domain.RecordStatus;
import com.fleet.domain.UserRole;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    Optional<Employee> findByEmployeeNumberIgnoreCase(String employeeNumber);

    Optional<Employee> findByEmployeeNumberIgnoreCaseAndStatus(String employeeNumber, RecordStatus status);

    Optional<Employee> findByEmailIgnoreCaseAndStatus(String email, RecordStatus status);

    boolean existsByEmployeeNumberIgnoreCase(String employeeNumber);

    boolean existsByEmployeeNumberIgnoreCaseAndIdNot(String employeeNumber, Long id);

    long countByStatus(RecordStatus status);

    long countByStatusAndRole(RecordStatus status, UserRole role);

    List<Employee> findByStatusAndRoleOrderByNameAsc(RecordStatus status, UserRole role);

    List<Employee> findByStatusOrderByNameAsc(RecordStatus status);

    @Query("""
            select e from Employee e
            where e.status <> com.fleet.domain.RecordStatus.DELETED
              and (:q is null or :q = ''
                   or lower(e.name) like lower(concat('%', :q, '%'))
                   or lower(e.employeeNumber) like lower(concat('%', :q, '%'))
                   or lower(coalesce(e.nic, '')) like lower(concat('%', :q, '%'))
                   or lower(coalesce(e.mobile, '')) like lower(concat('%', :q, '%')))
            """)
    Page<Employee> search(@Param("q") String query, Pageable pageable);

    @Query("""
            select e from Employee e
            where e.status = com.fleet.domain.RecordStatus.ACTIVE
              and e.licenceExpiryDate is not null
              and e.licenceExpiryDate <= :cutoff
            order by e.licenceExpiryDate asc
            """)
    List<Employee> findLicencesExpiringBefore(@Param("cutoff") LocalDate cutoff, Pageable pageable);
}
