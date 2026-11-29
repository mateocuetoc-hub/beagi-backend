package cl.mateocuetoc.beagibackend.service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import org.springframework.stereotype.Service;

@Service
public class DescargaSolicitudTazaService {

    private static final int TAMANO_MAXIMO = 8 * 1024 * 1024;

    private final AlmacenamientoSolicitudTazaService almacenamiento;

    private final HttpClient clienteHttp = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    public DescargaSolicitudTazaService(
            AlmacenamientoSolicitudTazaService almacenamiento) {

        this.almacenamiento = almacenamiento;
    }

    public byte[] descargar(String publicId, String formato) {
        String url = almacenamiento.generarUrlTemporal(publicId, formato);

        HttpRequest peticion = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(30))
                .GET()
                .build();

        try {
            HttpResponse<byte[]> respuesta = clienteHttp.send(
                    peticion,
                    HttpResponse.BodyHandlers.ofByteArray());

            byte[] contenido = respuesta.body();

            if (respuesta.statusCode() != 200
                    || contenido.length == 0
                    || contenido.length > TAMANO_MAXIMO) {

                throw new IllegalStateException(
                        "No fue posible recuperar la imagen original.");
            }

            return contenido;

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "La descarga de la imagen fue interrumpida.",
                    exception);

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "No fue posible descargar la imagen.",
                    exception);
        }
    }
}