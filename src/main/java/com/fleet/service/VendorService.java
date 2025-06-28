package com.fleet.service;

import com.fleet.domain.RecordStatus;
import com.fleet.domain.Vendor;
import com.fleet.dto.VendorForm;
import com.fleet.repository.VendorRepository;
import com.fleet.support.BusinessRuleException;
import com.fleet.support.NotFoundException;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class VendorService {

    private final VendorRepository vendors;
    private final ActivityLogService activity;

    public VendorService(VendorRepository vendors, ActivityLogService activity) {
        this.vendors = vendors;
        this.activity = activity;
    }

    public Page<Vendor> search(String query, Pageable pageable) {
        return vendors.search(query, pageable);
    }

    public Vendor get(Long id) {
        return vendors.findById(id).orElseThrow(() -> new NotFoundException("Vendor", id));
    }

    public List<Vendor> activeVendors() {
        return vendors.findByStatusOrderByNameAsc(RecordStatus.ACTIVE);
    }

    @Transactional
    public Vendor save(VendorForm form) {
        boolean clash = form.isNew()
                ? vendors.existsByNameIgnoreCase(form.getName())
                : vendors.existsByNameIgnoreCaseAndIdNot(form.getName(), form.getId());
        if (clash) {
            throw new BusinessRuleException("name", "A vendor called \"" + form.getName() + "\" already exists");
        }
        Vendor vendor = form.isNew() ? new Vendor() : get(form.getId());
        vendor.setName(form.getName().trim());
        vendor.setAddress(form.getAddress());
        vendor.setEmail(form.getEmail() == null || form.getEmail().isBlank() ? null : form.getEmail().trim());
        vendor.setTelephone(form.getTelephone());
        vendor.setHotline(form.getHotline());
        vendor.setFax(form.getFax());
        vendor.setWebsite(form.getWebsite());
        vendor.setComment(form.getComment());
        vendor.setStatus(form.isActive() ? RecordStatus.ACTIVE : RecordStatus.INACTIVE);
        Vendor saved = vendors.save(vendor);
        activity.record(form.isNew() ? "CREATE" : "UPDATE", "Vendor", saved.getId(), saved.getName());
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        Vendor vendor = get(id);
        vendor.setStatus(RecordStatus.DELETED);
        activity.record("DELETE", "Vendor", id, vendor.getName());
    }
}
