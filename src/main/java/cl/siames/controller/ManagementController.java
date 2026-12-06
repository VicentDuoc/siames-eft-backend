package cl.siames.controller;

import cl.siames.dto.ApiDtos.*;
import cl.siames.model.*;
import cl.siames.repository.*;
import cl.siames.service.AuthService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.http.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1")
@Transactional
@SecurityRequirement(name = "bearerAuth")
public class ManagementController {
  private final UserRepository users;
  private final AuthService auth;
  private final RefreshTokenRepository tokens;
  private final CategoryRepository categories;
  private final MessageRepository messages;

  public ManagementController(
      UserRepository u,
      AuthService a,
      RefreshTokenRepository t,
      CategoryRepository c,
      MessageRepository m) {
    users = u;
    auth = a;
    tokens = t;
    categories = c;
    messages = m;
  }

  private ResponseStatusException missing() {
    return new ResponseStatusException(HttpStatus.NOT_FOUND, "Registro inexistente");
  }

  private ResponseStatusException conflict(String s) {
    return new ResponseStatusException(HttpStatus.CONFLICT, s);
  }

  @GetMapping("/admin/users")
  public List<UserView> list() {
    return users.findAll().stream().map(UserView::from).toList();
  }

  @PostMapping("/admin/users")
  @ResponseStatus(HttpStatus.CREATED)
  public UserView add(@Valid @RequestBody RegisterRequest r) {
    return auth.create(r, Objects.requireNonNullElse(r.role(), Role.CLIENTE));
  }

  private UserAccount other(Long id, java.security.Principal me) {
    var u = users.findById(id).orElseThrow(this::missing);
    if (u.getEmail().equals(me.getName()))
      throw conflict("Usa otra cuenta administradora para cambiar tu propio acceso");
    return u;
  }

  @PutMapping("/admin/users/{id}")
  public UserView edit(
      @PathVariable Long id, @Valid @RequestBody RegisterRequest r, java.security.Principal me) {
    var u = other(id, me);
    if (!u.getEmail().equalsIgnoreCase(r.email()))
      throw conflict("El correo identifica la cuenta y se conserva");
    auth.profile(u, r, Objects.requireNonNullElse(r.role(), u.getRole()));
    tokens.deleteByUser(u);
    return UserView.from(u);
  }

  @DeleteMapping("/admin/users/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void remove(@PathVariable Long id, java.security.Principal me) {
    var u = other(id, me);
    tokens.deleteByUser(u);
    users.delete(u);
  }

  @PutMapping("/admin/categories/{id}")
  public CategoryView rename(@PathVariable Long id, @Valid @RequestBody CategoryRequest r) {
    var c = categories.findById(id).orElseThrow(this::missing);
    c.setName(r.name().trim());
    return CategoryView.from(c);
  }

  @DeleteMapping("/admin/categories/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void removeCategory(@PathVariable Long id) {
    categories.delete(categories.findById(id).orElseThrow(this::missing));
  }

  public record Contact(
      @NotBlank @Size(max = 100) String name,
      @Email @Size(max = 100) String email,
      @NotBlank @Size(max = 500) String commentText) {}

  @PostMapping("/contact")
  @ResponseStatus(HttpStatus.CREATED)
  @io.swagger.v3.oas.annotations.security.SecurityRequirements
  public Map<String, Long> contact(@Valid @RequestBody Contact r) {
    if (r.email() != null && !r.email().isBlank() && !AuthService.allowed(r.email()))
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Dominio de correo no permitido");
    Message m = new Message();
    m.name = r.name();
    m.email = r.email();
    m.commentText = r.commentText();
    return Map.of("id", messages.save(m).id);
  }

  @GetMapping("/admin/messages")
  public List<Message> inbox() {
    return messages.findAll();
  }
}
