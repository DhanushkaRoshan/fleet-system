package com.fleet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ResetPasswordForm {

    @NotBlank
    private String token;

    @NotBlank(message = "Enter a new password")
    @Size(min = 8, max = 72, message = "Password must be at least 8 characters")
    private String newPassword;

    @NotBlank(message = "Confirm the new password")
    private String confirmPassword;

    public boolean passwordsMatch() {
        return newPassword != null && newPassword.equals(confirmPassword);
    }
}
