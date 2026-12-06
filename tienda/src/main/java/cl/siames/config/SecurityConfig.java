package cl.siames.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.introspection.OpaqueTokenIntrospector;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
  @Bean
  SecurityFilterChain securityFilterChain(HttpSecurity http, OpaqueTokenIntrospector verifier)
      throws Exception {
    // El puente de identidad transmite el Bearer original sin validarlo dos veces.
    return http.csrf(AbstractHttpConfigurer::disable)
        .cors(AbstractHttpConfigurer::disable)
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(
            a ->
                a.requestMatchers("/api/v1/auth/**", "/api/v1/admin/users", "/api/v1/admin/users/*")
                    .permitAll()
                    .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**")
                    .permitAll()
                    .requestMatchers(
                        HttpMethod.GET,
                        "/api/v1/products/**",
                        "/api/v1/categories/**",
                        "/api/v1/health",
                        "/api/v1/identity-health")
                    .permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/v1/contact")
                    .permitAll()
                    .requestMatchers("/api/v1/admin/**")
                    .hasRole("ADMIN")
                    .requestMatchers(HttpMethod.GET, "/api/v1/orders/**")
                    .hasAnyRole("ADMIN", "VENDEDOR", "CLIENTE")
                    .requestMatchers(HttpMethod.POST, "/api/v1/orders")
                    .hasAnyRole("ADMIN", "CLIENTE")
                    .requestMatchers("/api/**")
                    .authenticated()
                    .requestMatchers(HttpMethod.GET, "/**")
                    .permitAll()
                    .anyRequest()
                    .authenticated())
        .oauth2ResourceServer(
            o ->
                o.bearerTokenResolver(
                        req -> {
                          String path = req.getRequestURI();
                          if (path.startsWith("/api/v1/auth/")
                              || path.matches("/api/v1/admin/users(/[0-9]+)?")) return null;
                          return new org.springframework.security.oauth2.server.resource.web
                                  .DefaultBearerTokenResolver()
                              .resolve(req);
                        })
                    .opaqueToken(t -> t.introspector(verifier)))
        .build();
  }
}
