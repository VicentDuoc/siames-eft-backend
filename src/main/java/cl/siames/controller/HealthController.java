package cl.siames.controller;

import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
public class HealthController {
  @GetMapping("/api/v1/health")
  public Map<String, String> status() {
    return Map.of("status", "UP", "service", "libreria-siames");
  }
}
