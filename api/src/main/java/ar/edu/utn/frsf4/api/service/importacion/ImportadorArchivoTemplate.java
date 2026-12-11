package ar.edu.utn.frsf4.api.service.importacion;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * Patrón de comportamiento Template Method: define el esqueleto del algoritmo
 * de importación masiva desde archivos externos, delegando en las subclases
 * el parseo específico del formato y el procesamiento de negocio.
 *
 * @param <T> Tipo de cada registro parseado del archivo.
 * @param <R> Tipo del resumen de resultado retornado tras procesar los registros.
 */
public abstract class ImportadorArchivoTemplate<T, R> {

    /**
     * Método plantilla que fija el flujo estándar de importación.
     */
    public final R ejecutarImportacion(MultipartFile archivo) {
        validarArchivo(archivo);

        List<T> registros;
        try (InputStream flujo = archivo.getInputStream()) {
            registros = parsearArchivo(flujo);
        } catch (IOException e) {
            throw new IllegalArgumentException("No se pudo leer el archivo seleccionado.");
        }

        validarRegistros(registros);
        return procesarRegistros(registros);
    }

    protected void validarArchivo(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException("Debe seleccionar un archivo CSV válido y con contenido.");
        }
    }

    protected abstract List<T> parsearArchivo(InputStream flujo) throws IOException;

    protected void validarRegistros(List<T> registros) {
        if (registros == null || registros.isEmpty()) {
            throw new IllegalArgumentException("El archivo no contiene registros de candidatos para importar.");
        }
    }

    protected abstract R procesarRegistros(List<T> registros);
}
