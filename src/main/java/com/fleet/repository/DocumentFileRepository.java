package com.fleet.repository;

import com.fleet.domain.DocumentFile;
import com.fleet.domain.DocumentOwnerType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentFileRepository extends JpaRepository<DocumentFile, Long> {
    List<DocumentFile> findByOwnerTypeAndOwnerIdOrderByCreatedAtDesc(DocumentOwnerType ownerType, Long ownerId);
}
