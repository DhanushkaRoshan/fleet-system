package com.fleet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class LookupForm {

    private Long id;

    @NotBlank(message = "Name is required")
    @Size(max = 80)
    private String name;

    @Size(max = 255)
    private String description;

    private boolean active = true;

    public boolean isNew() {
        return id == null;
    }
}
