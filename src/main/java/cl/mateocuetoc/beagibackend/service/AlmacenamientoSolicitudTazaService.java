package cl.mateocuetoc.beagibackend.service;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;

@Service
public class AlmacenamientoSolicitudTazaService {

    private static final String TIPO = "authenticated";

    private static final List<String> FORMATOS_PERMITIDOS =
            List.of("jpg", "jpeg", "png", "webp");

    private final Cloudinary cloudinary;
    private final AlmacenamientoImagenService validacionImagenes;

    public AlmacenamientoSolicitudTazaService(
            Cloudinary cloudinary,
            AlmacenamientoImagenService validacionImagenes) {

        this.cloudinary = cloudinary;
        this.validacionImagenes = validacionImagenes;
    }

    // Referencia necesaria para guardar y recuperar el archivo.
    public record ImagenSolicitudAlmacenada(
            String publicId,
            String formato) {
    }

    public ImagenSolicitudAlmacenada subirImagen(MultipartFile archivo) {
        // Reutilizamos las reglas existentes: JPG, PNG o WebP, hasta 8 MB.
        validacionImagenes.validarImagen(archivo);

        String publicId = null;

        try {
            Map<?, ?> resultado = cloudinary.uploader().upload(
                    archivo.getBytes(),
                    ObjectUtils.asMap(
                            "folder", "beagi/solicitudes-tazas",
                            "resource_type", "image",
                            "type", TIPO,
                            "allowed_formats", FORMATOS_PERMITIDOS,
                            "unique_filename", true,
                            "overwrite", false));

            publicId = obtenerCampoObligatorio(resultado, "public_id");

            String formato = obtenerCampoObligatorio(resultado, "format")
                    .toLowerCase(Locale.ROOT);

            if (!FORMATOS_PERMITIDOS.contains(formato)) {
                throw new IllegalStateException(
                        "Cloudinary devolvió un formato no permitido.");
            }

            return new ImagenSolicitudAlmacenada(publicId, formato);

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "No fue posible subir la foto de la solicitud.",
                    exception);

        } catch (RuntimeException exception) {
            // Si la respuesta quedó incompleta, intentamos retirar el archivo.
            if (publicId != null) {
                try {
                    eliminarImagen(publicId);
                } catch (RuntimeException errorLimpieza) {
                    exception.addSuppressed(errorLimpieza);
                }
            }

            throw exception;
        }
    }

    public void eliminarImagen(String publicId) {
        if (publicId == null || publicId.isBlank()) {
            throw new IllegalArgumentException(
                    "El identificador de la imagen es obligatorio.");
        }

        try {
            Map<?, ?> resultado = cloudinary.uploader().destroy(
                    publicId,
                    ObjectUtils.asMap(
                            "resource_type", "image",
                            "type", TIPO,
                            "invalidate", true));

            Object estado = resultado == null
                    ? null
                    : resultado.get("result");

            if (!"ok".equals(estado) && !"not found".equals(estado)) {
                throw new IllegalStateException(
                        "Cloudinary no confirmó la eliminación.");
            }

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "No fue posible eliminar la foto de la solicitud.",
                    exception);
        }
    }

    // Genera acceso temporal para la consulta administrativa.
    public String generarUrlTemporal(String publicId, String formato) {
        if (publicId == null || publicId.isBlank()
                || !FORMATOS_PERMITIDOS.contains(formato)) {

            throw new IllegalArgumentException(
                    "La referencia de la imagen no es válida.");
        }

        try {
            return cloudinary.privateDownload(
                    publicId,
                    formato,
                    Map.<String, Object>of(
                            "resource_type", "image",
                            "type", TIPO,
                            "attachment", false,
                            "expires_at", Instant.now()
                                    .plusSeconds(300)
                                    .getEpochSecond()));

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "No fue posible preparar el acceso a la foto.",
                    exception);
        }
    }

    private String obtenerCampoObligatorio(Map<?, ?> resultado, String campo) {
        Object valor = resultado == null ? null : resultado.get(campo);

        if (!(valor instanceof String texto) || texto.isBlank()) {
            throw new IllegalStateException(
                    "Cloudinary no devolvió el campo " + campo + ".");
        }

        return texto;
    }
}