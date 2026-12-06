package cl.siames.service;

import cl.siames.dto.ApiDtos.*;
import cl.siames.model.*;
import cl.siames.repository.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
  private final UserRepository users;
  private final RefreshTokenRepository refreshes;
  private final AuthenticationManager authenticationManager;
  private final PasswordEncoder encoder;
  private final JwtService jwt;
  private final SecureRandom secureRandom = new SecureRandom();

  public record SignedSession(SessionResponse response, String refreshToken) {}

  public AuthService(
      UserRepository users,
      RefreshTokenRepository refreshes,
      AuthenticationManager am,
      PasswordEncoder encoder,
      JwtService jwt) {
    this.users = users;
    this.refreshes = refreshes;
    this.authenticationManager = am;
    this.encoder = encoder;
    this.jwt = jwt;
  }

  @Transactional
  public UserView register(RegisterRequest r) {
    String email = r.email().trim().toLowerCase(Locale.ROOT);
    if (users.findByEmail(email).isPresent())
      throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo ya existe");
    return create(r, Role.CLIENTE);
  }

  public UserView create(RegisterRequest r, Role role) {
    if (r.password() == null || r.password().isBlank() || !allowed(r.email()))
      throw bad("Revisa correo y contraseña");
    UserAccount u =
        new UserAccount(
            r.email().trim().toLowerCase(Locale.ROOT),
            encoder.encode(r.password()),
            r.displayName(),
            role);
    profile(u, r, role);
    return UserView.from(users.saveAndFlush(u));
  }

  public static boolean allowed(String email) {
    return email
        .toLowerCase(Locale.ROOT)
        .matches("[^@ ]+@(gmail[.]com|duoc[.]cl|profesor[.]duoc[.]cl)");
  }

  private ResponseStatusException bad(String msg) {
    return new ResponseStatusException(HttpStatus.BAD_REQUEST, msg);
  }

  public void profile(UserAccount u, RegisterRequest r, Role role) {
    String run = r.run() == null ? "" : r.run().toUpperCase(Locale.ROOT);
    if (!run.matches("[0-9]{6,8}[0-9K]") || run.matches("0+")) throw bad("RUN inválido");
    int sum = 0;
    for (int i = run.length() - 2, m = 0; i >= 0; i--, m++)
      sum += (run.charAt(i) - 48) * (2 + m % 6);
    if ("0K987654321".charAt(sum % 11) != run.charAt(run.length() - 1))
      throw bad("Dígito verificador incorrecto");
    if (r.surname() == null
        || r.surname().isBlank()
        || r.address() == null
        || r.address().isBlank()) throw bad("Completa apellidos y dirección");
    try (var in = getClass().getResourceAsStream("/zonas.json")) {
      var zones = new com.fasterxml.jackson.databind.ObjectMapper().readTree(in);
      if (r.region() == null
          || r.commune() == null
          || !zones.has(r.region())
          || !java.util.stream.StreamSupport.stream(zones.get(r.region()).spliterator(), false)
              .anyMatch(c -> r.commune().equals(c.asText()))) throw bad("Revisa región y comuna");
      if (r.birth() != null
          && !r.birth().isBlank()
          && java.time.LocalDate.parse(r.birth()).isAfter(java.time.LocalDate.now()))
        throw bad("Fecha futura");
    } catch (java.io.IOException | java.time.DateTimeException e) {
      throw bad("Revisa la fecha y ubicación");
    }
    u.edit(r.displayName().trim(), role);
    u.run = run;
    u.surname = r.surname();
    u.address = r.address();
    u.birth = r.birth();
    u.region = r.region();
    u.commune = r.commune();
  }

  @Transactional
  public SignedSession login(LoginRequest r) {
    String email = r.email().trim().toLowerCase(Locale.ROOT);
    authenticationManager.authenticate(
        new UsernamePasswordAuthenticationToken(email, r.password()));
    UserAccount u = users.findByEmail(email).orElseThrow();
    return issue(u);
  }

  @Transactional
  public SignedSession refresh(String raw) {
    if (raw == null || raw.isBlank()) throw unauthorized();
    RefreshToken old = refreshes.findByHash(hash(raw)).orElseThrow(this::unauthorized);
    if (old.isRevoked() || old.getExpiresAt().isBefore(Instant.now())) throw unauthorized();
    old.revoke();
    return issue(old.getUser());
  }

  @Transactional
  public void logout(String raw) {
    if (raw != null && !raw.isBlank())
      refreshes.findByHash(hash(raw)).ifPresent(RefreshToken::revoke);
  }

  @Transactional(readOnly = true)
  public UserView me(String email) {
    return users.findByEmail(email).map(UserView::from).orElseThrow(this::unauthorized);
  }

  private SignedSession issue(UserAccount u) {
    byte[] bytes = new byte[48];
    secureRandom.nextBytes(bytes);
    String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    refreshes.save(new RefreshToken(hash(raw), u, Instant.now().plus(7, ChronoUnit.DAYS)));
    return new SignedSession(new SessionResponse(jwt.token(u), UserView.from(u)), raw);
  }

  private String hash(String s) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
    } catch (java.security.NoSuchAlgorithmException ex) {
      throw new IllegalStateException(ex);
    }
  }

  private ResponseStatusException unauthorized() {
    return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesión inválida o vencida");
  }
}
