package cl.mateocuetoc.beagibackend.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import cl.mateocuetoc.beagibackend.dto.CrearDisenoTazaRequest;
import cl.mateocuetoc.beagibackend.model.DisenoTaza;
import cl.mateocuetoc.beagibackend.repository.DisenoTazaRepository;
import cl.mateocuetoc.beagibackend.service.AlmacenamientoImagenService.ImagenAlmacenada;

@Service
public class DisenoTazaService {

    private final DisenoTazaRepository repository;
    private final AlmacenamientoImagenService almacenamiento;

    public DisenoTazaService(
            DisenoTazaRepository repository,
            AlmacenamientoImagenService almacenamiento) {

        this.repository = repository;
        this.almacenamiento = almacenamiento;
    }

    public List<DisenoTaza> listarPublicados() {
        return repository.findByActivoTrueOrderByIdDesc();
    }

    public DisenoTaza crear(CrearDisenoTazaRequest request) {
        try {
            almacenamiento.validarImagen(request.imagen());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    exception.getMessage(),
                    exception);
        }

        ImagenAlmacenada imagen;

        try {
            imagen = almacenamiento.subirDisenoTaza(request.imagen());
        } catch (RuntimeException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "No fue posible almacenar la imagen del diseño.",
                    exception);
        }

        DisenoTaza diseno = new DisenoTaza();
        diseno.setNombre(request.nombre().strip());
        diseno.setDescripcion(
                request.descripcion() == null
                        || request.descripcion().isBlank()
                        ? null
                        : request.descripcion().strip());
        diseno.setImagenUrl(imagen.url());
        diseno.setImagenPublicId(imagen.publicId());
        diseno.setActivo(true);

        try {
            // Confirma el guardado antes de dar por publicada la ficha.
            return repository.saveAndFlush(diseno);
        } catch (RuntimeException errorGuardado) {
            // Evita dejar una imagen sin ficha si falla la base de datos.
            try {
                almacenamiento.eliminarImagen(imagen.publicId());
            } catch (RuntimeException errorLimpieza) {
                errorGuardado.addSuppressed(errorLimpieza);
            }

            throw errorGuardado;
        }
    }
}