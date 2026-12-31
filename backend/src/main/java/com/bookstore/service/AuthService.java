package com.bookstore.service;

import com.bookstore.domain.User;
import com.bookstore.dto.Dtos.LoginRequest;
import com.bookstore.dto.Dtos.RegisterRequest;
import com.bookstore.repo.UserRepository;
import com.bookstore.web.ApiException;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    /** New customers start with some gift points so the redemption flow can be tried straight away. */
    public static final int WELCOME_POINTS = 100;

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String dummyHash;

    public AuthService(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
        // Compared against when the email is unknown, so response time does not reveal which emails exist.
        this.dummyHash = encoder.encode("not-a-real-password");
    }

    @Transactional
    public User register(RegisterRequest req) {
        String email = normalize(req.email());
        if (users.existsByEmail(email)) {
            throw ApiException.conflict("An account with this email already exists");
        }
        try {
            return users.saveAndFlush(
                    new User(email, encoder.encode(req.password()), req.fullName().trim(), WELCOME_POINTS));
        } catch (DataIntegrityViolationException e) {
            throw ApiException.conflict("An account with this email already exists");
        }
    }

    @Transactional(readOnly = true)
    public User login(LoginRequest req) {
        User user = users.findByEmail(normalize(req.email())).orElse(null);
        boolean ok = encoder.matches(req.password(), user != null ? user.getPasswordHash() : dummyHash);
        if (user == null || !ok) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        return user;
    }

    @Transactional(readOnly = true)
    public User get(Long userId) {
        return users.findById(userId).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Not signed in"));
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
