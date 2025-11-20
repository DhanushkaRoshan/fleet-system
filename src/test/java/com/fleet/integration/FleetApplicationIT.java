package com.fleet.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fleet.domain.RecordStatus;
import com.fleet.domain.Vehicle;
import com.fleet.repository.EmployeeRepository;
import com.fleet.repository.MaintenanceRepository;
import com.fleet.repository.VehicleRepository;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * End-to-end coverage against a real MySQL: Flyway applies the schema and the seed, the
 * security rules hold, and a record can be created through the web layer.
 *
 * <p>Skipped automatically when Docker is not available, so {@code mvn test} still passes
 * on a machine without it.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class FleetApplicationIT {

    @Container
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4")
            .withDatabaseName("fleet")
            .withUsername("fleet")
            .withPassword("fleet");

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
    }

    @Autowired MockMvc mvc;
    @Autowired VehicleRepository vehicles;
    @Autowired EmployeeRepository employees;
    @Autowired MaintenanceRepository maintenance;

    // ---- schema and seed ----

    @Test
    @DisplayName("Flyway builds the schema and loads the demo fleet")
    void migrationsRun() {
        assertThat(vehicles.countByStatus(RecordStatus.ACTIVE)).isGreaterThan(0);
        assertThat(employees.countByStatus(RecordStatus.ACTIVE)).isGreaterThan(0);
        assertThat(employees.findByEmployeeNumberIgnoreCase("EMP001")).isPresent();
    }

    @Test
    @DisplayName("seeded passwords are BCrypt hashes, not the legacy unsalted MD5")
    void passwordsAreHashed() {
        String hash = employees.findByEmployeeNumberIgnoreCase("EMP001").orElseThrow().getPasswordHash();
        assertThat(hash).startsWith("$2a$");
        assertThat(hash).doesNotContain("admin12345");
    }

    @Test
    @DisplayName("the seed spans twelve months so the dashboard trend has data")
    void seedCoversAYearOfSpend() {
        assertThat(maintenance.monthlySpendSince(LocalDate.now().minusMonths(11).withDayOfMonth(1)))
                .hasSizeGreaterThan(6);
    }

    // ---- security ----

    @Test
    @DisplayName("an anonymous visitor is sent to the sign-in page")
    void anonymousIsRedirected() throws Exception {
        mvc.perform(get("/vehicles"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @DisplayName("the sign-in page itself is public")
    void loginIsPublic() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("a driver cannot reach the employee register or settings")
    void driverIsKeptOut() throws Exception {
        mvc.perform(get("/employees").with(user("EMP004").roles("DRIVER")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/settings").with(user("EMP004").roles("DRIVER")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("an administrator reaches the dashboard and its pages")
    void adminSeesEverything() throws Exception {
        mvc.perform(get("/").with(user("EMP001").roles("SUPER_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Renewals due")));
        mvc.perform(get("/employees").with(user("EMP001").roles("SUPER_ADMIN")))
                .andExpect(status().isOk());
    }

    // ---- write path ----

    @Test
    @DisplayName("a vehicle can be created through the form and is then searchable")
    void createsAVehicle() throws Exception {
        mvc.perform(post("/vehicles/save").with(user("EMP001").roles("SUPER_ADMIN")).with(csrf())
                        .param("registrationNumber", "WP IT-4242")
                        .param("make", "Scania")
                        .param("model", "K360")
                        .param("odometerKm", "0")
                        .param("active", "true"))
                .andExpect(status().is3xxRedirection());

        Vehicle saved = vehicles.findByRegistrationNumberIgnoreCase("WP IT-4242").orElseThrow();
        assertThat(saved.getMake()).isEqualTo("Scania");
        assertThat(saved.getStatus()).isEqualTo(RecordStatus.ACTIVE);
        // The audit columns are populated by Spring Data, not by the controller.
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getCreatedBy()).isEqualTo("EMP001");
    }

    @Test
    @DisplayName("a duplicate registration number is rejected and re-renders the form")
    void refusesDuplicateRegistration() throws Exception {
        Vehicle existing = vehicles.findAll().get(0);
        mvc.perform(post("/vehicles/save").with(user("EMP001").roles("SUPER_ADMIN")).with(csrf())
                        .param("registrationNumber", existing.getRegistrationNumber())
                        .param("odometerKm", "0")
                        .param("active", "true"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("already registered")));
    }

    @Test
    @DisplayName("deleting a vehicle keeps the row and flips its status")
    void deleteIsSoft() throws Exception {
        mvc.perform(post("/vehicles/save").with(user("EMP001").roles("SUPER_ADMIN")).with(csrf())
                .param("registrationNumber", "WP IT-9001").param("odometerKm", "0").param("active", "true"));
        Long id = vehicles.findByRegistrationNumberIgnoreCase("WP IT-9001").orElseThrow().getId();

        mvc.perform(post("/vehicles/{id}/delete", id).with(user("EMP001").roles("SUPER_ADMIN")).with(csrf()))
                .andExpect(status().is3xxRedirection());

        assertThat(vehicles.findById(id)).isPresent()
                .get().extracting(Vehicle::getStatus).isEqualTo(RecordStatus.DELETED);
    }

    // ---- reports and API ----

    @Test
    @DisplayName("the spend report downloads as a PDF")
    void exportsPdf() throws Exception {
        byte[] pdf = mvc.perform(get("/reports/spend.pdf").with(user("EMP001").roles("SUPER_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 5)).startsWith("%PDF-");
    }

    @Test
    @DisplayName("the mobile API answers ping without credentials and /me with them")
    void mobileApi() throws Exception {
        mvc.perform(get("/api/v1/ping"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));

        mvc.perform(get("/api/v1/me")).andExpect(status().isUnauthorized());

        mvc.perform(get("/api/v1/me").with(httpBasic("EMP004", "driver12345")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employeeNumber").value("EMP004"));
    }

    @Test
    @DisplayName("a GPS fix posted by a driver is stored and echoed back")
    void acceptsGpsFix() throws Exception {
        mvc.perform(post("/api/v1/gps").with(httpBasic("EMP004", "driver12345"))
                        .contentType("application/json")
                        .content("{\"vehicleId\":1,\"latitude\":6.9271,\"longitude\":79.8612,\"speedKph\":40}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber());
    }

    @Test
    @DisplayName("an out-of-range coordinate is rejected with a readable message")
    void rejectsBadCoordinates() throws Exception {
        mvc.perform(post("/api/v1/gps").with(httpBasic("EMP004", "driver12345"))
                        .contentType("application/json")
                        .content("{\"vehicleId\":1,\"latitude\":120,\"longitude\":79.8}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("latitude")));
    }
}
