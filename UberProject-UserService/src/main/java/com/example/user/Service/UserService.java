package com.example.user.Service;

import com.example.user.Dto.UserLoginDto;
import com.example.user.Dto.UserRegisterDto;
import com.example.user.Dto.UserResponseDto;
import com.example.user.Model.KycStatus;
import com.example.user.Model.Role;
import com.example.user.Model.User;
import com.example.user.Repository.UserRepository;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UserResponseDto register(UserRegisterDto registerDto) {
        if (userRepository.findByEmail(registerDto.getEmail()).isPresent()) {
            throw new RuntimeException("Email already exists");
        }

        User user = User.builder()
                .name(registerDto.getName())
                .email(registerDto.getEmail())
                .password(hashPassword(registerDto.getPassword()))
                .role(registerDto.getRole())
                .licenseNumber(registerDto.getLicenseNumber())
                .kycDocumentUrl(registerDto.getKycDocumentUrl())
                .build();

        User savedUser = userRepository.save(user);
        return mapToResponse(savedUser);
    }

    public String login(UserLoginDto loginDto) {
        User user = userRepository.findByEmail(loginDto.getEmail())
                .orElseThrow(() -> new RuntimeException("Invalid credentials"));

        if (!user.getPassword().equals(hashPassword(loginDto.getPassword()))) {
            throw new RuntimeException("Invalid credentials");
        }

        // Return a mock JWT or simple token for now
        return "mock-jwt-token-for-user-" + user.getId();
    }

    public UserResponseDto updateKyc(Long driverId, KycStatus status) {
        User user = userRepository.findById(driverId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (user.getRole() != Role.DRIVER) {
            throw new RuntimeException("User is not a driver");
        }

        user.setKycStatus(status);
        User updatedUser = userRepository.save(user);
        return mapToResponse(updatedUser);
    }

    public UserResponseDto getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return mapToResponse(user);
    }

    private UserResponseDto mapToResponse(User user) {
        return UserResponseDto.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole())
                .licenseNumber(user.getLicenseNumber())
                .kycStatus(user.getKycStatus())
                .kycDocumentUrl(user.getKycDocumentUrl())
                .createdAt(user.getCreatedAt())
                .build();
    }

    private String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encodedHash = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder(2 * encodedHash.length);
            for (byte b : encodedHash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Error hashing password", e);
        }
    }
}
