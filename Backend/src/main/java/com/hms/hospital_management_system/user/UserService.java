package com.hms.hospital_management_system.user;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class UserService implements UserDetailsService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final MongoTemplate mongoTemplate;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            MongoTemplate mongoTemplate
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public UserDetails loadUserByUsername(String username) {

        User user = userRepository.findByUsername(
                normalizeUsername(username)
        ).orElseThrow(
                () -> new UsernameNotFoundException(
                        "Invalid credentials"
                )
        );

        return org.springframework.security.core.userdetails.User
                .withUsername(user.getUsername())
                .password(user.getPasswordHash())
                .roles(user.getRole().name())
                .disabled(!user.isEnabled())
                .build();
    }

    public User createUser(
            String username,
            String password,
            Role role
    ) {

        String normalized = normalizeUsername(username);

        if (password == null
                || password.length() < 12
                || password.getBytes(StandardCharsets.UTF_8)
                .length > 72) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid password length."
            );
        }

        // Enforce unique usernames at database level.
        mongoTemplate.indexOps(User.class).createIndex(
                new Index()
                        .on("username", Sort.Direction.ASC)
                        .unique()
        );

        if (userRepository.existsByUsername(normalized)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Username already exists."
            );
        }

        User user = new User(
                normalized,
                passwordEncoder.encode(password),
                role
        );

        try {
            return userRepository.save(user);

        } catch (DuplicateKeyException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Username already exists."
            );
        }
    }

    private String normalizeUsername(String username) {
        return username.trim().toLowerCase(Locale.ROOT);
    }
}