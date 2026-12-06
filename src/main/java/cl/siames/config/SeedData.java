package cl.siames.config;

import cl.siames.model.*;
import cl.siames.repository.*;
import java.math.BigDecimal;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class SeedData {
  @Bean
  CommandLineRunner seed(
      UserRepository users,
      CategoryRepository categories,
      ProductRepository products,
      PasswordEncoder encoder) {
    return args -> {
      if (products.count() == 0 || Boolean.parseBoolean(System.getenv("IMPORT_BOOKS"))) {
        book(
            categories,
            products,
            "El Principito",
            "Antoine de Saint-Exupéry",
            "Infantiles",
            "LIB-001",
            "12000",
            50,
            "/1.webp");
        book(
            categories,
            products,
            "La Casa de los Espíritus",
            "Isabel Allende",
            "Novela",
            "LIB-002",
            "18000",
            12,
            "/2.webp");
        book(
            categories,
            products,
            "Fundamentos de Programación",
            "Luis Miguel López",
            "Académico",
            "LIB-003",
            "35000",
            5,
            "/3.webp");
        book(
            categories,
            products,
            "Hábitos Atómicos",
            "James Clear",
            "Autoayuda",
            "LIB-004",
            "22000",
            37,
            "/4.webp");
        book(
            categories,
            products,
            "El Hobbit",
            "J.R.R. Tolkien",
            "Fantasía",
            "LIB-005",
            "16000",
            23,
            "/5.webp");
        book(
            categories,
            products,
            "La Ciencia de la Cocina",
            "Harold McGee",
            "Gastronomía",
            "LIB-006",
            "28000",
            19,
            "/6.webp");
        book(
            categories,
            products,
            "La Vuelta Al Mundo En 80 Dias",
            "Julio Verne",
            "Infantiles",
            "LIB-007",
            "10000",
            27,
            "/7.webp");
        book(
            categories,
            products,
            "El arte de la guerra",
            "Sun Tzu",
            "Filosófico",
            "LIB-008",
            "28000",
            42,
            "/8.webp");
        book(
            categories,
            products,
            "1984",
            "George Orwell",
            "Novela",
            "LIB-009",
            "8900",
            15,
            "/9.webp");
        book(
            categories,
            products,
            "Sub-Terra",
            "Baldomero Lillo",
            "Cuentos",
            "LIB-010",
            "12750",
            33,
            "/10.webp");
        book(
            categories,
            products,
            "Abejas - Una Guía Para Curiosos",
            "Susan E. Clark",
            "Ciencia",
            "LIB-011",
            "9000",
            8,
            "/11.webp");
        book(
            categories,
            products,
            "Nepal - Panda Rojo",
            "Concepción Cortés",
            "Infantiles",
            "LIB-012",
            "7000",
            4,
            "/12.webp");
        book(
            categories,
            products,
            "Root: El Juego de Rol",
            "Magpie Games",
            "Rol (RPG)",
            "LIB-013",
            "39990",
            14,
            "/13.webp");
        book(
            categories,
            products,
            "Catan: El Juego",
            "Devir",
            "Juegos de Mesa",
            "LIB-014",
            "35000",
            20,
            "/14.webp");
        book(
            categories,
            products,
            "Uno",
            "Mattel",
            "Juegos de Mesa",
            "LIB-015",
            "4000",
            50,
            "/15.webp");
      }
      seedUser(
          users, encoder, "SEED_ADMIN_PASSWORD", "admin@siames.local", "Administrador", "ADMIN");
      seedUser(
          users, encoder, "SEED_SELLER_PASSWORD", "vendedor@siames.local", "Vendedor", "VENDEDOR");
      seedUser(
          users, encoder, "SEED_CUSTOMER_PASSWORD", "cliente@siames.local", "Cliente", "CLIENTE");
    };
  }

  private void book(
      CategoryRepository cats,
      ProductRepository books,
      String title,
      String author,
      String name,
      String code,
      String price,
      int stock,
      String image) {
    if (books.findByIsbn(code).isPresent()) return;
    Category c =
        cats.findAll().stream()
            .filter(x -> name.equalsIgnoreCase(x.getName()))
            .findFirst()
            .orElseGet(() -> cats.save(new Category(name)));
    Product p = new Product(title, author, code, new BigDecimal(price), stock, c);
    p.image = image;
    p.critical = 5;
    books.save(p);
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
