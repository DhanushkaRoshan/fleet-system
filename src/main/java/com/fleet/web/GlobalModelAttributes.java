package com.fleet.web;

import com.fleet.config.FleetProperties;
import com.fleet.config.FleetUserDetails;
import com.fleet.service.SettingsService;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

/** Model entries every page needs: the org name for the header and the signed-in user. */
@ControllerAdvice(assignableTypes = {
        DashboardController.class, VehicleController.class, EmployeeController.class,
        FuelTypeController.class, AccessoryController.class, VendorController.class,
        MaintenanceController.class, ScheduleController.class, GpsController.class,
        VehicleLogController.class, ReportController.class, SettingsController.class
})
public class GlobalModelAttributes {

    private final SettingsService settingsService;
    private final FleetProperties properties;

    public GlobalModelAttributes(SettingsService settingsService, FleetProperties properties) {
        this.settingsService = settingsService;
        this.properties = properties;
    }

    @ModelAttribute("organizationName")
    public String organizationName() {
        try {
            return settingsService.organization().getName();
        } catch (RuntimeException e) {
            return "Fleet Management";
        }
    }

    @ModelAttribute("currentUser")
    public FleetUserDetails currentUser(@AuthenticationPrincipal FleetUserDetails user) {
        return user;
    }

    @ModelAttribute("googleMapsKey")
    public String googleMapsKey() {
        return properties.maps().googleApiKey();
    }
}
