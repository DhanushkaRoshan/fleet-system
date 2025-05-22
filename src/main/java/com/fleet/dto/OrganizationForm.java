package com.fleet.dto;

import com.fleet.domain.Organization;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class OrganizationForm {

    private Long id;

    @NotBlank(message = "Code is required")
    @Size(max = 32)
    private String code;

    @NotBlank(message = "Name is required")
    @Size(max = 150)
    private String name;

    @Size(max = 255)
    private String address;

    @Email(message = "Enter a valid email address")
    @Size(max = 120)
    private String email;

    @Size(max = 32)
    private String telephone;

    @Size(max = 32)
    private String telephone2;

    @Size(max = 32)
    private String fax;

    @Size(max = 120)
    private String website;

    @Size(max = 500)
    private String comment;

    public static OrganizationForm from(Organization o) {
        OrganizationForm f = new OrganizationForm();
        f.setId(o.getId());
        f.setCode(o.getCode());
        f.setName(o.getName());
        f.setAddress(o.getAddress());
        f.setEmail(o.getEmail());
        f.setTelephone(o.getTelephone());
        f.setTelephone2(o.getTelephone2());
        f.setFax(o.getFax());
        f.setWebsite(o.getWebsite());
        f.setComment(o.getComment());
        return f;
    }
}
