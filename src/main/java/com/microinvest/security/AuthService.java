package com.microinvest.security;

import com.microinvest.exception.ApiException;
import com.microinvest.security.dto.LoginRequest;
import com.microinvest.security.dto.TokenResponse;
import com.microinvest.user.User;
import com.microinvest.user.UserRepository;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final TokenService tokenService;
  private final String dummyHash;

  public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                     TokenService tokenService) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
    this.tokenService = tokenService;
    this.dummyHash = passwordEncoder.encode("mot-de-passe-factice");
  }

  public TokenResponse login(LoginRequest request) {
    Optional<User> user = userRepository.findByEmail(User.normalizeEmail(request.email()));

    String hash = user.map(User::getPasswordHash).orElse(dummyHash);
    boolean matches = passwordEncoder.matches(request.password(), hash);
    if (user.isEmpty() || !matches) {
      throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
          "E-mail ou mot de passe incorrect");
    }
    return tokenService.issue(user.get().getId());
  }
}
