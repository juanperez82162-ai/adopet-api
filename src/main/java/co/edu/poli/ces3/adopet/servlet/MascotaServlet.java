package co.edu.poli.ces3.adopet.servlet;

import co.edu.poli.ces3.adopet.model.Mascota;
import co.edu.poli.ces3.adopet.service.MascotaService;
import co.edu.poli.ces3.adopet.util.JsonUtil;
import co.edu.poli.ces3.adopet.util.RecursoNoEncontradoException;
import com.google.gson.JsonParseException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;

@WebServlet("/api/mascotas/*")
public class MascotaServlet extends HttpServlet {

    private final MascotaService servicio = new MascotaService();

    @Override
    protected void doGet(HttpServletRequest solicitud, HttpServletResponse respuesta) throws IOException {
        try {
            String ruta = solicitud.getPathInfo();
            if (ruta == null || "/".equals(ruta)) {
                JsonUtil.escribirJson(respuesta, HttpServletResponse.SC_OK,
                        servicio.listar(solicitud.getParameter("estado")));
                return;
            }
            JsonUtil.escribirJson(respuesta, HttpServletResponse.SC_OK,
                    servicio.buscarPorId(obtenerId(ruta)));
        } catch (Exception error) {
            responderError(respuesta, error);
        }
    }

    @Override
    protected void doPost(HttpServletRequest solicitud, HttpServletResponse respuesta) throws IOException {
        try {
            validarRutaColeccion(solicitud);
            Mascota creada = servicio.crear(leerMascota(solicitud));
            JsonUtil.escribirJson(respuesta, HttpServletResponse.SC_CREATED, creada);
        } catch (Exception error) {
            responderError(respuesta, error);
        }
    }

    @Override
    protected void doPut(HttpServletRequest solicitud, HttpServletResponse respuesta) throws IOException {
        try {
            int id = obtenerId(solicitud.getPathInfo());
            Mascota actualizada = servicio.actualizar(id, leerMascota(solicitud));
            JsonUtil.escribirJson(respuesta, HttpServletResponse.SC_OK, actualizada);
        } catch (Exception error) {
            responderError(respuesta, error);
        }
    }

    @Override
    protected void doDelete(HttpServletRequest solicitud, HttpServletResponse respuesta) throws IOException {
        try {
            servicio.eliminar(obtenerId(solicitud.getPathInfo()));
            JsonUtil.escribirJson(respuesta, HttpServletResponse.SC_OK,
                    new MensajeJson("Mascota eliminada correctamente."));
        } catch (Exception error) {
            responderError(respuesta, error);
        }
    }

    private Mascota leerMascota(HttpServletRequest solicitud) throws IOException {
        return JsonUtil.GSON.fromJson(solicitud.getReader(), Mascota.class);
    }

    private int obtenerId(String ruta) {
        if (ruta == null || !ruta.matches("/\\d+")) {
            throw new IllegalArgumentException("La ruta debe incluir un id numérico válido.");
        }
        try {
            int id = Integer.parseInt(ruta.substring(1));
            if (id <= 0) {
                throw new IllegalArgumentException("El id debe ser mayor que cero.");
            }
            return id;
        } catch (NumberFormatException error) {
            throw new IllegalArgumentException("El id debe ser un número válido.", error);
        }
    }

    private void validarRutaColeccion(HttpServletRequest solicitud) {
        String ruta = solicitud.getPathInfo();
        if (ruta != null && !"/".equals(ruta)) {
            throw new IllegalArgumentException("La operación debe usar la ruta /api/mascotas.");
        }
    }

    private void responderError(HttpServletResponse respuesta, Exception error) throws IOException {
        if (error instanceof RecursoNoEncontradoException) {
            JsonUtil.responderError(respuesta, HttpServletResponse.SC_NOT_FOUND, error.getMessage());
        } else if (error instanceof IllegalArgumentException || error instanceof JsonParseException) {
            JsonUtil.responderError(respuesta, HttpServletResponse.SC_BAD_REQUEST, error.getMessage());
        } else {
            getServletContext().log("Error inesperado al procesar una solicitud de mascotas.", error);
            String mensaje = error instanceof SQLException
                    ? "Ocurrió un error al acceder a la base de datos."
                    : "Ocurrió un error interno.";
            JsonUtil.responderError(respuesta, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, mensaje);
        }
    }

    private record MensajeJson(String mensaje) {
    }
}
