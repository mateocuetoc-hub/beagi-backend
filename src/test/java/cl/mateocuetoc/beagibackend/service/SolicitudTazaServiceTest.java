package cl.mateocuetoc.beagibackend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import cl.mateocuetoc.beagibackend.dto.CrearSolicitudTazaRequest;
import cl.mateocuetoc.beagibackend.model.SolicitudTaza;
import cl.mateocuetoc.beagibackend.repository.SolicitudTazaRepository;
import cl.mateocuetoc.beagibackend.service.AlmacenamientoSolicitudTazaService.ImagenSolicitudAlmacenada;

class SolicitudTazaServiceTest {

    private static final String ID_IMAGEN = "pruebas/solicitudes/foto";

    private SolicitudTazaRepository repository;
    private AlmacenamientoSolicitudTazaService almacenamiento;
    private SolicitudTazaService service;
    private DataAccessResourceFailureException falloGuardado;

    @BeforeEach
    void prepararServicios() {
        repository = mock(SolicitudTazaRepository.class);

        var validacionImagenes = mock(
                AlmacenamientoImagenService.class);

        almacenamiento = mock(
                AlmacenamientoSolicitudTazaService.class);

        service = new SolicitudTazaService(
                repository,
                validacionImagenes,
                almacenamiento);

        // La subida funciona, pero simulamos una caída de la base.
        when(almacenamiento.subirImagen(any()))
                .thenReturn(new ImagenSolicitudAlmacenada(
                        ID_IMAGEN, "png"));

        falloGuardado = new DataAccessResourceFailureException(
                "Base de datos no disponible");

        when(repository.saveAndFlush(any(SolicitudTaza.class)))
                .thenThrow(falloGuardado);
    }

    @Test
    void falloDeGuardadoEliminaLaImagenSubida() {
        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.crear(crearSolicitud()));

        assertEquals(
                HttpStatus.SERVICE_UNAVAILABLE,
                error.getStatusCode());

        assertSame(falloGuardado, error.getCause());

        verify(almacenamiento).eliminarImagen(ID_IMAGEN);
    }

    @Test
    void falloDeLimpiezaConservaLaCausaOriginal() {
        var falloLimpieza = new IllegalStateException(
                "Cloudinary no está disponible");

        doThrow(falloLimpieza)
                .when(almacenamiento)
                .eliminarImagen(ID_IMAGEN);

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.crear(crearSolicitud()));

        assertEquals(
                HttpStatus.SERVICE_UNAVAILABLE,
                error.getStatusCode());

        assertSame(falloGuardado, error.getCause());

        // Conservamos ambos errores para poder diagnosticar el fallo.
        assertEquals(1, falloGuardado.getSuppressed().length);
        assertSame(
                falloLimpieza,
                falloGuardado.getSuppressed()[0]);

        verify(almacenamiento).eliminarImagen(ID_IMAGEN);
    }

    private CrearSolicitudTazaRequest crearSolicitud() {
        var imagen = new MockMultipartFile(
                "imagen",
                "foto.png",
                "image/png",
                new byte[] {1, 2, 3});

        return new CrearSolicitudTazaRequest(
                "Cliente prueba",
                "+56911112222",
                "Fotografía centrada",
                new BigDecimal("1.25"),
                new BigDecimal("45"),
                new BigDecimal("-20"),
                imagen,
                null);
    }
}