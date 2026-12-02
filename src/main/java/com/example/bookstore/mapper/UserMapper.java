package com.example.bookstore.mapper;

import com.example.bookstore.config.MapperConfig;
import com.example.bookstore.dto.user.UserProfileDto;
import com.example.bookstore.dto.user.UserRegistrationRequestDto;
import com.example.bookstore.dto.user.UserResponseDto;
import com.example.bookstore.model.User;
import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;
import org.mapstruct.Mapper;

@Mapper(config = MapperConfig.class)
public interface UserMapper {
    UserResponseDto toDto(User user);

    User toModel(UserRegistrationRequestDto requestDto);

    default UserProfileDto toProfileDto(User user) {
        if (user == null) {
            return null;
        }
        Set<String> roles = user.getRoles() == null ? Collections.emptySet()
                : user.getRoles().stream()
                .map(role -> role.getRole().name())
                .collect(Collectors.toSet());
        return new UserProfileDto(
                user.getId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getPhone(),
                user.getShippingAddress(),
                roles,
                user.getAuthProvider() != null ? user.getAuthProvider().name() : "LOCAL"
        );
    }
}
