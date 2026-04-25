package com.incidents.user.dto;

import com.incidents.user.entity.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

public class UserDto {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Request {
        @NotBlank(message = "Le nom d'utilisateur est obligatoire")
        private String username;

        @Email(message = "Format email invalide")
        @NotBlank(message = "L'email est obligatoire")
        private String email;

        @NotBlank(message = "Le prénom est obligatoire")
        private String firstName;

        @NotBlank(message = "Le nom est obligatoire")
        private String lastName;

        @NotNull(message = "Le rôle est obligatoire")
        private User.UserRole role;

        @NotBlank(message = "Le département est obligatoire")
        private String department;

        private String phone;
        private String keycloakId;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Response {
        private UUID id;
        private String username;
        private String email;
        private String firstName;
        private String lastName;
        private User.UserRole role;
        private String department;
        private String phone;
        private boolean active;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateRequest {
        private String firstName;
        private String lastName;
        private String department;
        private String phone;
        private User.UserRole role;
        private Boolean active;
    }
}
