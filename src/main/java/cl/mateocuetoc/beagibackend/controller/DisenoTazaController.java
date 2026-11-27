package cl.mateocuetoc.beagibackend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl.mateocuetoc.beagibackend.dto.CrearDisenoTazaRequest;
import cl.mateocuetoc.beagibackend.model.DisenoTaza;
import cl.mateocuetoc.beagibackend.service.DisenoTazaService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/disenos-tazas")
public class DisenoTazaController {

    private final DisenoTazaService service;

    public DisenoTazaController(DisenoTazaService service) {
        this.service = service;
    }

    @GetMapping
    public List<DisenoTaza> listarPublicados() {
        return service.listarPublicados();
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DisenoTaza> crear(
            @Valid @ModelAttribute CrearDisenoTazaRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(service.crear(request));
    }
}