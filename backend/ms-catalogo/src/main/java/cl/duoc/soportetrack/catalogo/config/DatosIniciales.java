package cl.duoc.soportetrack.catalogo.config;

import cl.duoc.soportetrack.catalogo.model.Servicio;
import cl.duoc.soportetrack.catalogo.repository.ServicioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

// Catálogo inicial (tabla "Catálogo de servicios informáticos" del diagrama)
@Component
public class DatosIniciales implements CommandLineRunner {

    private final ServicioRepository repository;

    public DatosIniciales(ServicioRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        repository.save(new Servicio("Mantenimiento web", "Web", "Actualización y soporte de sitios web"));
        repository.save(new Servicio("Soporte de correo", "Soporte", "Configuración y solución de problemas de correo"));
        repository.save(new Servicio("Hosting", "Infraestructura", "Alojamiento y gestión de sitios"));
        repository.save(new Servicio("Desarrollo web", "Web", "Creación de sitios y nuevas secciones"));
        repository.save(new Servicio("Tienda en línea", "Comercio electrónico", "Soporte de catálogo, pagos y despacho de la tienda"));
        repository.save(new Servicio("Marketing digital", "Marketing", "Campañas, redes sociales y posicionamiento"));
    }
}
