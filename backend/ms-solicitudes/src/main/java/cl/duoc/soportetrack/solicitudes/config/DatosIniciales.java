package cl.duoc.soportetrack.solicitudes.config;

import cl.duoc.soportetrack.solicitudes.model.Solicitud;
import cl.duoc.soportetrack.solicitudes.repository.SolicitudRepository;
import cl.duoc.soportetrack.solicitudes.service.SolicitudService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

// Solicitudes ficticias de demostración (solo si la tabla está vacía)
@Component
public class DatosIniciales implements CommandLineRunner {

    private static final long HORA = 60L * 60L * 1000L;

    private final SolicitudRepository repository;

    public DatosIniciales(SolicitudRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        long ahora = System.currentTimeMillis();

        guardar(nueva("cliente1@demo.test", "Camila Cliente", "Panadería Ficticia SpA",
                "Formulario de contacto no envía",
                "El formulario de contacto del sitio muestra un error al presionar Enviar.",
                "Incidente técnico", "", "Sitio web corporativo", "https://panaderia.demo.test",
                "Recibida", "", "", ahora - 72L * HORA, ahora - 72L * HORA));

        guardar(nueva("cliente2@demo.test", "Diego Cliente", "Ferretería Demo Ltda.",
                "Crear casilla de correo nueva",
                "Necesitamos una casilla para el área de ventas con reenvío a gerencia.",
                "Soporte de correo", "Media", "Correo corporativo", "",
                "Pendiente de información", "", "", ahora - 5L * HORA, ahora - 4L * HORA));

        Solicitud resuelta = nueva("cliente1@demo.test", "Camila Cliente", "Panadería Ficticia SpA",
                "Actualizar banner de temporada",
                "Cambiar el banner principal de la portada por la promoción de invierno.",
                "Mantenimiento web", "Baja", "Sitio web corporativo", "",
                "Resuelta", "tecnico1@demo.test", "Tomás Técnico", ahora - 30L * HORA, ahora - 2L * HORA);
        resuelta.setSolucion("Banner reemplazado y verificado en versión móvil y escritorio.");
        resuelta.setFechaResolucion(ahora - 2L * HORA);
        guardar(resuelta);
    }

    private void guardar(Solicitud s) {
        s.setCodigo("TEMP-" + System.nanoTime());
        Solicitud guardada = repository.save(s);
        guardada.setCodigo(SolicitudService.generarCodigo(guardada.getId()));
        repository.save(guardada);
    }

    private Solicitud nueva(String correo, String nombre, String empresa, String titulo, String descripcion,
                            String categoria, String prioridad, String servicio, String sitio, String estado,
                            String respCorreo, String respNombre, long creada, long actualizada) {
        Solicitud s = new Solicitud();
        s.setClienteCorreo(correo);
        s.setClienteNombre(nombre);
        s.setEmpresa(empresa);
        s.setTitulo(titulo);
        s.setDescripcion(descripcion);
        s.setCategoria(categoria);
        s.setPrioridad(prioridad);
        s.setServicio(servicio);
        s.setSitioWeb(sitio);
        s.setEstado(estado);
        s.setResponsableCorreo(respCorreo);
        s.setResponsableNombre(respNombre);
        s.setFechaCreacion(creada);
        s.setFechaActualizacion(actualizada);
        return s;
    }
}
