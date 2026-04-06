package com.finance.dashboard.dto.request;

import com.finance.dashboard.entity.Role;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Partial update DTO — all fields are optional.
 * Only non-null fields will be applied by the service layer.
 */
@Data
public class UpdateUserRequest {

    @Size(min = 2, max = 100)
    private String fullName;

    private Role role;

    private Boolean active;

    @Pattern(regexp = "^[+]?[0-9]{7,15}$", message = "Invalid phone number")
    private String phone;

    @Size(max = 100)
    private String department;
}
