package cl.siames.controller;

import cl.siames.dto.ApiDtos.*;
import cl.siames.model.*;
import cl.siames.repository.*;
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
  private final CategoryRepository categories;
  private final MessageRepository messages;

  public ManagementController(CategoryRepository categories, MessageRepository messages) {
    this.categories = categories;
    this.messages = messages;
  }

  private ResponseStatusException missing() {
    return new ResponseStatusException(HttpStatus.NOT_FOUND, "Registro inexistente");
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
    if (r.email() != null
        && !r.email().isBlank()
        && !r.email()
            .toLowerCase(Locale.ROOT)
            .matches("[^@ ]+@(gmail[.]com|duoc[.]cl|profesor[.]duoc[.]cl)"))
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
