package co.edu.poli.ces3.adopet.servlet;

import co.edu.poli.ces3.adopet.model.Perfil;
import co.edu.poli.ces3.adopet.service.PerfilService;
import co.edu.poli.ces3.adopet.util.JsonUtil;
import co.edu.poli.ces3.adopet.util.RecursoNoEncontradoException;
import com.google.gson.JsonParseException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;

@WebServlet("/api/perfiles/*")
public class PerfilServlet extends HttpServlet {

    private final PerfilService servicio = new PerfilService();

    @Override
    protected void doGet(HttpServletRequest solicitud, HttpServletResponse respuesta) throws IOException {
        try {
            String ruta = solicitud.getPathInfo();
            if (ruta == null || "/".equals(ruta)) {
                JsonUtil.escribirJson(respuesta, HttpServletResponse.SC_OK, servicio.listar());
                return;
            }
            JsonUtil.escribirJson(respuesta, HttpServletResponse.SC_OK, servicio.buscarPorId(obtenerId(ruta)));
        } catch (Exception error) {
            responderError(respuesta, error);
        }
    }

    @Override
    protected void doPost(HttpServletRequest solicitud, HttpServletResponse respuesta) throws IOException {
        try {
            validarRutaColeccion(solicitud);
            Perfil creado = servicio.crear(leerPerfil(solicitud));
            JsonUtil.escribirJson(respuesta, HttpServletResponse.SC_CREATED, creado);
        } catch (Exception error) {
            responderError(respuesta, error);
        }
    }

    @Override
    protected void doPut(HttpServletRequest solicitud, HttpServletResponse respuesta) throws IOException {
        try {
            int id = obtenerId(solicitud.getPathInfo());
            Perfil actualizado = servicio.actualizar(id, leerPerfil(solicitud));
            JsonUtil.escribirJson(respuesta, HttpServletResponse.SC_OK, actualizado);
        } catch (Exception error) {
            responderError(respuesta, error);
        }
    }

    @Override
    protected void doDelete(HttpServletRequest solicitud, HttpServletResponse respuesta) throws IOException {
        try {
            servicio.eliminar(obtenerId(solicitud.getPathInfo()));
            JsonUtil.escribirJson(respuesta, HttpServletResponse.SC_OK,
                    new MensajeJson("Perfil eliminado correctamente."));
        } catch (Exception error) {
            responderError(respuesta, error);
        }
    }

    private Perfil leerPerfil(HttpServletRequest solicitud) throws IOException {
        return JsonUtil.GSON.fromJson(solicitud.getReader(), Perfil.class);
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
            throw new IllegalArgumentException("La operación debe usar la ruta /api/perfiles.");
        }
    }

    private void responderError(HttpServletResponse respuesta, Exception error) throws IOException {
        if (error instanceof RecursoNoEncontradoException) {
            JsonUtil.responderError(respuesta, HttpServletResponse.SC_NOT_FOUND, error.getMessage());
        } else if (error instanceof IllegalArgumentException || error instanceof JsonParseException) {
            JsonUtil.responderError(respuesta, HttpServletResponse.SC_BAD_REQUEST, error.getMessage());
        } else {
            getServletContext().log("Error inesperado al procesar una solicitud de perfiles.", error);
            String mensaje = error instanceof SQLException
                    ? "Ocurrió un error al acceder a la base de datos."
                    : "Ocurrió un error interno.";
            JsonUtil.responderError(respuesta, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, mensaje);
        }
    }

    private record MensajeJson(String mensaje) {
    }
}
