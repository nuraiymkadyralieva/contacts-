package com.example.corpcontactharvester.service;

import com.example.corpcontactharvester.model.RoleType;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Optional;

@Service
public class RoleMatcherService {

    public Optional<RoleType> match(String title) {
        if (title == null || title.isBlank()) {
            return Optional.empty();
        }
        String normalized = title.toLowerCase(Locale.ROOT);
        for (RoleType roleType : RoleType.values()) {
            for (String synonym : roleType.getSynonyms()) {
                if (normalized.contains(synonym.toLowerCase(Locale.ROOT))) {
                    return Optional.of(roleType);
                }
            }
        }
        return Optional.empty();
    }
}
