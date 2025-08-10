package com.fleet.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fleet.domain.GpsTrack;
import com.fleet.service.GpsService;
import com.fleet.service.VehicleService;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/gps")
public class GpsController {

    private final GpsService gpsService;
    private final VehicleService vehicleService;
    private final ObjectMapper objectMapper;

    public GpsController(GpsService gpsService, VehicleService vehicleService, ObjectMapper objectMapper) {
        this.gpsService = gpsService;
        this.vehicleService = vehicleService;
        this.objectMapper = objectMapper;
    }

    @ModelAttribute("active")
    String active() {
        return "gps";
    }

    @GetMapping
    public String live(Model model) {
        List<GpsTrack> positions = gpsService.livePositions();
        model.addAttribute("positions", positions);
        // Serialised here rather than assembled in the template, so a registration number
        // containing a quote cannot break the payload the plotter parses.
        model.addAttribute("positionsJson", toJson(positions.stream().map(GpsController::toJson).toList()));
        return "gps/live";
    }

    /** Polled by the live map so markers move without a full page reload. */
    @GetMapping("/live.json")
    @ResponseBody
    public List<Map<String, Object>> livePositions() {
        return gpsService.livePositions().stream().map(GpsController::toJson).toList();
    }

    @GetMapping("/history")
    public String history(@RequestParam(required = false) Long vehicleId,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                          Model model) {
        LocalDate day = date == null ? LocalDate.now() : date;
        model.addAttribute("vehicles", vehicleService.activeVehicles());
        model.addAttribute("vehicleId", vehicleId);
        model.addAttribute("date", day);

        if (vehicleId != null) {
            ZoneId zone = ZoneId.systemDefault();
            List<GpsTrack> points = gpsService.history(vehicleId,
                    day.atStartOfDay(zone).toInstant(),
                    day.atTime(LocalTime.MAX).atZone(zone).toInstant());
            List<Map<String, Object>> rows = points.stream().map(GpsController::toJson).toList();
            model.addAttribute("vehicle", vehicleService.get(vehicleId));
            model.addAttribute("points", rows);
            model.addAttribute("pointsJson", toJson(rows));
            model.addAttribute("pointCount", rows.size());
        }
        return "gps/history";
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            return "[]";
        }
    }

    private static Map<String, Object> toJson(GpsTrack t) {
        return Map.of(
                "vehicleId", t.getVehicle().getId(),
                "registration", t.getVehicle().getRegistrationNumber(),
                "lat", t.getLatitude(),
                "lng", t.getLongitude(),
                "speed", t.getSpeedKph() == null ? 0 : t.getSpeedKph(),
                "at", t.getRecordedAt().toString());
    }
}
