package cl.siames;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.*;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BridgeTest {
  static final HttpServer identity;

  static {
    try {
      identity = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
      identity.createContext(
          "/api/v1/health",
          e -> {
            byte[] body = "{\"status\":\"UP\"}".getBytes();
            e.getResponseHeaders().add("Content-Type", "application/json");
            e.sendResponseHeaders(200, body.length);
            e.getResponseBody().write(body);
            e.close();
          });
      identity.createContext(
          "/api/v1/auth/principal",
          e -> {
            e.sendResponseHeaders(401, -1);
            e.close();
          });
      identity.start();
    } catch (Exception e) {
      throw new ExceptionInInitializerError(e);
    }
  }

  @DynamicPropertySource
  static void properties(DynamicPropertyRegistry r) {
    r.add("identity.url", () -> "http://127.0.0.1:" + identity.getAddress().getPort());
  }

  @AfterAll
  static void close() {
    identity.stop(0);
  }

  @Autowired MockMvc mvc;

  @Test
  void identityHealthIsReadable() throws Exception {
    mvc.perform(get("/api/v1/identity-health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("UP"));
  }

  @Test
  void invalidBearerCannotReadOrders() throws Exception {
    mvc.perform(get("/api/v1/orders").header("Authorization", "Bearer invalid"))
        .andExpect(status().isUnauthorized());
  }
}
