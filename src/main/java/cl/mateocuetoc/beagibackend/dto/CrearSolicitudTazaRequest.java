package cl.mateocuetoc.beagibackend.dto;

import java.math.BigDecimal;

import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Datos enviados por el cliente al solicitar una taza personalizada.
public record CrearSolicitudTazaRequest(

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 120, message = "El nombre admite hasta 120 caracteres")
        String nombreCliente,

        @NotBlank(message = "El teléfono es obligatorio")
        @Size(max = 30, message = "El teléfono admite hasta 30 caracteres")
        @Pattern(
                regexp = "\\+?[0-9][0-9 ()-]{6,28}",
                message = "Ingresa un teléfono válido")
        String telefonoCliente,

        @Size(max = 1000, message = "Las observaciones admiten hasta 1000 caracteres")
        String observaciones,

        @NotNull(message = "El tamaño del diseño es obligatorio")
        @DecimalMin(value = "0.5", message = "El tamaño mínimo es 50%")
        @DecimalMax(value = "3.0", message = "El tamaño máximo es 300%")
        BigDecimal escala,

        @NotNull(message = "La posición horizontal es obligatoria")
        @DecimalMin(value = "-180", message = "La posición horizontal mínima es -180°")
        @DecimalMax(value = "180", message = "La posición horizontal máxima es 180°")
        BigDecimal posicionHorizontal,

        @NotNull(message = "La posición vertical es obligatoria")
        @DecimalMin(value = "-100", message = "La posición vertical mínima es -100")
        @DecimalMax(value = "100", message = "La posición vertical máxima es 100")
        BigDecimal posicionVertical,

        @NotNull(message = "Debes seleccionar una imagen")
        MultipartFile imagen,

        String versionPlantilla) {
}