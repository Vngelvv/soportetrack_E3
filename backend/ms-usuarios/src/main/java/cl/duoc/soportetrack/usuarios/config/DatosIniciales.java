package cl.duoc.soportetrack.usuarios.config;

import cl.duoc.soportetrack.usuarios.model.Usuario;
import cl.duoc.soportetrack.usuarios.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

// Carga cuentas ficticias la primera vez (tabla vacía). Contraseña de todas: demo123
@Component
public class DatosIniciales implements CommandLineRunner {

    private final UsuarioRepository repository;

    public DatosIniciales(UsuarioRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        repository.save(new Usuario("Camila Cliente", "cliente1@demo.test", "demo123", "Cliente", "Panadería Ficticia SpA", "+56911111111"));
        repository.save(new Usuario("Diego Cliente", "cliente2@demo.test", "demo123", "Cliente", "Ferretería Demo Ltda.", "+56922222222"));
        repository.save(new Usuario("Ana Coordinadora", "coordinador@demo.test", "demo123", "Coordinador", "SoporteTrack", ""));
        repository.save(new Usuario("Andrés Administrador", "admin@demo.test", "demo123", "Administrador", "SoporteTrack", ""));
        repository.save(new Usuario("Tomás Técnico", "tecnico1@demo.test", "demo123", "Técnico", "SoporteTrack", ""));
        repository.save(new Usuario("Sofía Técnica", "tecnico2@demo.test", "demo123", "Técnico", "SoporteTrack", ""));
    }
}
