package com.example.bookstore.dto.user;

import java.util.Set;

public record UserAuthMethodsDto(Set<String> providers, boolean hasPassword) {
}
