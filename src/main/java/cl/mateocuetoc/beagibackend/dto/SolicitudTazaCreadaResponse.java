package cl.mateocuetoc.beagibackend.dto;

import java.time.Instant;

// Comprobante enviado al cliente al guardar su personalización.
public record SolicitudTazaCreadaResponse(
        Long id,
        Instant fechaCreacion) {
}