package cl.siames.config;

import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class RestExceptionHandler {
  @ExceptionHandler(org.springframework.security.core.AuthenticationException.class)
  public ResponseEntity<Map<String, String>> denied() {
    return ResponseEntity.status(401).body(Map.of("error", "Correo o contraseña incorrectos"));
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<Map<String, String>> validation(MethodArgumentNotValidException ex) {
    var field = ex.getBindingResult().getFieldErrors().stream().findFirst();
    return ResponseEntity.badRequest()
        .body(
            Map.of(
                "error",
                field
                    .map(f -> f.getField() + ": " + f.getDefaultMessage())
                    .orElse("Datos inválidos")));
  }

  @ExceptionHandler(DataIntegrityViolationException.class)
  public ResponseEntity<Map<String, String>> conflict(DataIntegrityViolationException ex) {
    return ResponseEntity.status(409)
        .body(Map.of("error", "El registro está duplicado o tiene dependencias asociadas"));
  }

  @ExceptionHandler(ResponseStatusException.class)
  public ResponseEntity<Map<String, String>> status(ResponseStatusException ex) {
    return ResponseEntity.status(ex.getStatusCode())
        .body(Map.of("error", ex.getReason() == null ? "Operación no permitida" : ex.getReason()));
  }
}
