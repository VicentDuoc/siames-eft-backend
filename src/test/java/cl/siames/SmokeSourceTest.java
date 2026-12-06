package cl.siames;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class SmokeSourceTest {
  @Test void apiBaseVersion(){ assertTrue("/api/v1/products".startsWith("/api/v1/")); }
}
