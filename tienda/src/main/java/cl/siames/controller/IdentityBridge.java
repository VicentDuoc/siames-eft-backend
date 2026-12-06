package cl.siames.controller;

import cl.siames.config.IdentityClient;
import jakarta.servlet.http.HttpServletRequest;
import java.util.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

// React mantiene un único origen para la cookie HttpOnly. Identidad aplica los permisos de estas
// rutas.
@io.swagger.v3.oas.annotations.Hidden
@RestController
public class IdentityBridge {
  private final IdentityClient client;

  public IdentityBridge(IdentityClient client) {
    this.client = client;
  }

  @RequestMapping({
    "/api/v1/auth/{action}",
    "/api/v1/admin/users",
    "/api/v1/admin/users/{id}",
    "/api/v1/identity-health"
  })
  public ResponseEntity<?> forward(
      HttpServletRequest req, @RequestBody(required = false) byte[] body) {
    String path = req.getRequestURI();
    boolean health = path.equals("/api/v1/identity-health");
    if (!health
        && !path.matches(
            "/api/v1/(auth/(register|login|logout|refresh|me|principal)|admin/users(/[0-9]+)?)"))
      return ResponseEntity.notFound().build();
    Map<String, String> headers = new HashMap<>();
    for (String key : List.of("Authorization", "Content-Type", "Cookie"))
      if (req.getHeader(key) != null) headers.put(key, req.getHeader(key));
    try {
      var result = client.send(health ? "/api/v1/health" : path, req.getMethod(), headers, body);
      var response =
          ResponseEntity.status(result.statusCode()).cacheControl(CacheControl.noStore());
      for (String key : List.of("Content-Type", "Set-Cookie", "WWW-Authenticate"))
        result.headers().allValues(key).forEach(value -> response.header(key, value));
      return response.body(result.body());
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    } catch (java.io.IOException unavailable) {
      /* No exponer detalles internos al navegador. */
    }
    return ResponseEntity.status(503)
        .body(Map.of("error", "Identidad no responde. Comprueba el servicio del puerto 8081."));
  }
}
