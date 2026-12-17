package cl.duoc.soportetrack.solicitudes;

import cl.duoc.soportetrack.solicitudes.exception.ConflictoException;
import cl.duoc.soportetrack.solicitudes.model.Solicitud;
import cl.duoc.soportetrack.solicitudes.repository.SolicitudRepository;
import cl.duoc.soportetrack.solicitudes.service.SolicitudService;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

// Pruebas del servicio con el repositorio simulado (Mockito)
class SolicitudServiceTest {

    private final SolicitudRepository repository = mock(SolicitudRepository.class);
    private final SolicitudService service = new SolicitudService(repository);

    @Test
    void generarCodigoRellenaConCeros() {
        assertEquals("SOL-0007", SolicitudService.generarCodigo(7L));
    }

    @Test
    void crearDejaLaSolicitudRecibidaYConCodigo() {
        when(repository.save(any(Solicitud.class))).thenAnswer(inv -> {
            Solicitud s = inv.getArgument(0);
            s.setId(12L);
            return s;
        });
        Solicitud nueva = new Solicitud();
        nueva.setEstado("Cerrada");

        Solicitud creada = service.crear(nueva);

        assertEquals("Recibida", creada.getEstado());
        assertEquals("SOL-0012", creada.getCodigo());
    }

    @Test
    void noSeEliminaUnaSolicitudActiva() {
        Solicitud activa = new Solicitud();
        activa.setEstado("En proceso");
        when(repository.findById(1L)).thenReturn(Optional.of(activa));

        assertThrows(ConflictoException.class, () -> service.eliminar(1L));
    }
}
