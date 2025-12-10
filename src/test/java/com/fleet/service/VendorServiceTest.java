package com.fleet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fleet.domain.RecordStatus;
import com.fleet.domain.Vendor;
import com.fleet.dto.VendorForm;
import com.fleet.repository.VendorRepository;
import com.fleet.support.BusinessRuleException;
import com.fleet.support.NotFoundException;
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
class VendorServiceTest {

    @Mock VendorRepository vendors;
    @Mock ActivityLogService activity;

    @InjectMocks VendorService service;

    private static VendorForm newForm() {
        VendorForm f = new VendorForm();
        f.setName("Auto Parts Lanka");
        f.setTelephone("+94 11 234 5678");
        f.setActive(true);
        return f;
    }

    @Test
    @DisplayName("a duplicate vendor name is refused on create")
    void rejectsDuplicateName() {
        when(vendors.existsByNameIgnoreCase("Auto Parts Lanka")).thenReturn(true);

        assertThatThrownBy(() -> service.save(newForm()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already exists");

        verify(vendors, never()).save(any());
    }

    @Test
    @DisplayName("a duplicate vendor name on edit is refused when it belongs to another vendor")
    void rejectsDuplicateNameOnEdit() {
        VendorForm f = newForm();
        f.setId(3L);
        when(vendors.existsByNameIgnoreCaseAndIdNot("Auto Parts Lanka", 3L)).thenReturn(true);

        assertThatThrownBy(() -> service.save(f))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    @DisplayName("vendor name is trimmed before saving")
    void trimsName() {
        VendorForm f = newForm();
        f.setName("  Auto Parts Lanka  ");
        when(vendors.save(any(Vendor.class))).thenAnswer(i -> i.getArgument(0));

        Vendor saved = service.save(f);

        assertThat(saved.getName()).isEqualTo("Auto Parts Lanka");
    }

    @Test
    @DisplayName("blank email is stored as null, not as empty string")
    void blankEmailBecomesNull() {
        VendorForm f = newForm();
        f.setEmail("   ");
        when(vendors.save(any(Vendor.class))).thenAnswer(i -> i.getArgument(0));

        Vendor saved = service.save(f);

        assertThat(saved.getEmail()).isNull();
    }

    @Test
    @DisplayName("deleting a vendor is a soft delete")
    void deleteIsSoft() {
        Vendor v = new Vendor();
        v.setId(1L);
        v.setName("Test Vendor");
        when(vendors.findById(1L)).thenReturn(Optional.of(v));

        service.delete(1L);

        assertThat(v.getStatus()).isEqualTo(RecordStatus.DELETED);
        verify(vendors, never()).delete(any());
    }

    @Test
    @DisplayName("getting a non-existent vendor throws NotFoundException")
    void throwsOnMissing() {
        when(vendors.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(99L))
                .isInstanceOf(NotFoundException.class);
    }
}
