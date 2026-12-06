package cl.siames.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "boleta")
public class StoreOrder {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(optional = false, fetch = FetchType.LAZY)
  private UserAccount customer;

  @Column(nullable = false)
  private Instant createdAt = Instant.now();

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal total = BigDecimal.ZERO;

  @Column(nullable = false)
  private String status = "CREADA";

  @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
  private List<OrderDetail> details = new ArrayList<>();

  @Column(length = 500)
  public String delivery;

  public String payment;

  protected StoreOrder() {}

  public StoreOrder(UserAccount customer) {
    this.customer = customer;
  }

  public Long getId() {
    return id;
  }

  public UserAccount getCustomer() {
    return customer;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public BigDecimal getTotal() {
    return total;
  }

  public String getStatus() {
    return status;
  }

  public List<OrderDetail> getDetails() {
    return details;
  }

  public void setTotal(BigDecimal total) {
    this.total = total;
  }

  public void addDetail(OrderDetail line) {
    details.add(line);
  }
}
