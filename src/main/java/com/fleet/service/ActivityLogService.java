package com.fleet.service;

import com.fleet.domain.ActivityLog;
import com.fleet.repository.ActivityLogRepository;
import com.fleet.support.CurrentUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Writes the audit trail. Replaces the legacy {@code tbl_activity_logger}, which was never populated. */
@Service
public class ActivityLogService {

    private final ActivityLogRepository repository;

    public ActivityLogService(ActivityLogRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void record(String action, String entityType, Long entityId, String detail) {
        ActivityLog log = new ActivityLog();
        log.setUsername(CurrentUser.username());
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDetail(detail == null || detail.length() <= 500 ? detail : detail.substring(0, 500));
        repository.save(log);
    }

    @Transactional(readOnly = true)
    public Page<ActivityLog> recent(Pageable pageable) {
        return repository.findAllByOrderByCreatedAtDesc(pageable);
    }
}
