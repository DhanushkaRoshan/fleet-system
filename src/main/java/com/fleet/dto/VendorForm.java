package com.fleet.dto;

import com.fleet.domain.Vendor;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class VendorForm {

    private Long id;

    @NotBlank(message = "Name is required")
    @Size(max = 120)
    private String name;

    @Size(max = 255)
    private String address;

    @Email(message = "Enter a valid email address")
    @Size(max = 120)
    private String email;

    @Size(max = 32)
    private String telephone;

    @Size(max = 32)
    private String hotline;

    @Size(max = 32)
    private String fax;

    @Size(max = 120)
    private String website;

    @Size(max = 500)
    private String comment;

    private boolean active = true;

    public boolean isNew() {
        return id == null;
    }

    public static VendorForm from(Vendor v) {
        VendorForm f = new VendorForm();
        f.setId(v.getId());
        f.setName(v.getName());
        f.setAddress(v.getAddress());
        f.setEmail(v.getEmail());
        f.setTelephone(v.getTelephone());
        f.setHotline(v.getHotline());
        f.setFax(v.getFax());
        f.setWebsite(v.getWebsite());
        f.setComment(v.getComment());
        f.setActive(v.getStatus() == com.fleet.domain.RecordStatus.ACTIVE);
        return f;
    }
}
