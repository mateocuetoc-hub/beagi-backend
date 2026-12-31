package cl.mateocuetoc.beagibackend.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "solicitud_taza")
public class SolicitudTaza {

    public static final String VERSION_PLANTILLA_V1 = "TAZA_11OZ_V1";
    public static final String VERSION_PLANTILLA_V2 = "TAZA_11OZ_V2";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nombreCliente;

    @Column(nullable = false, length = 30)
    private String telefonoCliente;

    @Column(length = 1000)
    private String observaciones;

    // Referencia interna del archivo original almacenado en Cloudinary.
    @JsonIgnore
    @Column(nullable = false, length = 500)
    private String imagenPublicId;

    @JsonIgnore
    @Column(nullable = false, length = 20)
    private String imagenFormato;

    @Column(nullable = false, precision = 10, scale = 6)
    private BigDecimal escala;

    @Column(nullable = false, precision = 10, scale = 6)
    private BigDecimal posicionHorizontal;

    @Column(nullable = false, precision = 10, scale = 6)
    private BigDecimal posicionVertical;

    // Identifica las reglas del visor utilizadas al crear la solicitud.
    @Column(nullable = false, length = 30, updatable = false)
    private String versionPlantilla;

    @Column(nullable = false, updatable = false)
    private Instant fechaCreacion;

    // Constructor requerido por JPA para recuperar registros.
    protected SolicitudTaza() {
    }

    public SolicitudTaza(
            String nombreCliente,
            String telefonoCliente,
            String observaciones,
            String imagenPublicId,
            String imagenFormato,
            BigDecimal escala,
            BigDecimal posicionHorizontal,
            BigDecimal posicionVertical) {
        this(nombreCliente, telefonoCliente, observaciones, imagenPublicId,
                imagenFormato, escala, posicionHorizontal, posicionVertical,
                VERSION_PLANTILLA_V1);
    }

    public SolicitudTaza(
            String nombreCliente,
            String telefonoCliente,
            String observaciones,
            String imagenPublicId,
            String imagenFormato,
            BigDecimal escala,
            BigDecimal posicionHorizontal,
            BigDecimal posicionVertical,
            String versionPlantilla) {

        this.nombreCliente = nombreCliente.strip();
        this.telefonoCliente = telefonoCliente.strip();

        this.observaciones = observaciones == null || observaciones.isBlank()
                ? null
                : observaciones.strip();

        this.imagenPublicId = imagenPublicId;
        this.imagenFormato = imagenFormato;
        this.escala = normalizarAjuste(escala);
        this.posicionHorizontal = normalizarAjuste(posicionHorizontal);
        this.posicionVertical = normalizarAjuste(posicionVertical);
        this.versionPlantilla = versionPlantilla;
        this.fechaCreacion = Instant.now();
    }

    // Mantiene los decimales coherentes con las columnas de la base.
    private static BigDecimal normalizarAjuste(BigDecimal valor) {
        return valor.setScale(6, RoundingMode.HALF_UP);
    }

    public Long getId() {
        return id;
    }

    public String getNombreCliente() {
        return nombreCliente;
    }

    public String getTelefonoCliente() {
        return telefonoCliente;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public String getImagenPublicId() {
        return imagenPublicId;
    }

    public String getImagenFormato() {
        return imagenFormato;
    }

    public BigDecimal getEscala() {
        return escala;
    }

    public BigDecimal getPosicionHorizontal() {
        return posicionHorizontal;
    }

    public BigDecimal getPosicionVertical() {
        return posicionVertical;
    }

    public String getVersionPlantilla() {
        return versionPlantilla;
    }

    public Instant getFechaCreacion() {
        return fechaCreacion;
    }
}
