package cl.duoc.soportetrack.solicitudes.repository;

import cl.duoc.soportetrack.solicitudes.model.Solicitud;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SolicitudRepository extends JpaRepository<Solicitud, Long> {

    List<Solicitud> findByClienteCorreoOrderByFechaActualizacionDesc(String clienteCorreo);

    List<Solicitud> findByResponsableCorreoOrderByFechaActualizacionDesc(String responsableCorreo);

    List<Solicitud> findAllByOrderByFechaActualizacionDesc();

    Optional<Solicitud> findByCodigoIgnoreCase(String codigo);
}
