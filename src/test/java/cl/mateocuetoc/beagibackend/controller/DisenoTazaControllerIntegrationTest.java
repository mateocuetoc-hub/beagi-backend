package cl.mateocuetoc.beagibackend.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import cl.mateocuetoc.beagibackend.model.DisenoTaza;
import cl.mateocuetoc.beagibackend.repository.DisenoTazaRepository;
import cl.mateocuetoc.beagibackend.service.AlmacenamientoImagenService;
import cl.mateocuetoc.beagibackend.service.AlmacenamientoImagenService.ImagenAlmacenada;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DisenoTazaControllerIntegrationTest {

    private static final String RUTA = "/api/disenos-tazas";
    private static final String ADMIN = "admin-test";
    private static final String CLAVE = "ClaveTest123!";
    private static final String URL_IMAGEN =
            "https://res.cloudinary.com/prueba/image/upload/v1/flores.png";
    private static final String ID_IMAGEN = "beagi/disenos-tazas/flores";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DisenoTazaRepository repository;

    @MockitoBean
    private AlmacenamientoImagenService almacenamientoImagenService;

    @BeforeEach
    void limpiarDisenos() {
        repository.deleteAll();
    }

    @Test
    void crearSinAutenticacionDevuelve401() throws Exception {
        mockMvc.perform(multipart(RUTA)
                        .file(crearImagen())
                        .param("nombre", "Flores"))
                .andExpect(status().isUnauthorized());

        assertEquals(0, repository.count());
        verifyNoInteractions(almacenamientoImagenService);
    }

    @Test
    void crearComoAdministradorGuardaLaFicha() throws Exception {
        when(almacenamientoImagenService.subirDisenoTaza(any()))
                .thenReturn(new ImagenAlmacenada(URL_IMAGEN, ID_IMAGEN));

        mockMvc.perform(multipart(RUTA)
                        .file(crearImagen())
                        .param("nombre", " Flores ")
                        .param("descripcion", " Diseño floral ")
                        .with(httpBasic(ADMIN, CLAVE)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nombre").value("Flores"))
                .andExpect(jsonPath("$.descripcion").value("Diseño floral"))
                .andExpect(jsonPath("$.imagenUrl").value(URL_IMAGEN))
                .andExpect(jsonPath("$.activo").value(true))
                .andExpect(jsonPath("$.imagenPublicId").doesNotExist());

        assertEquals(1, repository.count());

        DisenoTaza guardado = repository.findAll().get(0);
        assertEquals(ID_IMAGEN, guardado.getImagenPublicId());
    }

    @Test
    void listadoPublicoMuestraSoloDisenosActivos() throws Exception {
        guardarDiseno("Publicado", true);
        guardarDiseno("Oculto", false);

        mockMvc.perform(get(RUTA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nombre").value("Publicado"))
                .andExpect(jsonPath("$[0].imagenPublicId").doesNotExist());
    }

    @Test
    void nombreVacioDevuelve400AntesDeSubirLaImagen() throws Exception {
        mockMvc.perform(multipart(RUTA)
                        .file(crearImagen())
                        .param("nombre", "   ")
                        .with(httpBasic(ADMIN, CLAVE)))
                .andExpect(status().isBadRequest());

        assertEquals(0, repository.count());
        verifyNoInteractions(almacenamientoImagenService);
    }

    @Test
    void crearSinImagenDevuelve400() throws Exception {
        mockMvc.perform(multipart(RUTA)
                        .param("nombre", "Flores")
                        .with(httpBasic(ADMIN, CLAVE)))
                .andExpect(status().isBadRequest());

        assertEquals(0, repository.count());
        verifyNoInteractions(almacenamientoImagenService);
    }

    @Test
    void formatoInvalidoDevuelve400SinPublicar() throws Exception {
        doThrow(new IllegalArgumentException(
                "Solo se permiten imágenes JPG, PNG o WebP."))
                .when(almacenamientoImagenService)
                .validarImagen(any());

        MockMultipartFile archivo = new MockMultipartFile(
                "imagen", "documento.pdf", "application/pdf",
                new byte[] {1, 2, 3});

        mockMvc.perform(multipart(RUTA)
                        .file(archivo)
                        .param("nombre", "Flores")
                        .with(httpBasic(ADMIN, CLAVE)))
                .andExpect(status().isBadRequest());

        assertEquals(0, repository.count());
        verify(almacenamientoImagenService, never())
                .subirDisenoTaza(any());
    }

    @Test
    void falloDeCloudinaryDevuelve502SinGuardarLaFicha() throws Exception {
        when(almacenamientoImagenService.subirDisenoTaza(any()))
                .thenThrow(new IllegalStateException("Fallo simulado"));

        mockMvc.perform(multipart(RUTA)
                        .file(crearImagen())
                        .param("nombre", "Flores")
                        .with(httpBasic(ADMIN, CLAVE)))
                .andExpect(status().isBadGateway());

        assertEquals(0, repository.count());
    }

    private MockMultipartFile crearImagen() {
        return new MockMultipartFile(
                "imagen", "flores.png", "image/png",
                new byte[] {1, 2, 3});
    }

    private void guardarDiseno(String nombre, boolean activo) {
        DisenoTaza diseno = new DisenoTaza();
        diseno.setNombre(nombre);
        diseno.setImagenUrl(URL_IMAGEN);
        diseno.setImagenPublicId("pruebas/" + nombre);
        diseno.setActivo(activo);
        repository.saveAndFlush(diseno);
    }
}