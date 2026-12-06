package cl.siames.controller;

import cl.siames.dto.ApiDtos.*;
import cl.siames.service.AuthService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
  private final AuthService auth;
  private final boolean secure;

  public AuthController(AuthService auth, @Value("${app.cookie.secure:false}") boolean secure) {
    this.auth = auth;
    this.secure = secure;
  }

  @PostMapping("/register")
  @ResponseStatus(org.springframework.http.HttpStatus.CREATED)
  public ResponseEntity<UserView> register(@Valid @RequestBody RegisterRequest r) {
    return ResponseEntity.status(201).body(auth.register(r));
  }

  @PostMapping("/login")
  public SessionResponse login(@Valid @RequestBody LoginRequest r, HttpServletResponse res) {
    var session = auth.login(r);
    addCookie(res, session.refreshToken(), Duration.ofDays(7));
    return session.response();
  }

  @PostMapping("/refresh")
  public SessionResponse refresh(
      @CookieValue(value = "refresh_token", defaultValue = "") String raw,
      HttpServletResponse res) {
    var session = auth.refresh(raw);
    addCookie(res, session.refreshToken(), Duration.ofDays(7));
    return session.response();
  }

  @PostMapping("/logout")
  @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
  public ResponseEntity<Void> logout(
      @CookieValue(value = "refresh_token", defaultValue = "") String raw,
      HttpServletResponse res) {
    auth.logout(raw);
    addCookie(res, "", Duration.ZERO);
    return ResponseEntity.noContent().build();
  }

  @SecurityRequirement(name = "bearerAuth")
  @GetMapping("/me")
  public UserView me(Authentication authentication) {
    return auth.me(authentication.getName());
  }

  private void addCookie(HttpServletResponse res, String token, Duration age) {
    ResponseCookie cookie =
        ResponseCookie.from("refresh_token", token)
            .httpOnly(true)
            .secure(secure)
            .sameSite("Strict")
            .path("/api/v1/auth")
            .maxAge(age)
            .build();
    res.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
  }

  @GetMapping("/principal")
  @SecurityRequirement(name = "bearerAuth")
  public java.util.Map<String, Object> principal(
      @org.springframework.security.core.annotation.AuthenticationPrincipal
          org.springframework.security.oauth2.jwt.Jwt jwt) {
    return java.util.Map.of(
        "id",
        jwt.getClaimAsString("uid"),
        "email",
        jwt.getSubject(),
        "role",
        jwt.getClaimAsStringList("roles").getFirst());
  }
}
