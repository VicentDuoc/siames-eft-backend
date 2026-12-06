package cl.siames.controller;

import cl.siames.dto.ApiDtos.*;
import cl.siames.service.CatalogService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class CatalogController {
  private final CatalogService svc;

  public CatalogController(CatalogService svc) {
    this.svc = svc;
  }

  @GetMapping("/api/v1/categories")
  public List<CategoryView> categories() {
    return svc.categories();
  }

  @GetMapping("/api/v1/products")
  public List<ProductView> products() {
    return svc.products();
  }

  @GetMapping("/api/v1/products/{id}")
  public ProductView product(@PathVariable Long id) {
    return svc.findProduct(id);
  }

  @SecurityRequirement(name = "bearerAuth")
  @PostMapping("/api/v1/admin/categories")
  @ResponseStatus(org.springframework.http.HttpStatus.CREATED)
  public ResponseEntity<CategoryView> category(@Valid @RequestBody CategoryRequest r) {
    return ResponseEntity.status(201).body(svc.addCategory(r));
  }

  @SecurityRequirement(name = "bearerAuth")
  @PostMapping("/api/v1/admin/products")
  @ResponseStatus(org.springframework.http.HttpStatus.CREATED)
  public ResponseEntity<ProductView> create(@Valid @RequestBody ProductRequest r) {
    return ResponseEntity.status(201).body(svc.addProduct(r));
  }

  @SecurityRequirement(name = "bearerAuth")
  @PutMapping("/api/v1/admin/products/{id}")
  public ProductView update(@PathVariable Long id, @Valid @RequestBody ProductRequest r) {
    return svc.updateProduct(id, r);
  }

  @SecurityRequirement(name = "bearerAuth")
  @DeleteMapping("/api/v1/admin/products/{id}")
  @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
  public ResponseEntity<Void> delete(@PathVariable Long id) {
    svc.deleteProduct(id);
    return ResponseEntity.noContent().build();
  }
}
