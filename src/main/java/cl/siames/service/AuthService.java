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
  private final UserRepository users; private final RefreshTokenRepository refreshes;
  private final AuthenticationManager authenticationManager;private final PasswordEncoder encoder;private final JwtService jwt;
  private final SecureRandom secureRandom=new SecureRandom();
  public record SignedSession(SessionResponse response,String refreshToken) {}
  public AuthService(UserRepository users,RefreshTokenRepository refreshes,AuthenticationManager am,PasswordEncoder encoder,JwtService jwt){
    this.users=users;this.refreshes=refreshes;this.authenticationManager=am;this.encoder=encoder;this.jwt=jwt;
  }
  @Transactional public UserView register(RegisterRequest r){
    String email=r.email().trim().toLowerCase(Locale.ROOT);
    if(users.findByEmail(email).isPresent())throw new ResponseStatusException(HttpStatus.CONFLICT,"El correo ya existe");
    return UserView.from(users.save(new UserAccount(email,encoder.encode(r.password()),r.displayName().trim(),Role.CLIENTE)));
  }
  @Transactional public SignedSession login(LoginRequest r){
    String email=r.email().trim().toLowerCase(Locale.ROOT);
    authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email,r.password()));
    UserAccount u=users.findByEmail(email).orElseThrow();
    return issue(u);
  }
  @Transactional public SignedSession refresh(String raw){
    if(raw==null||raw.isBlank())throw unauthorized();
    RefreshToken old=refreshes.findByHash(hash(raw)).orElseThrow(this::unauthorized);
    if(old.isRevoked()||old.getExpiresAt().isBefore(Instant.now()))throw unauthorized();
    old.revoke();
    return issue(old.getUser());
  }
  @Transactional public void logout(String raw){
    if(raw!=null&&!raw.isBlank()) refreshes.findByHash(hash(raw)).ifPresent(RefreshToken::revoke);
  }
  @Transactional(readOnly=true) public UserView me(String email){
    return users.findByEmail(email).map(UserView::from).orElseThrow(this::unauthorized);
  }
  private SignedSession issue(UserAccount u){
    byte[] bytes=new byte[48];secureRandom.nextBytes(bytes);
    String raw=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    refreshes.save(new RefreshToken(hash(raw),u,Instant.now().plus(7,ChronoUnit.DAYS)));
    return new SignedSession(new SessionResponse(jwt.token(u),UserView.from(u)),raw);
  }
  private String hash(String s){
    try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));}
    catch(java.security.NoSuchAlgorithmException ex){throw new IllegalStateException(ex);}
  }
  private ResponseStatusException unauthorized(){return new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Sesión inválida o vencida");}
}
