package com.example.user.Dto;

import com.example.user.Model.Role;
import lombok.Data;

@Data
public class UserRegisterDto {
    private String name;
    private String email;
    private String password;
    private Role role;
    
    // Optional driver details
    private String licenseNumber;
    private String kycDocumentUrl;
}
