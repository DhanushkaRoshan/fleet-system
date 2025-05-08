package com.fleet.repository;

import com.fleet.domain.RecordStatus;
import com.fleet.domain.Schedule;
import com.fleet.domain.ScheduleStatus;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ScheduleRepository extends JpaRepository<Schedule, Long> {

    @Query(value = """
            select distinct s from Schedule s
            left join s.vehicles v
            where s.status <> com.fleet.domain.RecordStatus.DELETED
              and (:status is null or s.scheduleStatus = :status)
              and (:q is null or :q = ''
                   or lower(s.title) like lower(concat('%', :q, '%'))
                   or lower(coalesce(s.startFrom, '')) like lower(concat('%', :q, '%'))
                   or lower(coalesce(s.endTo, '')) like lower(concat('%', :q, '%'))
                   or lower(v.registrationNumber) like lower(concat('%', :q, '%')))
            """,
            countQuery = """
            select count(distinct s) from Schedule s
            left join s.vehicles v
            where s.status <> com.fleet.domain.RecordStatus.DELETED
              and (:status is null or s.scheduleStatus = :status)
              and (:q is null or :q = ''
                   or lower(s.title) like lower(concat('%', :q, '%'))
                   or lower(coalesce(s.startFrom, '')) like lower(concat('%', :q, '%'))
                   or lower(coalesce(s.endTo, '')) like lower(concat('%', :q, '%'))
                   or lower(v.registrationNumber) like lower(concat('%', :q, '%')))
            """)
    Page<Schedule> search(@Param("q") String query,
                          @Param("status") ScheduleStatus status,
                          Pageable pageable);

    @Query("select s from Schedule s left join fetch s.vehicles left join fetch s.drivers where s.id = :id")
    Optional<Schedule> findByIdWithAssignments(@Param("id") Long id);

    /**
     * Initialises the vehicle and driver sets for one page of results.
     *
     * <p>The rows are already in the persistence context, so this second query populates
     * their collections in place. Doing it this way keeps paging in the database - adding
     * the fetch joins to {@link #search} instead would force Hibernate to page in memory.
     */
    @Query("""
            select distinct s from Schedule s
            left join fetch s.vehicles
            left join fetch s.drivers
            where s.id in :ids
            """)
    List<Schedule> fetchAssignments(@Param("ids") List<Long> ids);

    /**
     * Schedules that would double-book a vehicle. Two windows overlap when each starts
     * before the other ends; {@code excludeId} lets an edit ignore its own row.
     */
    @Query("""
            select distinct s from Schedule s join s.vehicles v
            where s.status = com.fleet.domain.RecordStatus.ACTIVE
              and s.scheduleStatus <> com.fleet.domain.ScheduleStatus.CANCELLED
              and v.id in :vehicleIds
              and s.startAt < :endAt and s.endAt > :startAt
              and (:excludeId is null or s.id <> :excludeId)
            """)
    List<Schedule> findConflicts(@Param("vehicleIds") List<Long> vehicleIds,
                                 @Param("startAt") LocalDateTime startAt,
                                 @Param("endAt") LocalDateTime endAt,
                                 @Param("excludeId") Long excludeId);

    @Query("""
            select distinct s from Schedule s
            left join fetch s.vehicles
            join s.drivers d
            where d.id = :driverId
              and s.status = com.fleet.domain.RecordStatus.ACTIVE
              and s.scheduleStatus <> com.fleet.domain.ScheduleStatus.CANCELLED
              and s.endAt >= :from
            order by s.startAt asc
            """)
    List<Schedule> findUpcomingForDriver(@Param("driverId") Long driverId,
                                         @Param("from") LocalDateTime from);

    @Query("""
            select distinct s from Schedule s
            left join fetch s.vehicles
            where s.status = com.fleet.domain.RecordStatus.ACTIVE
              and s.scheduleStatus <> com.fleet.domain.ScheduleStatus.CANCELLED
              and s.startAt between :from and :to
            order by s.startAt asc
            """)
    List<Schedule> findBetween(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    long countByStatusAndScheduleStatus(RecordStatus status, ScheduleStatus scheduleStatus);
}
