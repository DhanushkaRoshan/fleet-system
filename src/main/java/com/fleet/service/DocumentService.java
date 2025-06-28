package com.fleet.service;

import com.fleet.domain.DocumentFile;
import com.fleet.domain.DocumentOwnerType;
import com.fleet.repository.DocumentFileRepository;
import com.fleet.support.BusinessRuleException;
import com.fleet.support.NotFoundException;
import java.io.IOException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/** Vehicle and employee file attachments, stored in the database as BLOBs. */
@Service
@Transactional(readOnly = true)
public class DocumentService {

    private static final long MAX_BYTES = 8L * 1024 * 1024;

    private final DocumentFileRepository documents;
    private final ActivityLogService activity;

    public DocumentService(DocumentFileRepository documents, ActivityLogService activity) {
        this.documents = documents;
        this.activity = activity;
    }

    public List<DocumentFile> forOwner(DocumentOwnerType type, Long ownerId) {
        return documents.findByOwnerTypeAndOwnerIdOrderByCreatedAtDesc(type, ownerId);
    }

    public DocumentFile get(Long id) {
        return documents.findById(id).orElseThrow(() -> new NotFoundException("Document", id));
    }

    @Transactional
    public DocumentFile upload(DocumentOwnerType type, Long ownerId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException("file", "Choose a file to upload");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BusinessRuleException("file", "Files must be 8 MB or smaller");
        }
        DocumentFile document = new DocumentFile();
        document.setOwnerType(type);
        document.setOwnerId(ownerId);
        document.setFileName(sanitize(file.getOriginalFilename()));
        document.setContentType(file.getContentType());
        document.setSizeBytes(file.getSize());
        try {
            document.setData(file.getBytes());
        } catch (IOException e) {
            throw new BusinessRuleException("file", "Could not read the uploaded file");
        }
        DocumentFile saved = documents.save(document);
        activity.record("UPLOAD", type.name(), ownerId, saved.getFileName());
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        DocumentFile document = get(id);
        documents.delete(document);
        activity.record("DELETE", "Document", id, document.getFileName());
    }

    /** Strips any path the browser sent so a name like {@code ../../x} cannot escape. */
    private static String sanitize(String name) {
        if (name == null || name.isBlank()) {
            return "upload";
        }
        String base = name.replace('\\', '/');
        base = base.substring(base.lastIndexOf('/') + 1);
        return base.length() > 255 ? base.substring(0, 255) : base;
    }
}
