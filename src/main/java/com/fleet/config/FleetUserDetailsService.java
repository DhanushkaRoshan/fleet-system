package com.fleet.config;

import com.fleet.domain.RecordStatus;
import com.fleet.repository.EmployeeRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Resolves a login name (the employee number) to an active employee account. */
@Service
public class FleetUserDetailsService implements UserDetailsService {

    private final EmployeeRepository employees;

    public FleetUserDetailsService(EmployeeRepository employees) {
        this.employees = employees;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return employees.findByEmployeeNumberIgnoreCaseAndStatus(username, RecordStatus.ACTIVE)
                .map(FleetUserDetails::new)
                .orElseThrow(() -> new UsernameNotFoundException("No active account for " + username));
    }
}
