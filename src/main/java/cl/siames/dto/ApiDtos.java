package cl.siames.dto;
import jakarta.validation.Valid;
import cl.siames.model.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class ApiDtos {
  private ApiDtos() {}
  public record LoginRequest(@NotBlank String email,@NotBlank String password) {}
  public record RegisterRequest(@Email @NotBlank String email,@NotBlank @Size(min=8,max=100) String password,@NotBlank String displayName) {}
  public record UserView(Long id,String email,String displayName,String role) {
    public static UserView from(UserAccount u){return new UserView(u.getId(),u.getEmail(),u.getDisplayName(),u.getRole().name());}
  }
  public record SessionResponse(String accessToken, UserView user) {}
  public record CategoryRequest(@NotBlank String name) {}
  public record CategoryView(Long id,String name) {
    public static CategoryView from(Category x){return new CategoryView(x.getId(),x.getName());}
  }
  public record ProductRequest(@NotBlank String title,@NotBlank String author,@NotBlank String isbn,
      @NotNull @DecimalMin(value="0.01") BigDecimal price,@Min(0) int stock,@NotNull Long categoryId) {}
  public record ProductView(Long id,String title,String author,String isbn,BigDecimal price,int stock,CategoryView category){
    public static ProductView from(Product p){return new ProductView(p.getId(),p.getTitle(),p.getAuthor(),p.getIsbn(),p.getPrice(),p.getStock(),CategoryView.from(p.getCategory()));}
  }
  public record OrderLineRequest(@NotNull Long productId,@Min(1) int quantity) {}
  public record OrderRequest(@NotEmpty List<@NotNull @Valid OrderLineRequest> items) {}
  public record OrderLineView(Long productId,String title,int quantity,BigDecimal unitPrice,BigDecimal subtotal) {
    public static OrderLineView from(OrderDetail d){return new OrderLineView(d.getProduct().getId(),d.getProduct().getTitle(),d.getQuantity(),d.getUnitPrice(),d.getUnitPrice().multiply(BigDecimal.valueOf(d.getQuantity())));}
  }
  public record OrderView(Long id,String customerEmail,Instant createdAt,String status,BigDecimal total,List<OrderLineView> items) {
    public static OrderView from(StoreOrder o){return new OrderView(o.getId(),o.getCustomer().getEmail(),o.getCreatedAt(),o.getStatus(),o.getTotal(),o.getDetails().stream().map(OrderLineView::from).toList());}
  }
}
