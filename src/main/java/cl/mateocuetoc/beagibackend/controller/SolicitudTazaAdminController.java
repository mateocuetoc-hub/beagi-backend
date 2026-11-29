package cl.mateocuetoc.beagibackend.controller;

import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import cl.mateocuetoc.beagibackend.dto.SolicitudTazaResponse;
import cl.mateocuetoc.beagibackend.service.ConsultaSolicitudTazaService;

@RestController
@RequestMapping("/api/solicitudes-tazas")
public class SolicitudTazaAdminController {

    private final ConsultaSolicitudTazaService service;

    public SolicitudTazaAdminController(
            ConsultaSolicitudTazaService service) {

        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<SolicitudTazaResponse>> listar() {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(service.listarRecientes());
    }

    @GetMapping("/{id}")
    public ResponseEntity<SolicitudTazaResponse> obtener(
            @PathVariable("id") Long id) {

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(service.obtener(id));
    }

    @GetMapping("/{id}/imagen")
    public ResponseEntity<byte[]> obtenerImagen(
            @PathVariable("id") Long id) {

        var imagen = service.obtenerImagen(id);

        MediaType tipo = switch (imagen.formato()) {
            case "jpg", "jpeg" -> MediaType.IMAGE_JPEG;
            case "png" -> MediaType.IMAGE_PNG;
            case "webp" -> MediaType.parseMediaType("image/webp");
            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "El formato de la imagen no es válido.");
        };

        String nombreArchivo =
                "solicitud-taza-" + id + "." + imagen.formato();

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(tipo)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(nombreArchivo)
                                .build()
                                .toString())
                .body(imagen.contenido());
    }
}