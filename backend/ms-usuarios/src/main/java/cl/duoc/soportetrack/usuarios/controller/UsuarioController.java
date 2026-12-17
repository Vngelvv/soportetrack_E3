package cl.duoc.soportetrack.usuarios.controller;

import cl.duoc.soportetrack.usuarios.model.LoginRequest;
import cl.duoc.soportetrack.usuarios.model.RecuperarRequest;
import cl.duoc.soportetrack.usuarios.model.RestablecerRequest;
import cl.duoc.soportetrack.usuarios.model.Usuario;
import cl.duoc.soportetrack.usuarios.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

// Endpoints del microservicio de usuarios (http://localhost:8081/api/usuarios)
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    // GET /api/usuarios            -> todos
    // GET /api/usuarios?perfil=Técnico -> filtrados por perfil
    @GetMapping
    public List<Usuario> listar(@RequestParam(required = false) String perfil) {
        return service.listar(perfil);
    }

    @GetMapping("/{id}")
    public Usuario buscar(@PathVariable Long id) {
        return service.buscarPorId(id);
    }

    // Registro de usuario / creación por el administrador
    @PostMapping
    public ResponseEntity<Usuario> crear(@Valid @RequestBody Usuario usuario) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(usuario));
    }

    // Modificación de perfil
    @PutMapping("/{id}")
    public Usuario actualizar(@PathVariable Long id, @RequestBody Usuario usuario) {
        return service.actualizar(id, usuario);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/login")
    public Usuario login(@Valid @RequestBody LoginRequest request) {
        return service.login(request.correo(), request.clave());
    }

    @PostMapping("/recuperar")
    public Map<String, String> recuperar(@Valid @RequestBody RecuperarRequest request) {
        String codigo = service.generarCodigoRecuperacion(request.correo());
        return Map.of(
                "mensaje", "Código de recuperación enviado (simulado)",
                "codigo", codigo
        );
    }

    @PostMapping("/restablecer")
    public Map<String, String> restablecer(@Valid @RequestBody RestablecerRequest request) {
        service.restablecerClave(request.correo(), request.codigo(), request.nuevaClave());
        return Map.of("mensaje", "Contraseña actualizada. Ya puedes iniciar sesión");
    }
}
