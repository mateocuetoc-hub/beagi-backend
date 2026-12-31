package cl.mateocuetoc.beagibackend.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.util.LinkedMultiValueMap;

import cl.mateocuetoc.beagibackend.model.SolicitudTaza;
import cl.mateocuetoc.beagibackend.repository.SolicitudTazaRepository;
import cl.mateocuetoc.beagibackend.service.AlmacenamientoSolicitudTazaService;
import cl.mateocuetoc.beagibackend.service.AlmacenamientoSolicitudTazaService.ImagenSolicitudAlmacenada;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SolicitudTazaControllerIntegrationTest {

    private static final String RUTA = "/api/solicitudes-tazas";
    private static final String ID_IMAGEN = "pruebas/solicitudes/foto";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SolicitudTazaRepository repository;

    // Simulamos Cloudinary; las validaciones y la base H2 sí se ejecutan.
    @MockitoBean
    private AlmacenamientoSolicitudTazaService almacenamiento;

    @BeforeEach
    void limpiarSolicitudes() {
        repository.deleteAll();
    }

    @Test
    void crearSinAutenticacionGuardaFotoYAjustes() throws Exception {
        prepararSubida();

        mockMvc.perform(multipart(RUTA)
                        .file(crearImagen())
                        .params(datosValidos()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.fechaCreacion").isString())
                .andExpect(jsonPath("$.imagenPublicId").doesNotExist())
                .andExpect(jsonPath("$.imagenFormato").doesNotExist())
                .andExpect(jsonPath("$.imagenUrl").doesNotExist())
                .andExpect(jsonPath("$.telefonoCliente").doesNotExist());

        assertEquals(1, repository.count());

        SolicitudTaza guardada = repository.findAll().get(0);

        assertEquals("Cliente prueba", guardada.getNombreCliente());
        assertEquals("+56911112222", guardada.getTelefonoCliente());
        assertEquals("Fotografía centrada", guardada.getObservaciones());
        assertEquals(ID_IMAGEN, guardada.getImagenPublicId());
        assertEquals("png", guardada.getImagenFormato());

        assertEquals(
                new BigDecimal("1.250000"),
                guardada.getEscala());

        assertEquals(
                new BigDecimal("45.000000"),
                guardada.getPosicionHorizontal());

        assertEquals(
                new BigDecimal("-20.000000"),
                guardada.getPosicionVertical());

        assertEquals("TAZA_11OZ_V1", guardada.getVersionPlantilla());
        assertNotNull(guardada.getFechaCreacion());
    }

    @ParameterizedTest
    @CsvSource({"TAZA_11OZ_V1", "TAZA_11OZ_V2"})
    void guardaLaVersionExplicitaYConservaLaSolicitudAnterior(
            String versionPlantilla) throws Exception {
        prepararSubida();

        var anterior = repository.saveAndFlush(new SolicitudTaza(
                "Cliente anterior", "+56911112222", null,
                "pruebas/solicitudes/anterior", "png",
                new BigDecimal("1.25"), BigDecimal.ZERO, BigDecimal.ZERO));

        var datos = datosValidos();
        datos.set("versionPlantilla", versionPlantilla);

        mockMvc.perform(multipart(RUTA)
                        .file(crearImagen())
                        .params(datos))
                .andExpect(status().isCreated());

        assertEquals(2, repository.count());
        var nueva = repository.findAll().stream()
                .filter(solicitud -> !solicitud.getId().equals(anterior.getId()))
                .findFirst()
                .orElseThrow();

        assertEquals(versionPlantilla, nueva.getVersionPlantilla());
        assertEquals("TAZA_11OZ_V1", repository.findById(anterior.getId())
                .orElseThrow().getVersionPlantilla());
    }

    @ParameterizedTest
    @CsvSource({
            "nombreCliente, ''",
            "telefonoCliente, no-es-numero",
            "escala, 0.49",
            "escala, 3.01",
            "posicionHorizontal, -180.1",
            "posicionHorizontal, 180.1",
            "posicionVertical, -100.1",
            "posicionVertical, 100.1",
            "escala, NaN",
            "posicionHorizontal, Infinity",
            "posicionVertical, -Infinity",
            "escala,",
            "posicionHorizontal,",
            "posicionVertical,",
            "versionPlantilla, TAZA_11OZ_V3",
            "versionPlantilla, ''",
            "versionPlantilla, taza_11oz_v2",
            "versionPlantilla, ' TAZA_11OZ_V2 '"
    })
    void datosInvalidosDevuelven400SinSubirImagen(
            String campo,
            String valor) throws Exception {

        var datos = datosValidos();

        if (valor == null) {
            datos.remove(campo);
        } else {
            datos.set(campo, valor);
        }

        mockMvc.perform(multipart(RUTA)
                        .file(crearImagen())
                        .params(datos))
                .andExpect(status().isBadRequest());

        assertEquals(0, repository.count());
        verifyNoInteractions(almacenamiento);
    }

    @ParameterizedTest
    @CsvSource({
            "0.5, -180, -100",
            "3.0, 180, 100"
    })
    void limitesPermitidosGuardanLaSolicitud(
            String escala,
            String horizontal,
            String vertical) throws Exception {

        prepararSubida();

        var datos = datosValidos();
        datos.set("escala", escala);
        datos.set("posicionHorizontal", horizontal);
        datos.set("posicionVertical", vertical);

        mockMvc.perform(multipart(RUTA)
                        .file(crearImagen())
                        .params(datos))
                .andExpect(status().isCreated());

        assertEquals(1, repository.count());
    }

    @Test
    void imagenAusenteDevuelve400() throws Exception {
        mockMvc.perform(multipart(RUTA)
                        .params(datosValidos()))
                .andExpect(status().isBadRequest());

        assertEquals(0, repository.count());
        verifyNoInteractions(almacenamiento);
    }

    @Test
    void imagenVaciaDevuelve400() throws Exception {
        comprobarImagenRechazada(new MockMultipartFile(
                "imagen", "foto.png", "image/png", new byte[0]));
    }

    @Test
    void formatoNoPermitidoDevuelve400() throws Exception {
        comprobarImagenRechazada(new MockMultipartFile(
                "imagen", "documento.pdf", "application/pdf",
                new byte[] {1, 2, 3}));
    }

    @Test
    void imagenMayorAOchoMbDevuelve400() throws Exception {
        comprobarImagenRechazada(new MockMultipartFile(
                "imagen", "foto.png", "image/png",
                new byte[8 * 1024 * 1024 + 1]));
    }

    @Test
    void falloDeAlmacenamientoDevuelve502SinGuardar() throws Exception {
        when(almacenamiento.subirImagen(any()))
                .thenThrow(new IllegalStateException("Fallo simulado"));

        mockMvc.perform(multipart(RUTA)
                        .file(crearImagen())
                        .params(datosValidos()))
                .andExpect(status().isBadGateway());

        assertEquals(0, repository.count());
    }

    @Test
    void consultarSolicitudesSinAutenticacionDevuelve401() throws Exception {
        mockMvc.perform(get(RUTA))
                .andExpect(status().isUnauthorized());
    }

    private void comprobarImagenRechazada(
            MockMultipartFile imagen) throws Exception {

        mockMvc.perform(multipart(RUTA)
                        .file(imagen)
                        .params(datosValidos()))
                .andExpect(status().isBadRequest());

        assertEquals(0, repository.count());
        verifyNoInteractions(almacenamiento);
    }

    private void prepararSubida() {
        when(almacenamiento.subirImagen(any()))
                .thenReturn(new ImagenSolicitudAlmacenada(
                        ID_IMAGEN, "png"));
    }

    private MockMultipartFile crearImagen() {
        return new MockMultipartFile(
                "imagen", "foto.png", "image/png",
                new byte[] {1, 2, 3});
    }

    private LinkedMultiValueMap<String, String> datosValidos() {
        var datos = new LinkedMultiValueMap<String, String>();

        datos.add("nombreCliente", " Cliente prueba ");
        datos.add("telefonoCliente", "+56911112222");
        datos.add("observaciones", " Fotografía centrada ");
        datos.add("escala", "1.25");
        datos.add("posicionHorizontal", "45");
        datos.add("posicionVertical", "-20");

        return datos;
    }
}