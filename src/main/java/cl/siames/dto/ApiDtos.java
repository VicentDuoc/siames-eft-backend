package cl.siames.dto;

import cl.siames.model.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class ApiDtos {
  private ApiDtos() {}

  public record LoginRequest(@NotBlank String email, @NotBlank String password) {}

  public record RegisterRequest(
      @Email @NotBlank @Size(max = 100) String email,
      @Size(min = 8, max = 10) String password,
      @NotBlank @Size(max = 50) String displayName,
      @Size(max = 100) String surname,
      String run,
      String region,
      String commune,
      @Size(max = 300) String address,
      String birth,
      Role role) {}

  public record UserView(
      Long id,
      String email,
      String displayName,
      String role,
      String surname,
      String run,
      String region,
      String commune,
      String address,
      String birth) {
    public static UserView from(UserAccount u) {
      return new UserView(
          u.getId(),
          u.getEmail(),
          u.getDisplayName(),
          u.getRole().name(),
          u.surname,
          u.run,
          u.region,
          u.commune,
          u.address,
          u.birth);
    }
  }

  public record SessionResponse(String accessToken, UserView user) {}

  public record CategoryRequest(@NotBlank String name) {}

  public record CategoryView(Long id, String name) {
    public static CategoryView from(Category x) {
      return new CategoryView(x.getId(), x.getName());
    }
  }

  public record ProductRequest(
      @NotBlank @Size(max = 100) String title,
      @NotBlank String author,
      @NotBlank @Size(min = 3, max = 32) String isbn,
      @NotNull @Digits(integer = 10, fraction = 2) @DecimalMin("0") BigDecimal price,
      @NotNull @Min(0) Integer stock,
      @NotNull Long categoryId,
      @Size(max = 500) String description,
      @Pattern(regexp = "^(|/[0-9]+[.]webp|https://[^ ]+)$") @Size(max = 700) String image,
      @Min(0) Integer critical) {}

  public record ProductView(
      Long id,
      String title,
      String author,
      String isbn,
      BigDecimal price,
      int stock,
      CategoryView category,
      String description,
      String image,
      Integer critical) {
    public static ProductView from(Product p) {
      return new ProductView(
          p.getId(),
          p.getTitle(),
          p.getAuthor(),
          p.getIsbn(),
          p.getPrice(),
          p.getStock(),
          CategoryView.from(p.getCategory()),
          p.description,
          p.image,
          p.critical);
    }
  }

  public record OrderLineRequest(@NotNull Long productId, @Min(1) int quantity) {}

  public record OrderRequest(
      @NotEmpty List<@NotNull @Valid OrderLineRequest> items,
      @NotBlank @Size(max = 500) String delivery,
      @NotBlank @Pattern(regexp = "Tarjeta simulada|Pago al retirar") String payment) {}

  public record OrderLineView(
      Long productId, String title, int quantity, BigDecimal unitPrice, BigDecimal subtotal) {
    public static OrderLineView from(OrderDetail d) {
      return new OrderLineView(
          d.getProduct().getId(),
          d.purchasedTitle == null ? d.getProduct().getTitle() : d.purchasedTitle,
          d.getQuantity(),
          d.getUnitPrice(),
          d.getUnitPrice().multiply(BigDecimal.valueOf(d.getQuantity())));
    }
  }

  public record OrderView(
      Long id,
      String customerEmail,
      Instant createdAt,
      String status,
      BigDecimal total,
      List<OrderLineView> items,
      String delivery,
      String payment) {
    public static OrderView from(StoreOrder o) {
      return new OrderView(
          o.getId(),
          o.getCustomer().getEmail(),
          o.getCreatedAt(),
          o.getStatus(),
          o.getTotal(),
          o.getDetails().stream().map(OrderLineView::from).toList(),
          o.delivery,
          o.payment);
    }
  }
}
