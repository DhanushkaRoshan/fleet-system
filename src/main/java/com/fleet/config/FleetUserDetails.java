package com.fleet.config;

import com.fleet.domain.Employee;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * Authenticated principal. Carries the employee id and display name so views and
 * services do not have to re-query the employee on every request.
 */
public class FleetUserDetails implements UserDetails {

    private final Long employeeId;
    private final String username;
    private final String displayName;
    private final String passwordHash;
    private final boolean enabled;
    private final List<GrantedAuthority> authorities;

    public FleetUserDetails(Employee employee) {
        this.employeeId = employee.getId();
        this.username = employee.getEmployeeNumber();
        this.displayName = employee.getName();
        this.passwordHash = employee.getPasswordHash();
        this.enabled = employee.getStatus() == com.fleet.domain.RecordStatus.ACTIVE;
        this.authorities = List.of(new SimpleGrantedAuthority(employee.getRole().authority()));
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }
}
