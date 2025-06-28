package com.fleet.service;

import com.fleet.domain.FuelPriceHistory;
import com.fleet.domain.FuelType;
import com.fleet.domain.RecordStatus;
import com.fleet.dto.FuelTypeForm;
import com.fleet.repository.FuelPriceHistoryRepository;
import com.fleet.repository.FuelTypeRepository;
import com.fleet.support.BusinessRuleException;
import com.fleet.support.NotFoundException;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class FuelTypeService {

    private final FuelTypeRepository fuelTypes;
    private final FuelPriceHistoryRepository priceHistory;
    private final ActivityLogService activity;

    public FuelTypeService(FuelTypeRepository fuelTypes,
                           FuelPriceHistoryRepository priceHistory,
                           ActivityLogService activity) {
        this.fuelTypes = fuelTypes;
        this.priceHistory = priceHistory;
        this.activity = activity;
    }

    public Page<FuelType> search(String query, Pageable pageable) {
        return fuelTypes.search(query, pageable);
    }

    public FuelType get(Long id) {
        return fuelTypes.findById(id).orElseThrow(() -> new NotFoundException("Fuel type", id));
    }

    public List<FuelType> activeFuelTypes() {
        return fuelTypes.findByStatusOrderByNameAsc(RecordStatus.ACTIVE);
    }

    public List<FuelPriceHistory> priceHistory(Long fuelTypeId) {
        return priceHistory.findByFuelTypeIdOrderByEffectiveFromDesc(fuelTypeId);
    }

    @Transactional
    public FuelType save(FuelTypeForm form) {
        boolean clash = form.isNew()
                ? fuelTypes.existsByNameIgnoreCase(form.getName())
                : fuelTypes.existsByNameIgnoreCaseAndIdNot(form.getName(), form.getId());
        if (clash) {
            throw new BusinessRuleException("name", "A fuel type called \"" + form.getName() + "\" already exists");
        }

        FuelType fuelType = form.isNew() ? new FuelType() : get(form.getId());
        boolean priceChanged = form.isNew()
                || fuelType.getUnitPrice() == null
                || fuelType.getUnitPrice().compareTo(form.getUnitPrice()) != 0;

        fuelType.setName(form.getName().trim());
        fuelType.setDescription(form.getDescription());
        fuelType.setUnitPrice(form.getUnitPrice());
        fuelType.setStatus(form.isActive() ? RecordStatus.ACTIVE : RecordStatus.INACTIVE);
        FuelType saved = fuelTypes.save(fuelType);

        // Every price move is appended to the trail so fuel reports can be re-costed.
        if (priceChanged) {
            FuelPriceHistory history = new FuelPriceHistory();
            history.setFuelType(saved);
            history.setUnitPrice(saved.getUnitPrice());
            history.setEffectiveFrom(form.getEffectiveFrom() == null ? LocalDate.now() : form.getEffectiveFrom());
            priceHistory.save(history);
        }

        activity.record(form.isNew() ? "CREATE" : "UPDATE", "FuelType", saved.getId(), saved.getName());
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        FuelType fuelType = get(id);
        fuelType.setStatus(RecordStatus.DELETED);
        activity.record("DELETE", "FuelType", id, fuelType.getName());
    }
}
