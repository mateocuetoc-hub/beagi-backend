package cl.mateocuetoc.beagibackend.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.validation.constraints.NotBlank;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.NotNull;

@Entity
public class Categoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El nombre de la categoria es obligatorio")
    private String nombre;

    // La sección de la categoría determina dónde aparecen sus productos.
    // ABRIGOS mantiene la clasificación de los registros actuales.
    @NotNull(message = "La sección es obligatoria")
    @Enumerated(EnumType.STRING)
    @Column(
            nullable = false,
            columnDefinition = "varchar(30) default 'ABRIGOS'")
    private SeccionCatalogo seccion = SeccionCatalogo.ABRIGOS;

    public Categoria() {
    }

    public Categoria(Long id, String nombre) {
        this.id = id;
        this.nombre = nombre;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public SeccionCatalogo getSeccion() {
        return seccion;
    }

    public void setSeccion(SeccionCatalogo seccion) {
        this.seccion = seccion;
    }
}