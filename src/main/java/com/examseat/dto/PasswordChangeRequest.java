package com.examseat.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class PasswordChangeRequest {
    @NotBlank(message = "Username cannot be empty")
    private String username;

    private String newUsername;

    @NotBlank(message = "Current password cannot be empty")
    private String currentPass;

    @NotBlank(message = "New password cannot be empty")
    private String newPass;
}
