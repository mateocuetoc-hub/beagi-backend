package cl.mateocuetoc.beagibackend.controller;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import cl.mateocuetoc.beagibackend.model.SolicitudTaza;
import cl.mateocuetoc.beagibackend.repository.SolicitudTazaRepository;
import cl.mateocuetoc.beagibackend.service.DescargaSolicitudTazaService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SolicitudTazaAdminControllerIntegrationTest {

    private static final String RUTA = "/api/solicitudes-tazas";
    private static final String ADMIN = "admin-test";
    private static final String CLAVE = "ClaveTest123!";
    private static final String ID_IMAGEN = "pruebas/solicitudes/foto";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SolicitudTazaRepository repository;

    @MockitoBean
    private DescargaSolicitudTazaService descarga;

    @BeforeEach
    void limpiarSolicitudes() {
        repository.deleteAll();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "/1", "/1/imagen"})
    void consultarSinAutenticacionDevuelve401(String sufijo)
            throws Exception {

        mockMvc.perform(get(RUTA + sufijo))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(descarga);
    }

    @Test
    void administradorConsultaLasSolicitudesMasRecientesPrimero()
            throws Exception {

        guardarSolicitud("Primera");
        guardarSolicitud("Segunda");

        mockMvc.perform(get(RUTA)
                        .with(httpBasic(ADMIN, CLAVE)))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].nombreCliente").value("Segunda"))
                .andExpect(jsonPath("$[1].nombreCliente").value("Primera"))
                .andExpect(jsonPath("$[0].telefonoCliente")
                        .value("+56911112222"))
                .andExpect(jsonPath("$[0].imagenPublicId").doesNotExist())
                .andExpect(jsonPath("$[0].imagenFormato").doesNotExist());

        // El listado no descarga todas las fotografías.
        verifyNoInteractions(descarga);
    }

    @Test
    void administradorConsultaLosAjustesDeUnaSolicitud()
            throws Exception {

        SolicitudTaza solicitud = guardarSolicitud("Cliente prueba");

        mockMvc.perform(get(RUTA + "/{id}", solicitud.getId())
                        .with(httpBasic(ADMIN, CLAVE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(solicitud.getId().intValue()))
                .andExpect(jsonPath("$.nombreCliente")
                        .value("Cliente prueba"))
                .andExpect(jsonPath("$.observaciones")
                        .value("Fotografía centrada"))
                .andExpect(jsonPath("$.escala").value(1.25))
                .andExpect(jsonPath("$.posicionHorizontal").value(45.0))
                .andExpect(jsonPath("$.posicionVertical").value(-20.0))
                .andExpect(jsonPath("$.versionPlantilla")
                        .value("TAZA_11OZ_V1"))
                .andExpect(jsonPath("$.fechaCreacion").isString())
                .andExpect(jsonPath("$.imagenPublicId").doesNotExist());

        verifyNoInteractions(descarga);
    }

    @Test
    void administradorDescargaElOriginalSinModificarSusBytes()
            throws Exception {

        SolicitudTaza solicitud = guardarSolicitud("Cliente prueba");
        byte[] original = new byte[] {1, 2, 3, 4};

        when(descarga.descargar(ID_IMAGEN, "png"))
                .thenReturn(original);

        mockMvc.perform(get(RUTA + "/{id}/imagen", solicitud.getId())
                        .with(httpBasic(ADMIN, CLAVE)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(original))
                .andExpect(header().string(
                        HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(header().string(
                        HttpHeaders.CONTENT_DISPOSITION,
                        containsString(
                                "solicitud-taza-" + solicitud.getId() + ".png")));

        verify(descarga).descargar(ID_IMAGEN, "png");
        assertEquals(1, repository.count());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/999999999", "/999999999/imagen"})
    void solicitudInexistenteDevuelve404(String sufijo)
            throws Exception {

        mockMvc.perform(get(RUTA + sufijo)
                        .with(httpBasic(ADMIN, CLAVE)))
                .andExpect(status().isNotFound());

        verifyNoInteractions(descarga);
    }

    @Test
    void falloDeDescargaDevuelve502() throws Exception {
        SolicitudTaza solicitud = guardarSolicitud("Cliente prueba");

        when(descarga.descargar(ID_IMAGEN, "png"))
                .thenThrow(new IllegalStateException("Fallo simulado"));

        mockMvc.perform(get(RUTA + "/{id}/imagen", solicitud.getId())
                        .with(httpBasic(ADMIN, CLAVE)))
                .andExpect(status().isBadGateway());

        assertEquals(1, repository.count());
    }

    private SolicitudTaza guardarSolicitud(String nombre) {
        return repository.saveAndFlush(new SolicitudTaza(
                nombre,
                "+56911112222",
                "Fotografía centrada",
                ID_IMAGEN,
                "png",
                new BigDecimal("1.25"),
                new BigDecimal("45"),
                new BigDecimal("-20")));
    }
}