package com.fleet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import java.math.BigDecimal;
import java.util.LinkedHashSet;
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
class AccessoryServiceTest {

    @Mock AccessoryRepository accessories;
    @Mock AccessoryPriceHistoryRepository priceHistory;
    @Mock BrandRepository brands;
    @Mock CategoryRepository categories;
    @Mock VendorRepository vendors;
    @Mock ActivityLogService activity;

    @InjectMocks AccessoryService service;

    private static AccessoryForm newForm() {
        AccessoryForm f = new AccessoryForm();
        f.setName("Michelin Tyre 215/65R16");
        f.setUnitPrice(new BigDecimal("28500"));
        f.setDiscount(BigDecimal.ZERO);
        f.setActive(true);
        return f;
    }

    @Test
    @DisplayName("a duplicate accessory name is refused on create")
    void rejectsDuplicateName() {
        when(accessories.existsByNameIgnoreCase("Michelin Tyre 215/65R16")).thenReturn(true);

        assertThatThrownBy(() -> service.save(newForm()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already exists");

        verify(accessories, never()).save(any());
    }

    @Test
    @DisplayName("a duplicate accessory name on edit is refused when it belongs to another accessory")
    void rejectsDuplicateNameOnEdit() {
        AccessoryForm f = newForm();
        f.setId(5L);
        when(accessories.existsByNameIgnoreCaseAndIdNot("Michelin Tyre 215/65R16", 5L)).thenReturn(true);

        assertThatThrownBy(() -> service.save(f))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    @DisplayName("a price change on create records price history")
    void recordsPriceHistoryOnCreate() {
        when(accessories.save(any(Accessory.class))).thenAnswer(i -> i.getArgument(0));

        service.save(newForm());

        verify(priceHistory).save(any(AccessoryPriceHistory.class));
    }

    @Test
    @DisplayName("an unchanged price on edit does not create a price history entry")
    void skipsPriceHistoryWhenUnchanged() {
        Accessory existing = new Accessory();
        existing.setId(5L);
        existing.setUnitPrice(new BigDecimal("28500"));
        existing.setVendors(new LinkedHashSet<>());
        when(accessories.findByIdWithVendors(5L)).thenReturn(Optional.of(existing));
        when(accessories.save(any(Accessory.class))).thenAnswer(i -> i.getArgument(0));

        AccessoryForm f = newForm();
        f.setId(5L);
        f.setUnitPrice(new BigDecimal("28500"));

        service.save(f);

        verify(priceHistory, never()).save(any());
    }

    @Test
    @DisplayName("a price change on edit records a new price history entry")
    void recordsPriceHistoryOnPriceChange() {
        Accessory existing = new Accessory();
        existing.setId(5L);
        existing.setUnitPrice(new BigDecimal("28500"));
        existing.setVendors(new LinkedHashSet<>());
        when(accessories.findByIdWithVendors(5L)).thenReturn(Optional.of(existing));
        when(accessories.save(any(Accessory.class))).thenAnswer(i -> i.getArgument(0));

        AccessoryForm f = newForm();
        f.setId(5L);
        f.setUnitPrice(new BigDecimal("30000"));

        service.save(f);

        verify(priceHistory).save(any(AccessoryPriceHistory.class));
    }

    @Test
    @DisplayName("deleting an accessory is a soft delete")
    void deleteIsSoft() {
        Accessory a = new Accessory();
        a.setId(1L);
        a.setName("Test Accessory");
        when(accessories.findById(1L)).thenReturn(Optional.of(a));

        service.delete(1L);

        assertThat(a.getStatus()).isEqualTo(RecordStatus.DELETED);
        verify(accessories, never()).delete(any());
    }

    @Test
    @DisplayName("getting a non-existent accessory throws NotFoundException")
    void throwsOnMissing() {
        when(accessories.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(99L))
                .isInstanceOf(NotFoundException.class);
    }
}
