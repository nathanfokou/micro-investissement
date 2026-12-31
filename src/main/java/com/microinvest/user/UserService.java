package com.microinvest.user;

import com.microinvest.exception.ApiException;
import com.microinvest.exception.NotFoundException;
import com.microinvest.user.dto.CreateUserRequest;
import com.microinvest.user.dto.UserResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {
  private static final int BCRYPT_MAX_BYTES = 72;

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final Clock clock;

  public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, Clock clock) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
    this.clock = clock;
  }

  @Transactional
  public UserResponse register(CreateUserRequest request) {
    if (request.password().getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "PASSWORD_TOO_LONG",
          "Le mot de passe est trop long");
    }
    if (userRepository.existsByEmail(User.normalizeEmail(request.email()))) {
      throw new ApiException(HttpStatus.CONFLICT, "EMAIL_ALREADY_USED",
          "Un utilisateur existe déjà avec cet e-mail");
    }
    User user = new User(request.email(), request.fullName().trim(),
        passwordEncoder.encode(request.password()), clock.instant());
    return UserResponse.from(userRepository.save(user));
  }

  @Transactional(readOnly = true)
  public UserResponse get(UUID userId) {
    return userRepository.findById(userId)
        .map(UserResponse::from)
        .orElseThrow(() -> new NotFoundException("Utilisateur introuvable"));
  }
}
