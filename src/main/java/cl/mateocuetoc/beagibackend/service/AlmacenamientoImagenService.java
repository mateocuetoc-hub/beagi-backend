package cl.mateocuetoc.beagibackend.service;

import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;

@Service
public class AlmacenamientoImagenService {

    private static final long TAMANO_MAXIMO =
            8L * 1024L * 1024L;

    private static final Set<String> TIPOS_PERMITIDOS =
            Set.of(
                    "image/jpeg",
                    "image/png",
                    "image/webp");

    private final Cloudinary cloudinary;

    public AlmacenamientoImagenService(Cloudinary cloudinary) {
        this.cloudinary = cloudinary;
    }

    // Agrupa los datos necesarios para mostrar y gestionar una imagen.
    public record ImagenAlmacenada(String url, String publicId) {
    }

    public String subirImagen(MultipartFile archivo) {
        Map<?, ?> resultado = subirArchivo(
                archivo,
                "beagi/productos");

        return obtenerCampoObligatorio(resultado, "secure_url");
    }

    public ImagenAlmacenada subirDisenoTaza(MultipartFile archivo) {
        Map<?, ?> resultado = subirArchivo(
                archivo,
                "beagi/disenos-tazas");

        return new ImagenAlmacenada(
                obtenerCampoObligatorio(resultado, "secure_url"),
                obtenerCampoObligatorio(resultado, "public_id"));
    }

    // Centraliza la validación y la subida para ambos catálogos.
    private Map<?, ?> subirArchivo(
            MultipartFile archivo,
            String carpeta) {

        validarImagen(archivo);

        try {
            return cloudinary
                    .uploader()
                    .upload(
                            archivo.getBytes(),
                            ObjectUtils.asMap(
                                    "folder", carpeta,
                                    "resource_type", "image",
                                    "unique_filename", true,
                                    "overwrite", false));
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "No fue posible subir la imagen.",
                    exception);
        }
    }

    private String obtenerCampoObligatorio(
            Map<?, ?> resultado,
            String campo) {

        Object valor = resultado.get(campo);

        if (!(valor instanceof String texto) || texto.isBlank()) {
            throw new IllegalStateException(
                    "Cloudinary no devolvió el campo " + campo + ".");
        }

        return texto;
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
                            "invalidate", true));

            Object estado = resultado.get("result");

            if (!"ok".equals(estado) && !"not found".equals(estado)) {
                throw new IllegalStateException(
                        "Cloudinary no confirmó la eliminación.");
            }
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "No fue posible eliminar la imagen.",
                    exception);
        }
    }

    public void validarImagen(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException(
                    "Debes seleccionar una imagen.");
        }

        if (archivo.getSize() > TAMANO_MAXIMO) {
            throw new IllegalArgumentException(
                    "La imagen no puede superar los 8 MB.");
        }

        String tipoContenido = archivo.getContentType();

        if (tipoContenido == null
                || !TIPOS_PERMITIDOS.contains(
                        tipoContenido.toLowerCase(Locale.ROOT))) {

            throw new IllegalArgumentException(
                    "Solo se permiten imágenes JPG, PNG o WebP.");
        }
    }
}