package cl.siames.controller;

import cl.siames.dto.ApiDtos.*;
import cl.siames.service.OrderService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {
  private final OrderService svc;

  public OrderController(OrderService svc) {
    this.svc = svc;
  }

  @PostMapping
  @ResponseStatus(org.springframework.http.HttpStatus.CREATED)
  public ResponseEntity<OrderView> create(
      Authentication auth, @Valid @RequestBody OrderRequest req) {
    return ResponseEntity.status(201)
        .body(
            svc.create(
                auth.getName(),
                ((org.springframework.security.oauth2.core.OAuth2AuthenticatedPrincipal)
                        auth.getPrincipal())
                    .getAttribute("email"),
                req));
  }

  @GetMapping
  public List<OrderView> list(Authentication auth) {
    return svc.list(auth.getName(), staff(auth));
  }

  @GetMapping("/{id}")
  public OrderView byId(@PathVariable Long id, Authentication auth) {
    return svc.byId(id, auth.getName(), staff(auth));
  }

  private boolean staff(Authentication a) {
    return a.getAuthorities().stream()
        .anyMatch(
            g -> g.getAuthority().equals("ROLE_ADMIN") || g.getAuthority().equals("ROLE_VENDEDOR"));
  }
}
