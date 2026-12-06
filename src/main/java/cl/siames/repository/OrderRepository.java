package cl.siames.repository;
import cl.siames.model.StoreOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface OrderRepository extends JpaRepository<StoreOrder,Long> { List<StoreOrder> findByCustomerEmailOrderByCreatedAtDesc(String email); }
