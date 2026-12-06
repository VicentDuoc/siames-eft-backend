package cl.siames.service;

import cl.siames.dto.ApiDtos.*;
import cl.siames.model.*;
import cl.siames.repository.*;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CatalogService {
  private final CategoryRepository categories;
  private final ProductRepository products;

  public CatalogService(CategoryRepository categories, ProductRepository products) {
    this.categories = categories;
    this.products = products;
  }

  @Transactional(readOnly = true)
  public List<CategoryView> categories() {
    return categories.findAll().stream().map(CategoryView::from).toList();
  }

  @Transactional(readOnly = true)
  public List<ProductView> products() {
    return products.findAll().stream().map(ProductView::from).toList();
  }

  @Transactional(readOnly = true)
  public ProductView findProduct(Long id) {
    return ProductView.from(products.findById(id).orElseThrow(() -> notFound("Producto")));
  }

  @Transactional
  public CategoryView addCategory(CategoryRequest r) {
    return CategoryView.from(categories.save(new Category(r.name().trim())));
  }

  @Transactional
  public ProductView addProduct(ProductRequest r) {
    return ProductView.from(
        products.save(
            fromRequest(
                new Product(
                    r.title(),
                    r.author(),
                    r.isbn(),
                    r.price(),
                    r.stock(),
                    category(r.categoryId())),
                r)));
  }

  @Transactional
  public ProductView updateProduct(Long id, ProductRequest r) {
    Product p = products.findById(id).orElseThrow(() -> notFound("Producto"));
    return ProductView.from(products.save(fromRequest(p, r)));
  }

  @Transactional
  public void deleteProduct(Long id) {
    Product p = products.findById(id).orElseThrow(() -> notFound("Producto"));
    products.delete(p);
  }

  private Product fromRequest(Product p, ProductRequest r) {
    p.description = r.description();
    p.image = r.image();
    p.critical = r.critical();
    p.setTitle(r.title().trim());
    p.setAuthor(r.author().trim());
    p.setIsbn(r.isbn().trim());
    p.setPrice(r.price());
    p.setStock(r.stock());
    p.setCategory(category(r.categoryId()));
    return p;
  }

  private Category category(Long id) {
    return categories.findById(id).orElseThrow(() -> notFound("Categoría"));
  }

  private ResponseStatusException notFound(String item) {
    return new ResponseStatusException(HttpStatus.NOT_FOUND, item + " no encontrado");
  }
}
