
package com.auth.Identra.util;

import com.auth.Identra.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class UsernameGenerator {

    private final UserRepository userRepository;

    private static final int MAX_LENGTH = 50;

    public String generateUsername(
            String firstName,
            String lastName,
            String email
    ) {

        // Extract first word and last word.
        String first = extractFirstWord(firstName);
        String last = extractLastWord(lastName);

        // Priority 1: firstname.lastname
        String nameUsername = normalize(first + "." + last);

        if (isAvailable(nameUsername)) {
            return nameUsername;
        }

        // Priority 2: Email prefix
        String emailUsername = normalize(
                email.substring(0, email.lastIndexOf("@"))
        );

        if (isAvailable(emailUsername)) {
            return emailUsername;
        }

        // Priority 3: Random suffix
        return generateUniqueUsername(
                !emailUsername.isBlank()
                        ? emailUsername
                        : nameUsername
        );
    }

    private String extractFirstWord(String value) {

        if (value == null || value.isBlank()) {
            return "";
        }

        String[] parts = value.trim().split("\\s+");

        return parts[0];
    }

    private String extractLastWord(String value) {

        if (value == null || value.isBlank()) {
            return "";
        }

        String[] parts = value.trim().split("\\s+");

        return parts[parts.length - 1];
    }

    private boolean isAvailable(String username) {

        return !username.isBlank()
                && username.length() <= MAX_LENGTH
                && !userRepository.existsByUsername(username);
    }

    private String generateUniqueUsername(String baseUsername) {

        String username;

        do {

            String suffix = UUID.randomUUID()
                    .toString()
                    .replace("-", "")
                    .substring(0, 6);

            String base = baseUsername.substring(
                    0,
                    Math.min(
                            baseUsername.length(),
                            MAX_LENGTH - 7
                    )
            );

            username = base + "." + suffix;

        } while (!isAvailable(username));

        return username;
    }

    private String normalize(String value) {

        return value.toLowerCase(Locale.ROOT)
                .trim()
                .replaceAll("[^a-z0-9]+", ".")
                .replaceAll("^\\.+|\\.+$", "");
    }
}
