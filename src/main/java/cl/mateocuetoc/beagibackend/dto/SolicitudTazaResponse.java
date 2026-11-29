package cl.mateocuetoc.beagibackend.dto;

import java.math.BigDecimal;
import java.time.Instant;

import cl.mateocuetoc.beagibackend.model.SolicitudTaza;

public record SolicitudTazaResponse(
        Long id,
        String nombreCliente,
        String telefonoCliente,
        String observaciones,
        BigDecimal escala,
        BigDecimal posicionHorizontal,
        BigDecimal posicionVertical,
        String versionPlantilla,
        Instant fechaCreacion) {

    // Solo incluye los datos que necesita el panel administrativo.
    public static SolicitudTazaResponse desde(SolicitudTaza solicitud) {
        return new SolicitudTazaResponse(
                solicitud.getId(),
                solicitud.getNombreCliente(),
                solicitud.getTelefonoCliente(),
                solicitud.getObservaciones(),
                solicitud.getEscala(),
                solicitud.getPosicionHorizontal(),
                solicitud.getPosicionVertical(),
                solicitud.getVersionPlantilla(),
                solicitud.getFechaCreacion());
    }
}