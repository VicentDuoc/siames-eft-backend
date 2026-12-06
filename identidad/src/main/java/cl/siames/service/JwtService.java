package cl.siames.service;

import cl.siames.model.UserAccount;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
  private final JwtEncoder encoder;

  public JwtService(JwtEncoder encoder) {
    this.encoder = encoder;
  }

  public String token(UserAccount user) {
    Instant now = Instant.now();
    JwtClaimsSet claims =
        JwtClaimsSet.builder()
            .issuer("libreria-siames")
            .subject(user.getEmail())
            .issuedAt(now)
            .expiresAt(now.plus(20, ChronoUnit.MINUTES))
            .claim("uid", user.getId().toString())
            .claim("roles", java.util.List.of(user.getRole().name()))
            .build();
    return encoder
        .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
        .getTokenValue();
  }
}
