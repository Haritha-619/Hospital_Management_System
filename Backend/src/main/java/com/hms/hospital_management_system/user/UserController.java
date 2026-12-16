package com.hms.hospital_management_system.user;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createUser(
            @Valid @RequestBody CreateUserRequest request
    ) {

        User user = userService.createUser(
                request.username(),
                request.password(),
                request.role()
        );

        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getRole(),
                user.isEnabled()
        );
    }

    public record CreateUserRequest(

            @NotBlank
            @Pattern(regexp = "[a-zA-Z0-9._-]{3,40}")
            String username,

            @NotBlank
            @Size(min = 12, max = 72)
            String password,

            @NotNull
            Role role

    ) {}

    public record UserResponse(
            String id,
            String username,
            Role role,
            boolean enabled
    ) {}
}