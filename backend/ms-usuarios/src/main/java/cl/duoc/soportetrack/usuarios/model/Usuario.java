package cl.duoc.soportetrack.usuarios.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Entidad (tabla "usuarios"). Perfiles válidos: Cliente, Técnico, Coordinador, Administrador.
@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(min = 3, max = 60, message = "El nombre debe tener entre 3 y 60 caracteres")
    private String nombre;

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "El correo no tiene un formato válido")
    @Column(unique = true)
    private String correo;

    // WRITE_ONLY: se recibe en el JSON pero nunca se devuelve a la app
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres")
    private String clave;

    @NotBlank(message = "El perfil es obligatorio")
    @Pattern(regexp = "Cliente|Técnico|Coordinador|Administrador", message = "Perfil no válido")
    private String perfil;

    @NotBlank(message = "La empresa es obligatoria")
    private String empresa;

    private String telefono = "";

    private boolean activo = true;

    // Código de recuperación de contraseña (simulado). No se devuelve en las respuestas.
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String codigoRecuperacion = "";

    public Usuario() {
    }

    public Usuario(String nombre, String correo, String clave, String perfil, String empresa, String telefono) {
        this.nombre = nombre;
        this.correo = correo;
        this.clave = clave;
        this.perfil = perfil;
        this.empresa = empresa;
        this.telefono = telefono;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }

    public String getClave() { return clave; }
    public void setClave(String clave) { this.clave = clave; }

    public String getPerfil() { return perfil; }
    public void setPerfil(String perfil) { this.perfil = perfil; }

    public String getEmpresa() { return empresa; }
    public void setEmpresa(String empresa) { this.empresa = empresa; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }

    public String getCodigoRecuperacion() { return codigoRecuperacion; }
    public void setCodigoRecuperacion(String codigoRecuperacion) { this.codigoRecuperacion = codigoRecuperacion; }
}
