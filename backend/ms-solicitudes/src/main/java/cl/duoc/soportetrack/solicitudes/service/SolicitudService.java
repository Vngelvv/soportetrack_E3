package cl.duoc.soportetrack.solicitudes.service;

import cl.duoc.soportetrack.solicitudes.exception.ConflictoException;
import cl.duoc.soportetrack.solicitudes.exception.RecursoNoEncontradoException;
import cl.duoc.soportetrack.solicitudes.model.Solicitud;
import cl.duoc.soportetrack.solicitudes.repository.SolicitudRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SolicitudService {

    private static final List<String> ESTADOS = List.of(
            "Recibida", "En revisión", "Pendiente de información", "Asignada",
            "En proceso", "Resuelta", "Cerrada", "Cancelada"
    );

    private final SolicitudRepository repository;

    public SolicitudService(SolicitudRepository repository) {
        this.repository = repository;
    }

    // Sin filtros devuelve todas; con clienteCorreo o responsableCorreo, solo las que corresponden
    public List<Solicitud> listar(String clienteCorreo, String responsableCorreo) {
        if (clienteCorreo != null && !clienteCorreo.isBlank()) {
            return repository.findByClienteCorreoOrderByFechaActualizacionDesc(clienteCorreo);
        }
        if (responsableCorreo != null && !responsableCorreo.isBlank()) {
            return repository.findByResponsableCorreoOrderByFechaActualizacionDesc(responsableCorreo);
        }
        return repository.findAllByOrderByFechaActualizacionDesc();
    }

    public Solicitud buscarPorId(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la solicitud " + id));
    }

    public Solicitud buscarPorCodigo(String codigo) {
        return repository.findByCodigoIgnoreCase(codigo)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la solicitud " + codigo));
    }

    // Toda solicitud nueva comienza en "Recibida" y recibe su código correlativo
    @Transactional
    public Solicitud crear(Solicitud solicitud) {
        long ahora = System.currentTimeMillis();
        solicitud.setId(null);
        solicitud.setEstado("Recibida");
        solicitud.setCodigo("TEMP-" + ahora);
        if (solicitud.getFechaCreacion() == 0L) {
            solicitud.setFechaCreacion(ahora);
        }
        solicitud.setFechaActualizacion(solicitud.getFechaCreacion());
        Solicitud guardada = repository.save(solicitud);
        guardada.setCodigo(generarCodigo(guardada.getId()));
        return repository.save(guardada);
    }

    // La app envía la solicitud completa con los cambios (estado, prioridad, responsable...)
    public Solicitud actualizar(Long id, Solicitud datos) {
        Solicitud actual = buscarPorId(id);
        if (!ESTADOS.contains(datos.getEstado())) {
            throw new ConflictoException("Estado no válido: " + datos.getEstado());
        }
        actual.setTitulo(datos.getTitulo());
        actual.setDescripcion(datos.getDescripcion());
        actual.setCategoria(datos.getCategoria());
        actual.setPrioridad(datos.getPrioridad());
        actual.setServicio(datos.getServicio());
        actual.setSitioWeb(datos.getSitioWeb());
        actual.setEstado(datos.getEstado());
        actual.setResponsableCorreo(datos.getResponsableCorreo());
        actual.setResponsableNombre(datos.getResponsableNombre());
        actual.setFechaResolucion(datos.getFechaResolucion());
        actual.setSolucion(datos.getSolucion());
        actual.setConfirmacionCierre(datos.isConfirmacionCierre());
        actual.setMotivoCancelacion(datos.getMotivoCancelacion());
        actual.setFechaActualizacion(datos.getFechaActualizacion() > 0 ? datos.getFechaActualizacion() : System.currentTimeMillis());
        return repository.save(actual);
    }

    // Solo se pueden eliminar solicitudes que ya terminaron
    public void eliminar(Long id) {
        Solicitud solicitud = buscarPorId(id);
        if (!solicitud.getEstado().equals("Cerrada") && !solicitud.getEstado().equals("Cancelada")) {
            throw new ConflictoException("Solo se eliminan solicitudes cerradas o canceladas");
        }
        repository.delete(solicitud);
    }

    public static String generarCodigo(Long id) {
        return String.format("SOL-%04d", id);
    }
}
