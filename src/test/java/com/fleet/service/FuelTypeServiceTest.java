package com.fleet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fleet.domain.FuelPriceHistory;
import com.fleet.domain.FuelType;
import com.fleet.domain.RecordStatus;
import com.fleet.dto.FuelTypeForm;
import com.fleet.repository.FuelPriceHistoryRepository;
import com.fleet.repository.FuelTypeRepository;
import com.fleet.support.BusinessRuleException;
import com.fleet.support.NotFoundException;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FuelTypeServiceTest {

    @Mock FuelTypeRepository fuelTypes;
    @Mock FuelPriceHistoryRepository priceHistory;
    @Mock ActivityLogService activity;

    @InjectMocks FuelTypeService service;

    private static FuelTypeForm newForm() {
        FuelTypeForm f = new FuelTypeForm();
        f.setName("Diesel");
        f.setUnitPrice(new BigDecimal("350.00"));
        f.setActive(true);
        return f;
    }

    @Test
    @DisplayName("a duplicate fuel type name is refused on create")
    void rejectsDuplicateName() {
        when(fuelTypes.existsByNameIgnoreCase("Diesel")).thenReturn(true);

        assertThatThrownBy(() -> service.save(newForm()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already exists");

        verify(fuelTypes, never()).save(any());
    }

    @Test
    @DisplayName("a duplicate fuel type name on edit is refused when it belongs to another type")
    void rejectsDuplicateNameOnEdit() {
        FuelTypeForm f = newForm();
        f.setId(2L);
        when(fuelTypes.existsByNameIgnoreCaseAndIdNot("Diesel", 2L)).thenReturn(true);

        assertThatThrownBy(() -> service.save(f))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    @DisplayName("creating a new fuel type records price history")
    void recordsPriceHistoryOnCreate() {
        when(fuelTypes.save(any(FuelType.class))).thenAnswer(i -> i.getArgument(0));

        service.save(newForm());

        verify(priceHistory).save(any(FuelPriceHistory.class));
    }

    @Test
    @DisplayName("an unchanged price on edit does not create a price history entry")
    void skipsPriceHistoryWhenUnchanged() {
        FuelType existing = new FuelType();
        existing.setId(2L);
        existing.setUnitPrice(new BigDecimal("350.00"));
        when(fuelTypes.findById(2L)).thenReturn(Optional.of(existing));
        when(fuelTypes.save(any(FuelType.class))).thenAnswer(i -> i.getArgument(0));

        FuelTypeForm f = newForm();
        f.setId(2L);
        f.setUnitPrice(new BigDecimal("350.00"));

        service.save(f);

        verify(priceHistory, never()).save(any());
    }

    @Test
    @DisplayName("a price change on edit records a new price history entry")
    void recordsPriceHistoryOnPriceChange() {
        FuelType existing = new FuelType();
        existing.setId(2L);
        existing.setUnitPrice(new BigDecimal("350.00"));
        when(fuelTypes.findById(2L)).thenReturn(Optional.of(existing));
        when(fuelTypes.save(any(FuelType.class))).thenAnswer(i -> i.getArgument(0));

        FuelTypeForm f = newForm();
        f.setId(2L);
        f.setUnitPrice(new BigDecimal("375.00"));

        service.save(f);

        verify(priceHistory).save(any(FuelPriceHistory.class));
    }

    @Test
    @DisplayName("fuel type name is trimmed before saving")
    void trimsName() {
        FuelTypeForm f = newForm();
        f.setName("  Diesel  ");
        when(fuelTypes.save(any(FuelType.class))).thenAnswer(i -> i.getArgument(0));

        FuelType saved = service.save(f);

        assertThat(saved.getName()).isEqualTo("Diesel");
    }

    @Test
    @DisplayName("deleting a fuel type is a soft delete")
    void deleteIsSoft() {
        FuelType ft = new FuelType();
        ft.setId(1L);
        ft.setName("Petrol");
        when(fuelTypes.findById(1L)).thenReturn(Optional.of(ft));

        service.delete(1L);

        assertThat(ft.getStatus()).isEqualTo(RecordStatus.DELETED);
        verify(fuelTypes, never()).delete(any());
    }

    @Test
    @DisplayName("getting a non-existent fuel type throws NotFoundException")
    void throwsOnMissing() {
        when(fuelTypes.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(99L))
                .isInstanceOf(NotFoundException.class);
    }
}
