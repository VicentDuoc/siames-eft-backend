package cl.siames.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

// Permite recargar las rutas React cuando se sirve el build desde el JAR.
@Controller
public class Storefront {
  @GetMapping({
    "/productos",
    "/productos/{id}",
    "/categorias",
    "/blog",
    "/blog/{id}",
    "/nosotros",
    "/terminos",
    "/contacto",
    "/login",
    "/registro",
    "/mi-cuenta",
    "/carrito",
    "/pago",
    "/rechazado",
    "/exito/{id}",
    "/panel/{section}"
  })
  public String index() {
    return "forward:/index.html";
  }
}
