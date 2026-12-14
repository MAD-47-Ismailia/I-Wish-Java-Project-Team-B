package iwish.server.features.auth.application;

import iwish.server.features.auth.data.UserRepository;
import java.util.Objects;
import java.util.Optional;

public final class AdminSeeder {

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;

    public AdminSeeder(UserRepository userRepository, PasswordHasher passwordHasher) {
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository");
        this.passwordHasher = Objects.requireNonNull(passwordHasher, "passwordHasher");
    }

    /** Creates the admin if missing; keeps the DB password in sync with admin.properties. */
    public void ensureAdmin(String fullName, String email, String rawPassword) {
        Optional<UserRepository.StoredUser> found = userRepository.findByEmail(email);
        if (found.isEmpty()) {
            if (userRepository.existsByEmail(email)) {
                throw new IllegalStateException(
                        "The admin email " + email + " belongs to a disabled account. Use another admin.email.");
            }
            userRepository.insertAdmin(fullName, email, passwordHasher.hash(rawPassword));
            return;
        }
        UserRepository.StoredUser stored = found.get();
        if (!stored.isAdmin()) {
            throw new IllegalStateException(
                    "The email " + email + " already belongs to a normal user. Use another admin.email.");
        }
        if (!passwordHasher.verify(rawPassword, stored.passwordHash())) {
            userRepository.updatePasswordHash(email, passwordHasher.hash(rawPassword));
        }
    }
}