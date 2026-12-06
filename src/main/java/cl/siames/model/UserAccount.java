package cl.siames.model;

import jakarta.persistence.*;
@Entity @Table(name="usuario")
public class UserAccount {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, unique=true, length=120) private String email;
    @Column(nullable=false) private String passwordHash;
    @Column(nullable=false) private String displayName;
    @Enumerated(EnumType.STRING) @Column(nullable=false) private Role role;
    protected UserAccount() {}
    public UserAccount(String email, String passwordHash, String displayName, Role role) {
        this.email=email; this.passwordHash=passwordHash; this.displayName=displayName; this.role=role;
    }
    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getDisplayName() { return displayName; }
    public Role getRole() { return role; }
}
