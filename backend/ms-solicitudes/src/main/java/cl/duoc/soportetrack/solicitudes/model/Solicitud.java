package cl.duoc.soportetrack.solicitudes.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Entidad (tabla "solicitudes"). Las fechas se guardan en milisegundos, igual que en Room.
@Entity
@Table(name = "solicitudes")
public class Solicitud {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // SOL-0001, SOL-0002... lo genera el servicio al guardar
    @Column(unique = true)
    private String codigo;

    @NotBlank(message = "Falta el correo del cliente")
    @Email(message = "El correo del cliente no es válido")
    private String clienteCorreo;

    @NotBlank(message = "Falta el nombre del cliente")
    private String clienteNombre;

    private String empresa = "";

    @NotBlank(message = "El título es obligatorio")
    @Size(min = 5, max = 60, message = "El título debe tener entre 5 y 60 caracteres")
    private String titulo;

    @NotBlank(message = "La descripción es obligatoria")
    @Size(min = 15, max = 500, message = "La descripción debe tener entre 15 y 500 caracteres")
    @Column(length = 500)
    private String descripcion;

    @NotBlank(message = "La categoría es obligatoria")
    private String categoria;

    private String prioridad = "";

    @NotBlank(message = "El servicio es obligatorio")
    private String servicio;

    private String sitioWeb = "";
    private String estado = "Recibida";
    private String responsableCorreo = "";
    private String responsableNombre = "";
    private long fechaCreacion;
    private long fechaActualizacion;
    private long fechaResolucion;

    @Column(length = 500)
    private String solucion = "";

    private boolean confirmacionCierre = false;
    private String motivoCancelacion = "";

    public Solicitud() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }

    public String getClienteCorreo() { return clienteCorreo; }
    public void setClienteCorreo(String clienteCorreo) { this.clienteCorreo = clienteCorreo; }

    public String getClienteNombre() { return clienteNombre; }
    public void setClienteNombre(String clienteNombre) { this.clienteNombre = clienteNombre; }

    public String getEmpresa() { return empresa; }
    public void setEmpresa(String empresa) { this.empresa = empresa; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }

    public String getPrioridad() { return prioridad; }
    public void setPrioridad(String prioridad) { this.prioridad = prioridad; }

    public String getServicio() { return servicio; }
    public void setServicio(String servicio) { this.servicio = servicio; }

    public String getSitioWeb() { return sitioWeb; }
    public void setSitioWeb(String sitioWeb) { this.sitioWeb = sitioWeb; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getResponsableCorreo() { return responsableCorreo; }
    public void setResponsableCorreo(String responsableCorreo) { this.responsableCorreo = responsableCorreo; }

    public String getResponsableNombre() { return responsableNombre; }
    public void setResponsableNombre(String responsableNombre) { this.responsableNombre = responsableNombre; }

    public long getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(long fechaCreacion) { this.fechaCreacion = fechaCreacion; }

    public long getFechaActualizacion() { return fechaActualizacion; }
    public void setFechaActualizacion(long fechaActualizacion) { this.fechaActualizacion = fechaActualizacion; }

    public long getFechaResolucion() { return fechaResolucion; }
    public void setFechaResolucion(long fechaResolucion) { this.fechaResolucion = fechaResolucion; }

    public String getSolucion() { return solucion; }
    public void setSolucion(String solucion) { this.solucion = solucion; }

    public boolean isConfirmacionCierre() { return confirmacionCierre; }
    public void setConfirmacionCierre(boolean confirmacionCierre) { this.confirmacionCierre = confirmacionCierre; }

    public String getMotivoCancelacion() { return motivoCancelacion; }
    public void setMotivoCancelacion(String motivoCancelacion) { this.motivoCancelacion = motivoCancelacion; }
}
