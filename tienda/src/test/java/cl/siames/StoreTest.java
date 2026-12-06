package cl.siames;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import cl.siames.model.*;
import cl.siames.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StoreTest {
  @Autowired MockMvc mvc;

  @Autowired ProductRepository products;

  @Autowired ObjectMapper json;
  final String base = "/api/v1/";

  enum Role {
    ADMIN,
    VENDEDOR,
    CLIENTE
  }

  String token(Role role) {
    return "Bearer " + role + "." + UUID.randomUUID();
  }

  @org.springframework.boot.test.context.TestConfiguration
  static class Stub {
    @org.springframework.context.annotation.Bean
    @org.springframework.context.annotation.Primary
    org.springframework.security.oauth2.server.resource.introspection.OpaqueTokenIntrospector
        fake() {
      return token ->
          new org.springframework.security.oauth2.core.DefaultOAuth2AuthenticatedPrincipal(
              token,
              java.util.Map.of("email", token + "@gmail.com"),
              java.util.List.of(
                  new org.springframework.security.core.authority.SimpleGrantedAuthority(
                      "ROLE_" + token.substring(0, token.indexOf('.')))));
    }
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
}
