package com.fleet.service;

import com.fleet.domain.Accessory;
import com.fleet.domain.AccessoryPriceHistory;
import com.fleet.domain.RecordStatus;
import com.fleet.dto.AccessoryForm;
import com.fleet.repository.AccessoryPriceHistoryRepository;
import com.fleet.repository.AccessoryRepository;
import com.fleet.repository.BrandRepository;
import com.fleet.repository.CategoryRepository;
import com.fleet.repository.VendorRepository;
import com.fleet.support.BusinessRuleException;
import com.fleet.support.NotFoundException;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AccessoryService {

    private final AccessoryRepository accessories;
    private final AccessoryPriceHistoryRepository priceHistory;
    private final BrandRepository brands;
    private final CategoryRepository categories;
    private final VendorRepository vendors;
    private final ActivityLogService activity;

    public AccessoryService(AccessoryRepository accessories,
                            AccessoryPriceHistoryRepository priceHistory,
                            BrandRepository brands,
                            CategoryRepository categories,
                            VendorRepository vendors,
                            ActivityLogService activity) {
        this.accessories = accessories;
        this.priceHistory = priceHistory;
        this.brands = brands;
        this.categories = categories;
        this.vendors = vendors;
        this.activity = activity;
    }

    public Page<Accessory> search(String query, Pageable pageable) {
        return accessories.search(query, pageable);
    }

    public Accessory get(Long id) {
        return accessories.findById(id).orElseThrow(() -> new NotFoundException("Accessory", id));
    }

    public Accessory getWithVendors(Long id) {
        return accessories.findByIdWithVendors(id).orElseThrow(() -> new NotFoundException("Accessory", id));
    }

    public List<Accessory> activeAccessories() {
        return accessories.findByStatusOrderByNameAsc(RecordStatus.ACTIVE);
    }

    public List<AccessoryPriceHistory> priceHistory(Long accessoryId) {
        return priceHistory.findByAccessoryIdOrderByEffectiveFromDesc(accessoryId);
    }

    @Transactional
    public Accessory save(AccessoryForm form) {
        boolean clash = form.isNew()
                ? accessories.existsByNameIgnoreCase(form.getName())
                : accessories.existsByNameIgnoreCaseAndIdNot(form.getName(), form.getId());
        if (clash) {
            throw new BusinessRuleException("name", "An accessory called \"" + form.getName() + "\" already exists");
        }

        Accessory accessory = form.isNew() ? new Accessory() : getWithVendors(form.getId());
        boolean priceChanged = form.isNew()
                || accessory.getUnitPrice() == null
                || accessory.getUnitPrice().compareTo(form.getUnitPrice()) != 0;

        accessory.setName(form.getName().trim());
        accessory.setBrand(form.getBrandId() == null ? null
                : brands.findById(form.getBrandId())
                        .orElseThrow(() -> new NotFoundException("Brand", form.getBrandId())));
        accessory.setCategory(form.getCategoryId() == null ? null
                : categories.findById(form.getCategoryId())
                        .orElseThrow(() -> new NotFoundException("Category", form.getCategoryId())));
        accessory.setUnits(form.getUnits());
        accessory.setUnitPrice(form.getUnitPrice());
        accessory.setDiscount(form.getDiscount());
        accessory.setComment(form.getComment());
        accessory.setStatus(form.isActive() ? RecordStatus.ACTIVE : RecordStatus.INACTIVE);
        accessory.setVendors(form.getVendorIds() == null || form.getVendorIds().isEmpty()
                ? new LinkedHashSet<>()
                : new LinkedHashSet<>(vendors.findAllById(form.getVendorIds())));

        Accessory saved = accessories.save(accessory);

        if (priceChanged) {
            AccessoryPriceHistory history = new AccessoryPriceHistory();
            history.setAccessory(saved);
            history.setUnitPrice(saved.getUnitPrice());
            history.setEffectiveFrom(form.getEffectiveFrom() == null ? LocalDate.now() : form.getEffectiveFrom());
            priceHistory.save(history);
        }

        activity.record(form.isNew() ? "CREATE" : "UPDATE", "Accessory", saved.getId(), saved.getName());
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        Accessory accessory = get(id);
        accessory.setStatus(RecordStatus.DELETED);
        activity.record("DELETE", "Accessory", id, accessory.getName());
    }
}
