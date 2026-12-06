package cl.siames.service;

import cl.siames.dto.ApiDtos.*;
import cl.siames.model.*;
import cl.siames.repository.*;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrderService {
  private final OrderRepository orders;
  private final ProductRepository products;

  public OrderService(OrderRepository orders, ProductRepository products) {
    this.orders = orders;
    this.products = products;
  }

  @Transactional
  public OrderView create(String id, String email, OrderRequest r) {
    if (r.items() == null || r.items().isEmpty())
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Carrito vacío");
    if (r.items().stream().map(OrderLineRequest::productId).distinct().count() != r.items().size())
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Producto duplicado en la orden");
    StoreOrder order = new StoreOrder(id, email);
    BigDecimal total = BigDecimal.ZERO;
    // Orden estable para reducir riesgo de bloqueos cruzados en compras simultáneas.
    List<OrderLineRequest> sorted = new ArrayList<>(r.items());
    sorted.sort(Comparator.comparing(OrderLineRequest::productId));
    for (OrderLineRequest line : sorted) {
      Product p =
          products
              .lockById(line.productId())
              .orElseThrow(
                  () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no existe"));
      if (line.quantity() < 1 || p.getStock() < line.quantity())
        throw new ResponseStatusException(
            HttpStatus.CONFLICT, "Stock insuficiente: " + p.getTitle());
      p.setStock(p.getStock() - line.quantity());
      order.addDetail(new OrderDetail(order, p, line.quantity(), p.getPrice()));
      total = total.add(p.getPrice().multiply(BigDecimal.valueOf(line.quantity())));
    }
    order.delivery = r.delivery();
    order.payment = r.payment();
    order.setTotal(total);
    return OrderView.from(orders.saveAndFlush(order));
  }

  @Transactional(readOnly = true)
  public List<OrderView> list(String owner, boolean staff) {
    List<StoreOrder> data =
        staff ? orders.findAll() : orders.findByCustomerIdOrderByCreatedAtDesc(owner);
    return data.stream().map(OrderView::from).toList();
  }

  @Transactional(readOnly = true)
  public OrderView byId(Long id, String owner, boolean staff) {
    StoreOrder o =
        orders
            .findById(id)
            .orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Orden no encontrada"));
    if (!staff && !o.customerId.equals(owner))
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Sin permiso");
    return OrderView.from(o);
  }
}
