package cl.siames;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import cl.siames.model.*;
import cl.siames.repository.*;
import cl.siames.service.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StoreTest {
  @Autowired MockMvc mvc;
  @Autowired UserRepository users;
  @Autowired ProductRepository products;
  @Autowired JwtService jwt;
  @Autowired PasswordEncoder encoder;
  @Autowired ObjectMapper json;
  final String base = "/api/v1/";

  UserAccount account(Role role) {
    return users.save(
        new UserAccount(
            UUID.randomUUID() + "@gmail.com", encoder.encode("Test12345"), "Prueba", role));
  }

  String token(Role role) {
    return "Bearer " + jwt.token(account(role));
  }

  ResultActions send(String route, String body, String auth) throws Exception {
    return mvc.perform(
        post(base + route)
            .header("Authorization", auth)
            .contentType("application/json")
            .content(body));
  }

  String line(long id, int q) {
    return "{\"productId\":" + id + ",\"quantity\":" + q + "}";
  }

  String order(String lines) {
    return "{\"delivery\":\"Retiro\",\"payment\":\"Tarjeta simulada\",\"items\":[" + lines + "]}";
  }

  @Test
  void sellerCannotWrite() throws Exception {
    send("admin/categories", "{\"name\":\"Otra\"}", token(Role.VENDEDOR))
        .andExpect(status().isForbidden());
  }

  @Test
  void customerCannotListUsers() throws Exception {
    mvc.perform(get(base + "admin/users").header("Authorization", token(Role.CLIENTE)))
        .andExpect(status().isForbidden());
  }

  @Test
  void wrongPassword() throws Exception {
    send("auth/login", "{\"email\":\"nobody@gmail.com\",\"password\":\"incorrecta\"}", "")
        .andExpect(status().isUnauthorized());
  }

  @Test
  void refreshRotatesAndLogoutRevokes() throws Exception {
    var u = account(Role.CLIENTE);
    Cookie old =
        send("auth/login", "{\"email\":\"" + u.getEmail() + "\",\"password\":\"Test12345\"}", "")
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getCookie("refresh_token");
    assertNotNull(old);
    assertTrue(old.isHttpOnly());
    Cookie current =
        mvc.perform(post(base + "auth/refresh").cookie(old))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getCookie("refresh_token");
    mvc.perform(post(base + "auth/refresh").cookie(old)).andExpect(status().isUnauthorized());
    mvc.perform(post(base + "auth/logout").cookie(current)).andExpect(status().isNoContent());
    mvc.perform(post(base + "auth/refresh").cookie(current)).andExpect(status().isUnauthorized());
  }

  @Test
  void rollbackOnShortage() throws Exception {
    var a = products.findByIsbn("LIB-001").orElseThrow();
    var b = products.findByIsbn("LIB-002").orElseThrow();
    send("orders", order(line(a.getId(), 1) + "," + line(b.getId(), 99999)), token(Role.CLIENTE))
        .andExpect(status().isConflict());
    assertEquals(a.getStock(), products.findById(a.getId()).orElseThrow().getStock());
  }

  @Test
  void duplicateLineRejected() throws Exception {
    send("orders", order(line(1, 1) + "," + line(1, 1)), token(Role.CLIENTE))
        .andExpect(status().isBadRequest());
  }

  @Test
  void orderOwnershipAndTotal() throws Exception {
    var a = products.findByIsbn("LIB-001").orElseThrow();
    String buyer = token(Role.CLIENTE);
    var result =
        send("orders", order(line(a.getId(), 2)), buyer)
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.total").value(24000))
            .andReturn();
    long id = json.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    assertEquals(a.getStock() - 2, products.findById(a.getId()).orElseThrow().getStock());
    mvc.perform(get(base + "orders/" + id).header("Authorization", token(Role.CLIENTE)))
        .andExpect(status().isForbidden());
    mvc.perform(get(base + "orders/" + id).header("Authorization", token(Role.VENDEDOR)))
        .andExpect(status().isOk());
  }

  @Test
  void categoryLifecycle() throws Exception {
    String a = token(Role.ADMIN);
    var r =
        send("admin/categories", "{\"name\":\"Temporal\"}", a)
            .andExpect(status().isCreated())
            .andReturn();
    String path =
        base + "admin/categories/" + json.readTree(r.getResponse().getContentAsString()).get("id");
    mvc.perform(
            put(path)
                .header("Authorization", a)
                .contentType("application/json")
                .content("{\"name\":\"Editada\"}"))
        .andExpect(status().isOk());
    mvc.perform(delete(path).header("Authorization", a)).andExpect(status().isNoContent());
  }

  @Test
  void accountLifecycleAndDowngrade() throws Exception {
    String a = token(Role.ADMIN);
    String body =
        """
{"email":"prueba.eft@gmail.com","password":"Test12345","displayName":"Ana","surname":"Ejemplo","run":"123456785","region":"Región Metropolitana de Santiago","commune":"Paine","address":"Prueba 1","role":"ADMIN"}
""";
    var r = send("admin/users", body, a).andExpect(status().isCreated()).andReturn();
    String path =
        base + "admin/users/" + json.readTree(r.getResponse().getContentAsString()).get("id");
    String stale = "Bearer " + jwt.token(users.findByEmail("prueba.eft@gmail.com").orElseThrow());
    mvc.perform(
            put(path)
                .header("Authorization", a)
                .contentType("application/json")
                .content(body.replace("ADMIN", "CLIENTE")))
        .andExpect(status().isOk());
    mvc.perform(get(base + "admin/users").header("Authorization", stale))
        .andExpect(status().isUnauthorized());
    mvc.perform(delete(path).header("Authorization", a)).andExpect(status().isNoContent());
    send("auth/register", body, "")
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.role").value("CLIENTE"));
    send("auth/register", body, "").andExpect(status().isConflict());
  }
}
