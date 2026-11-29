package cl.mateocuetoc.beagibackend.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import cl.mateocuetoc.beagibackend.dto.SolicitudTazaResponse;
import cl.mateocuetoc.beagibackend.model.SolicitudTaza;
import cl.mateocuetoc.beagibackend.repository.SolicitudTazaRepository;

@Service
public class ConsultaSolicitudTazaService {

    private final SolicitudTazaRepository repository;
    private final DescargaSolicitudTazaService descarga;

    public ConsultaSolicitudTazaService(
            SolicitudTazaRepository repository,
            DescargaSolicitudTazaService descarga) {

        this.repository = repository;
        this.descarga = descarga;
    }

    public record ImagenSolicitud(byte[] contenido, String formato) {
    }

    public List<SolicitudTazaResponse> listarRecientes() {
        return repository.findTop100ByOrderByFechaCreacionDescIdDesc()
                .stream()
                .map(SolicitudTazaResponse::desde)
                .toList();
    }

    public SolicitudTazaResponse obtener(Long id) {
        return SolicitudTazaResponse.desde(buscar(id));
    }

    public ImagenSolicitud obtenerImagen(Long id) {
        SolicitudTaza solicitud = buscar(id);

        try {
            byte[] contenido = descarga.descargar(
                    solicitud.getImagenPublicId(),
                    solicitud.getImagenFormato());

            return new ImagenSolicitud(
                    contenido,
                    solicitud.getImagenFormato());

        } catch (RuntimeException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "No fue posible recuperar la imagen de la solicitud.",
                    exception);
        }
    }

    private SolicitudTaza buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "La solicitud no existe."));
    }
}