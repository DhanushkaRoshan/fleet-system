package com.fleet.api;

import com.fleet.config.FleetUserDetails;
import com.fleet.domain.Schedule;
import com.fleet.dto.PasswordChangeForm;
import com.fleet.service.GpsService;
import com.fleet.service.ScheduleService;
import com.fleet.service.SettingsService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * JSON API for the driver mobile app. Replaces the legacy root-level servlets
 * ({@code /Gps}, {@code /MobileLog}, {@code /ViewShedule}, {@code /ChangePassword}),
 * which took form parameters and returned ad-hoc strings.
 *
 * <p>Authenticated with HTTP Basic over the stateless chain in {@code SecurityConfig}.
 */
@RestController
@RequestMapping("/api/v1")
public class MobileApiController {

    private final GpsService gpsService;
    private final ScheduleService scheduleService;
    private final SettingsService settingsService;

    public MobileApiController(GpsService gpsService,
                               ScheduleService scheduleService,
                               SettingsService settingsService) {
        this.gpsService = gpsService;
        this.scheduleService = scheduleService;
        this.settingsService = settingsService;
    }

    /** Unauthenticated liveness probe for the mobile client. */
    @GetMapping("/ping")
    public Map<String, Object> ping() {
        return Map.of("status", "ok", "time", Instant.now().toString());
    }

    @GetMapping("/me")
    public Map<String, Object> me(@AuthenticationPrincipal FleetUserDetails user) {
        return Map.of(
                "id", user.getEmployeeId(),
                "employeeNumber", user.getUsername(),
                "name", user.getDisplayName(),
                "roles", user.getAuthorities().stream().map(Object::toString).toList());
    }

    @GetMapping("/schedules/mine")
    public List<Map<String, Object>> mySchedules(@AuthenticationPrincipal FleetUserDetails user) {
        return scheduleService.upcomingForDriver(user.getEmployeeId()).stream()
                .map(MobileApiController::scheduleJson)
                .toList();
    }

    @PostMapping("/gps")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> reportPosition(@Valid @RequestBody GpsReport report) {
        var track = gpsService.record(report.vehicleId(), report.latitude(), report.longitude(),
                report.speedKph(), report.headingDeg(), report.recordedAt());
        return Map.of("id", track.getId(), "recordedAt", track.getRecordedAt().toString());
    }

    @PostMapping("/password")
    public Map<String, String> changePassword(@AuthenticationPrincipal FleetUserDetails user,
                                              @Valid @RequestBody PasswordChangeForm form) {
        settingsService.changePassword(user.getUsername(), form);
        return Map.of("status", "changed");
    }

    private static Map<String, Object> scheduleJson(Schedule s) {
        return Map.of(
                "id", s.getId(),
                "title", s.getTitle(),
                "from", s.getStartFrom() == null ? "" : s.getStartFrom(),
                "to", s.getEndTo() == null ? "" : s.getEndTo(),
                "startAt", s.getStartAt().toString(),
                "endAt", s.getEndAt().toString(),
                "status", s.getScheduleStatus().name(),
                "vehicles", s.getVehicles().stream().map(v -> v.getRegistrationNumber()).toList());
    }

    /** Position report body. */
    public record GpsReport(
            @NotNull Long vehicleId,
            @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") BigDecimal latitude,
            @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") BigDecimal longitude,
            BigDecimal speedKph,
            BigDecimal headingDeg,
            Instant recordedAt) {
    }
}
