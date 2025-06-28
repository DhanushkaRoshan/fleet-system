package com.fleet.service;

import com.fleet.domain.GpsTrack;
import com.fleet.domain.Vehicle;
import com.fleet.repository.GpsTrackRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class GpsService {

    private final GpsTrackRepository tracks;
    private final VehicleService vehicleService;

    public GpsService(GpsTrackRepository tracks, VehicleService vehicleService) {
        this.tracks = tracks;
        this.vehicleService = vehicleService;
    }

    /** Newest fix for each active vehicle - the data behind the live map. */
    public List<GpsTrack> livePositions() {
        return tracks.findLatestPerVehicle();
    }

    public Optional<GpsTrack> latestFor(Long vehicleId) {
        return tracks.findFirstByVehicleIdOrderByRecordedAtDesc(vehicleId);
    }

    public List<GpsTrack> history(Long vehicleId, Instant from, Instant to) {
        return tracks.findHistory(vehicleId, from, to);
    }

    public List<GpsTrack> recent(Long vehicleId, int limit) {
        return tracks.findRecent(vehicleId, PageRequest.of(0, limit));
    }

    @Transactional
    public GpsTrack record(Long vehicleId, BigDecimal latitude, BigDecimal longitude,
                           BigDecimal speedKph, BigDecimal headingDeg, Instant recordedAt) {
        Vehicle vehicle = vehicleService.get(vehicleId);
        GpsTrack track = new GpsTrack();
        track.setVehicle(vehicle);
        track.setLatitude(latitude);
        track.setLongitude(longitude);
        track.setSpeedKph(speedKph);
        track.setHeadingDeg(headingDeg);
        track.setRecordedAt(recordedAt == null ? Instant.now() : recordedAt);
        return tracks.save(track);
    }
}
