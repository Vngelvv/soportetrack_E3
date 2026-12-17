package cl.duoc.soportetrack.usuarios.service;

import cl.duoc.soportetrack.usuarios.exception.ConflictoException;
import cl.duoc.soportetrack.usuarios.exception.NoAutorizadoException;
import cl.duoc.soportetrack.usuarios.exception.RecursoNoEncontradoException;
import cl.duoc.soportetrack.usuarios.model.Usuario;
import cl.duoc.soportetrack.usuarios.repository.UsuarioRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Random;

// Lógica de negocio de usuarios: el controlador solo recibe y responde
@Service
public class UsuarioService {

    private final UsuarioRepository repository;
    private final Random random = new Random();

    public UsuarioService(UsuarioRepository repository) {
        this.repository = repository;
    }

    public List<Usuario> listar(String perfil) {
        if (perfil == null || perfil.isBlank()) {
            return repository.findAll();
        }
        return repository.findByPerfil(perfil);
    }

    public Usuario buscarPorId(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario " + id));
    }

    // Registro (desde la app) o creación (desde el administrador)
    public Usuario crear(Usuario usuario) {
        if (repository.existsByCorreoIgnoreCase(usuario.getCorreo())) {
            throw new ConflictoException("Ya existe una cuenta con el correo " + usuario.getCorreo());
        }
        usuario.setId(null);
        usuario.setCorreo(usuario.getCorreo().trim().toLowerCase());
        usuario.setActivo(true);
        return repository.save(usuario);
    }

    // Modificar perfil: la contraseña solo cambia si viene escrita
    public Usuario actualizar(Long id, Usuario datos) {
        Usuario actual = buscarPorId(id);

        if (datos.getNombre() == null || datos.getNombre().trim().length() < 3) {
            throw new ConflictoException("El nombre debe tener al menos 3 caracteres");
        }
        if (datos.getCorreo() != null && !datos.getCorreo().equalsIgnoreCase(actual.getCorreo())
                && repository.existsByCorreoIgnoreCase(datos.getCorreo())) {
            throw new ConflictoException("Ya existe una cuenta con el correo " + datos.getCorreo());
        }

        actual.setNombre(datos.getNombre().trim());
        if (datos.getCorreo() != null && !datos.getCorreo().isBlank()) {
            actual.setCorreo(datos.getCorreo().trim().toLowerCase());
        }
        if (datos.getEmpresa() != null && !datos.getEmpresa().isBlank()) {
            actual.setEmpresa(datos.getEmpresa().trim());
        }
        if (datos.getTelefono() != null) {
            actual.setTelefono(datos.getTelefono().trim());
        }
        if (datos.getPerfil() != null && !datos.getPerfil().isBlank()) {
            actual.setPerfil(datos.getPerfil());
        }
        if (datos.getClave() != null && !datos.getClave().isBlank()) {
            if (datos.getClave().length() < 6) {
                throw new ConflictoException("La contraseña debe tener al menos 6 caracteres");
            }
            actual.setClave(datos.getClave());
        }
        actual.setActivo(datos.isActivo());
        return repository.save(actual);
    }

    public void eliminar(Long id) {
        Usuario usuario = buscarPorId(id);
        repository.delete(usuario);
    }

    public Usuario login(String correo, String clave) {
        Usuario usuario = repository.findByCorreoIgnoreCase(correo.trim())
                .orElseThrow(() -> new NoAutorizadoException("Correo o contraseña incorrectos"));
        if (!usuario.getClave().equals(clave)) {
            throw new NoAutorizadoException("Correo o contraseña incorrectos");
        }
        if (!usuario.isActivo()) {
            throw new NoAutorizadoException("La cuenta está desactivada");
        }
        return usuario;
    }

    // Genera un código de 6 dígitos. En un sistema real se enviaría por correo;
    // aquí se devuelve para mostrarlo como aviso simulado en la app.
    public String generarCodigoRecuperacion(String correo) {
        Usuario usuario = repository.findByCorreoIgnoreCase(correo.trim())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe una cuenta con ese correo"));
        String codigo = String.valueOf(100000 + random.nextInt(900000));
        usuario.setCodigoRecuperacion(codigo);
        repository.save(usuario);
        return codigo;
    }

    public void restablecerClave(String correo, String codigo, String nuevaClave) {
        Usuario usuario = repository.findByCorreoIgnoreCase(correo.trim())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe una cuenta con ese correo"));
        if (usuario.getCodigoRecuperacion() == null || usuario.getCodigoRecuperacion().isBlank()
                || !usuario.getCodigoRecuperacion().equals(codigo.trim())) {
            throw new ConflictoException("El código de recuperación no es válido");
        }
        usuario.setClave(nuevaClave);
        usuario.setCodigoRecuperacion("");
        repository.save(usuario);
    }
}
