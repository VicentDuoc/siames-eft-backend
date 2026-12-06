package cl.siames.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.server.resource.introspection.*;
import org.springframework.stereotype.Component;

// Solo Identidad conoce la clave de firma. Tienda consulta la identidad vigente por HTTP.
@Component
public class IdentityClient implements OpaqueTokenIntrospector {
  private final HttpClient http =
      HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
  private final String base;
  private final ObjectMapper mapper;

  public IdentityClient(@Value("${identity.url}") String base, ObjectMapper mapper) {
    this.base = base;
    this.mapper = mapper;
  }

  public HttpResponse<byte[]> send(
      String path, String method, Map<String, String> headers, byte[] body)
      throws java.io.IOException, InterruptedException {
    var request = HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(5));
    headers.forEach(request::header);
    return http.send(
        request
            .method(
                method,
                body == null
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofByteArray(body))
            .build(),
        HttpResponse.BodyHandlers.ofByteArray());
  }

  public record Principal(String id, String email, String role) {}

  @Override
  public OAuth2AuthenticatedPrincipal introspect(String token) {
    try {
      var result =
          send("/api/v1/auth/principal", "GET", Map.of("Authorization", "Bearer " + token), null);
      if (result.statusCode() == 401 || result.statusCode() == 403)
        throw new BadOpaqueTokenException("Sesión inválida");
      if (result.statusCode() != 200)
        throw new OAuth2IntrospectionException("Identidad no disponible");
      Principal p = mapper.readValue(result.body(), Principal.class);
      return new DefaultOAuth2AuthenticatedPrincipal(
          p.id(),
          Map.of("sub", p.id(), "email", p.email()),
          List.of(new SimpleGrantedAuthority("ROLE_" + p.role())));
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new OAuth2IntrospectionException("Consulta interrumpida", e);
    } catch (java.io.IOException e) {
      throw new OAuth2IntrospectionException("Identidad no disponible", e);
    }
  }
}
