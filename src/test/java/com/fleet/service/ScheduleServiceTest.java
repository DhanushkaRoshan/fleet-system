package com.fleet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fleet.domain.Schedule;
import com.fleet.domain.ScheduleStatus;
import com.fleet.domain.Vehicle;
import com.fleet.dto.ScheduleForm;
import com.fleet.repository.EmployeeRepository;
import com.fleet.repository.ScheduleRepository;
import com.fleet.repository.VehicleRepository;
import com.fleet.support.BusinessRuleException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ScheduleServiceTest {

    @Mock ScheduleRepository schedules;
    @Mock VehicleRepository vehicles;
    @Mock EmployeeRepository employees;
    @Mock ActivityLogService activity;

    @InjectMocks ScheduleService service;

    private static ScheduleForm form(LocalDateTime start, LocalDateTime end) {
        ScheduleForm f = new ScheduleForm();
        f.setTitle("Colombo to Kandy");
        f.setStartAt(start);
        f.setEndAt(end);
        f.setScheduleStatus(ScheduleStatus.PLANNED);
        f.setVehicleIds(Set.of(1L));
        return f;
    }

    private static Schedule existing(String title) {
        Schedule s = new Schedule();
        s.setTitle(title);
        return s;
    }

    @Test
    @DisplayName("a vehicle already booked for an overlapping window is refused, naming the clash")
    void rejectsDoubleBooking() {
        LocalDateTime start = LocalDateTime.of(2027, 3, 4, 6, 0);
        when(schedules.findConflicts(anyList(), any(), any(), eq(null)))
                .thenReturn(List.of(existing("Airport transfer")));

        assertThatThrownBy(() -> service.save(form(start, start.plusHours(12))))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Airport transfer");

        verify(schedules, never()).save(any());
    }

    @Test
    @DisplayName("an end time at or before the start is refused")
    void rejectsBackwardsWindow() {
        LocalDateTime start = LocalDateTime.of(2027, 3, 4, 18, 0);

        assertThatThrownBy(() -> service.save(form(start, start.minusHours(12))))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("end time must be after");

        assertThatThrownBy(() -> service.save(form(start, start)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    @DisplayName("a free vehicle and a sane window save cleanly")
    void savesWhenThereIsNoConflict() {
        LocalDateTime start = LocalDateTime.of(2027, 3, 4, 6, 0);
        Vehicle v = new Vehicle();
        v.setId(1L);
        when(schedules.findConflicts(anyList(), any(), any(), eq(null))).thenReturn(List.of());
        when(vehicles.findAllById(anyList())).thenReturn(List.of(v));
        when(schedules.save(any(Schedule.class))).thenAnswer(i -> i.getArgument(0));

        Schedule saved = service.save(form(start, start.plusHours(12)));

        assertThat(saved.getTitle()).isEqualTo("Colombo to Kandy");
        assertThat(saved.getVehicles()).containsExactly(v);
        verify(activity).record(eq("CREATE"), eq("Schedule"), any(), eq("Colombo to Kandy"));
    }

    @Test
    @DisplayName("editing a schedule excludes itself from the conflict check")
    void editIgnoresItself() {
        LocalDateTime start = LocalDateTime.of(2027, 3, 4, 6, 0);
        ScheduleForm f = form(start, start.plusHours(12));
        f.setId(7L);

        Schedule current = existing("Colombo to Kandy");
        current.setId(7L);
        when(schedules.findByIdWithAssignments(7L)).thenReturn(java.util.Optional.of(current));
        when(schedules.findConflicts(anyList(), any(), any(), eq(7L))).thenReturn(List.of());
        when(vehicles.findAllById(anyList())).thenReturn(List.of());
        when(schedules.save(any(Schedule.class))).thenAnswer(i -> i.getArgument(0));

        service.save(f);

        verify(schedules).findConflicts(anyList(), any(), any(), eq(7L));
    }
}
