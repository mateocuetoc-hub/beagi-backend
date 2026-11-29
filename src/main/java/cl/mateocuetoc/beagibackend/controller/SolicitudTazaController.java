package cl.mateocuetoc.beagibackend.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl.mateocuetoc.beagibackend.dto.CrearSolicitudTazaRequest;
import cl.mateocuetoc.beagibackend.dto.SolicitudTazaCreadaResponse;
import cl.mateocuetoc.beagibackend.service.SolicitudTazaService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/solicitudes-tazas")
public class SolicitudTazaController {

    private final SolicitudTazaService service;

    public SolicitudTazaController(SolicitudTazaService service) {
        this.service = service;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<SolicitudTazaCreadaResponse> crear(
            @Valid @ModelAttribute CrearSolicitudTazaRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(service.crear(request));
    }
}
