package cl.siames.repository;

import cl.siames.model.StoreOrder;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<StoreOrder, Long> {
  List<StoreOrder> findByCustomerEmailOrderByCreatedAtDesc(String email);
}
