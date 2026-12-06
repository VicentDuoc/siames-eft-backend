package cl.siames.config;

import cl.siames.model.*;
import cl.siames.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class SeedData {
  @Bean
  CommandLineRunner seed(UserRepository users, PasswordEncoder encoder) {
    return args -> {
      seedUser(
          users, encoder, "SEED_ADMIN_PASSWORD", "admin@siames.local", "Administrador", "ADMIN");
      seedUser(
          users, encoder, "SEED_SELLER_PASSWORD", "vendedor@siames.local", "Vendedor", "VENDEDOR");
      seedUser(
          users, encoder, "SEED_CUSTOMER_PASSWORD", "cliente@siames.local", "Cliente", "CLIENTE");
    };
  }

  private void seedUser(
      UserRepository repo,
      PasswordEncoder enc,
      String key,
      String email,
      String name,
      String role) {
    String pw = System.getenv(key);
    if (pw != null && !pw.isBlank() && pw.length() >= 8 && repo.findByEmail(email).isEmpty())
      repo.save(new UserAccount(email, enc.encode(pw), name, Role.valueOf(role)));
  }
}
