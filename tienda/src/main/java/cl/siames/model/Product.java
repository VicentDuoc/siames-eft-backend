package cl.siames.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "producto")
public class Product {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String title;

  @Column(nullable = false)
  private String author;

  @Column(nullable = false, unique = true, length = 32)
  private String isbn;

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal price;

  @Column(nullable = false)
  private int stock;

  @ManyToOne(optional = false, fetch = FetchType.EAGER)
  @JoinColumn(name = "categoria_id")
  private Category category;

  @Column(length = 500)
  public String description;

  @Column(length = 700)
  public String image;

  public Integer critical;

  protected Product() {}

  public Product(
      String title, String author, String isbn, BigDecimal price, int stock, Category category) {
    this.title = title;
    this.author = author;
    this.isbn = isbn;
    this.price = price;
    this.stock = stock;
    this.category = category;
  }

  public Long getId() {
    return id;
  }

  public String getTitle() {
    return title;
  }

  public String getAuthor() {
    return author;
  }

  public String getIsbn() {
    return isbn;
  }

  public BigDecimal getPrice() {
    return price;
  }

  public int getStock() {
    return stock;
  }

  public Category getCategory() {
    return category;
  }

  public void setTitle(String x) {
    title = x;
  }

  public void setAuthor(String x) {
    author = x;
  }

  public void setIsbn(String x) {
    isbn = x;
  }

  public void setPrice(BigDecimal x) {
    price = x;
  }

  public void setStock(int x) {
    stock = x;
  }

  public void setCategory(Category x) {
    category = x;
  }
}
