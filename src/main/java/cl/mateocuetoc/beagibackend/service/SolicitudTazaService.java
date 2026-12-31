package cl.mateocuetoc.beagibackend.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import cl.mateocuetoc.beagibackend.dto.CrearSolicitudTazaRequest;
import cl.mateocuetoc.beagibackend.dto.SolicitudTazaCreadaResponse;
import cl.mateocuetoc.beagibackend.model.SolicitudTaza;
import cl.mateocuetoc.beagibackend.repository.SolicitudTazaRepository;
import cl.mateocuetoc.beagibackend.service.AlmacenamientoSolicitudTazaService.ImagenSolicitudAlmacenada;

@Service
public class SolicitudTazaService {

    private final SolicitudTazaRepository repository;
    private final AlmacenamientoImagenService validacionImagenes;
    private final AlmacenamientoSolicitudTazaService almacenamiento;

    public SolicitudTazaService(
            SolicitudTazaRepository repository,
            AlmacenamientoImagenService validacionImagenes,
            AlmacenamientoSolicitudTazaService almacenamiento) {

        this.repository = repository;
        this.validacionImagenes = validacionImagenes;
        this.almacenamiento = almacenamiento;
    }

    public SolicitudTazaCreadaResponse crear(CrearSolicitudTazaRequest request) {
        String versionPlantilla = request.versionPlantilla();

        if (versionPlantilla == null) {
            versionPlantilla = SolicitudTaza.VERSION_PLANTILLA_V1;
        } else if (!SolicitudTaza.VERSION_PLANTILLA_V1.equals(versionPlantilla)
                && !SolicitudTaza.VERSION_PLANTILLA_V2.equals(versionPlantilla)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "versionPlantilla debe ser TAZA_11OZ_V1 o TAZA_11OZ_V2.");
        }

        // Validamos antes de enviar el archivo a Cloudinary.
        try {
            validacionImagenes.validarImagen(request.imagen());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    exception.getMessage(),
                    exception);
        }

        ImagenSolicitudAlmacenada imagen;

        try {
            imagen = almacenamiento.subirImagen(request.imagen());
        } catch (RuntimeException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "No fue posible almacenar la foto de la solicitud.",
                    exception);
        }

        try {
            SolicitudTaza solicitud = new SolicitudTaza(
                    request.nombreCliente(),
                    request.telefonoCliente(),
                    request.observaciones(),
                    imagen.publicId(),
                    imagen.formato(),
                    request.escala(),
                    request.posicionHorizontal(),
                    request.posicionVertical(),
                    versionPlantilla);

            SolicitudTaza guardada = repository.saveAndFlush(solicitud);

            return new SolicitudTazaCreadaResponse(
                    guardada.getId(),
                    guardada.getFechaCreacion());

        } catch (RuntimeException errorGuardado) {
            // Si falla la base, intentamos retirar la foto ya subida.
            try {
                almacenamiento.eliminarImagen(imagen.publicId());
            } catch (RuntimeException errorLimpieza) {
                errorGuardado.addSuppressed(errorLimpieza);
            }

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "No fue posible guardar la solicitud. Intenta nuevamente.",
                    errorGuardado);
        }
    }
}
