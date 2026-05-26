package com.example.user.Dto;

import com.example.user.Model.KycStatus;
import com.example.user.Model.Role;
import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class UserResponseDto {
    private Long id;
    private String name;
    private String email;
    private Role role;
    private String licenseNumber;
    private KycStatus kycStatus;
    private String kycDocumentUrl;
    private LocalDateTime createdAt;
}
