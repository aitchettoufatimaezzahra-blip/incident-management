package com.incidents.user.service;

import com.incidents.user.dto.UserDto;
import com.incidents.user.entity.User;
import com.incidents.user.exception.ResourceNotFoundException;
import com.incidents.user.exception.UserAlreadyExistsException;
import com.incidents.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class UserService {

    private final UserRepository userRepository;

    public UserDto.Response createUser(UserDto.Request request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new UserAlreadyExistsException("Username déjà utilisé: " + request.getUsername());
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new UserAlreadyExistsException("Email déjà utilisé: " + request.getEmail());
        }

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .role(request.getRole())
                .department(request.getDepartment())
                .phone(request.getPhone())
                .keycloakId(request.getKeycloakId())
                .build();

        User saved = userRepository.save(user);
        log.info("Utilisateur créé: {}", saved.getUsername());
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public UserDto.Response getUserById(UUID id) {
        return toResponse(findById(id));
    }

    @Transactional(readOnly = true)
    public UserDto.Response getUserByUsername(String username) {
        return toResponse(userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé: " + username)));
    }

    @Transactional(readOnly = true)
    public UserDto.Response getUserByKeycloakId(String keycloakId) {
        return toResponse(userRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur Keycloak non trouvé: " + keycloakId)));
    }

    @Transactional(readOnly = true)
    public List<UserDto.Response> getAllUsers() {
        return userRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<UserDto.Response> getActiveUsers() {
        return userRepository.findByActiveTrue().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<UserDto.Response> getUsersByRole(User.UserRole role) {
        return userRepository.findActiveUsersByRole(role).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public UserDto.Response updateUser(UUID id, UserDto.UpdateRequest request) {
        User user = findById(id);

        if (request.getFirstName() != null) user.setFirstName(request.getFirstName());
        if (request.getLastName() != null) user.setLastName(request.getLastName());
        if (request.getDepartment() != null) user.setDepartment(request.getDepartment());
        if (request.getPhone() != null) user.setPhone(request.getPhone());
        if (request.getRole() != null) user.setRole(request.getRole());
        if (request.getActive() != null) user.setActive(request.getActive());

        User updated = userRepository.save(user);
        log.info("Utilisateur mis à jour: {}", updated.getUsername());
        return toResponse(updated);
    }

    public void deleteUser(UUID id) {
        User user = findById(id);
        user.setActive(false);
        userRepository.save(user);
        log.info("Utilisateur désactivé: {}", user.getUsername());
    }

    private User findById(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé avec id: " + id));
    }

    private UserDto.Response toResponse(User user) {
        return UserDto.Response.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .role(user.getRole())
                .department(user.getDepartment())
                .phone(user.getPhone())
                .active(user.isActive())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }
}
