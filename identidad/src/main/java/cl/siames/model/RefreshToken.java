package cl.siames.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "refresh_token")
public class RefreshToken {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true, length = 64)
  private String hash;

  @ManyToOne(optional = false, fetch = FetchType.LAZY)
  private UserAccount user;

  @Column(nullable = false)
  private Instant expiresAt;

  @Column(nullable = false)
  private boolean revoked;

  protected RefreshToken() {}

  public RefreshToken(String hash, UserAccount user, Instant expiresAt) {
    this.hash = hash;
    this.user = user;
    this.expiresAt = expiresAt;
  }

  public String getHash() {
    return hash;
  }

  public UserAccount getUser() {
    return user;
  }

  public Instant getExpiresAt() {
    return expiresAt;
  }

  public boolean isRevoked() {
    return revoked;
  }

  public void revoke() {
    revoked = true;
  }
}
