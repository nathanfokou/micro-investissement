package com.microinvest.user;

import com.microinvest.security.CurrentUserId;
import com.microinvest.user.dto.CreateUserRequest;
import com.microinvest.user.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Utilisateurs")
@RestController
@RequestMapping("/api/v1/users")
public class UserController {
  private final UserService userService;

  public UserController(UserService userService) {
    this.userService = userService;
  }

  @Operation(summary = "Inscrire un utilisateur")
  @SecurityRequirements
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public UserResponse register(@Valid @RequestBody CreateUserRequest request) {
    return userService.register(request);
  }

  @Operation(summary = "Consulter son profil")
  @GetMapping("/me")
  public UserResponse me(@CurrentUserId UUID userId) {
    return userService.get(userId);
  }
}
