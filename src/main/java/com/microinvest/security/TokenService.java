package com.microinvest.security;

import com.microinvest.config.AppProperties;
import com.microinvest.security.dto.TokenResponse;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
public class TokenService {
  private final JwtEncoder encoder;
  private final AppProperties.Jwt properties;
  private final Clock clock;

  public TokenService(JwtEncoder encoder, AppProperties properties, Clock clock) {
    this.encoder = encoder;
    this.properties = properties.jwt();
    this.clock = clock;
  }

  public TokenResponse issue(UUID userId) {
    Instant now = clock.instant();
    JwtClaimsSet claims = JwtClaimsSet.builder()
        .issuer(properties.issuer())
        .subject(userId.toString())
        .issuedAt(now)
        .expiresAt(now.plus(properties.ttl()))
        .build();
    JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
    String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    return new TokenResponse(token, "Bearer", properties.ttl().toSeconds());
  }
}
