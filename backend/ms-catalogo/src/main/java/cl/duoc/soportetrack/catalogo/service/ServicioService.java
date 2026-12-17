package cl.duoc.soportetrack.catalogo.service;

import cl.duoc.soportetrack.catalogo.exception.ConflictoException;
import cl.duoc.soportetrack.catalogo.exception.RecursoNoEncontradoException;
import cl.duoc.soportetrack.catalogo.model.Servicio;
import cl.duoc.soportetrack.catalogo.repository.ServicioRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ServicioService {

    private final ServicioRepository repository;

    public ServicioService(ServicioRepository repository) {
        this.repository = repository;
    }

    // La app solo muestra los servicios activos
    public List<Servicio> listarActivos() {
        return repository.findByActivoTrueOrderByNombreAsc();
    }

    public Servicio buscarPorId(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el servicio " + id));
    }

    public Servicio crear(Servicio servicio) {
        if (repository.existsByNombreIgnoreCase(servicio.getNombre())) {
            throw new ConflictoException("Ya existe el servicio " + servicio.getNombre());
        }
        servicio.setId(null);
        return repository.save(servicio);
    }

    public Servicio actualizar(Long id, Servicio datos) {
        Servicio actual = buscarPorId(id);
        actual.setNombre(datos.getNombre());
        actual.setCategoria(datos.getCategoria());
        actual.setDescripcion(datos.getDescripcion());
        actual.setActivo(datos.isActivo());
        return repository.save(actual);
    }

    public void eliminar(Long id) {
        repository.delete(buscarPorId(id));
    }
}
