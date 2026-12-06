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
  @Bean CommandLineRunner seed(UserRepository users,CategoryRepository categories,ProductRepository products,PasswordEncoder encoder){
    return args->{
      Category narrativa, tecnologia, ilustrados;
      if(categories.count()==0){
        narrativa=categories.save(new Category("Narrativa"));tecnologia=categories.save(new Category("Tecnología"));ilustrados=categories.save(new Category("Ilustrados"));
      } else { narrativa=categories.findAll().get(0); tecnologia=categories.findAll().stream().filter(c->c.getName().equals("Tecnología")).findFirst().orElse(narrativa); ilustrados=narrativa; }
      if(products.count()==0){
        products.save(new Product("El secreto del gato siamés","A. Montes","SIA-001",new BigDecimal("12990"),12,narrativa));
        products.save(new Product("Programación Java desde cero","L. Rojas","SIA-002",new BigDecimal("15990"),8,tecnologia));
        products.save(new Product("Ilustrando mundos fantásticos","P. Rivera","SIA-003",new BigDecimal("11990"),6,ilustrados));
      }
      seedUser(users,encoder,"SEED_ADMIN_PASSWORD","admin@siames.local","Administrador","ADMIN");
      seedUser(users,encoder,"SEED_SELLER_PASSWORD","vendedor@siames.local","Vendedor","VENDEDOR");
      seedUser(users,encoder,"SEED_CUSTOMER_PASSWORD","cliente@siames.local","Cliente","CLIENTE");
    };
  }
  private void seedUser(UserRepository repo,PasswordEncoder enc,String key,String email,String name,String role){
    String pw=System.getenv(key);
    if(pw!=null&&!pw.isBlank()&&pw.length()>=8&&repo.findByEmail(email).isEmpty())
      repo.save(new UserAccount(email,enc.encode(pw),name,Role.valueOf(role)));
  }
}
