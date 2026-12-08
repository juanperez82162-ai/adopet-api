package co.edu.poli.ces3.adopet.servlet;

import co.edu.poli.ces3.adopet.model.Usuario;
import co.edu.poli.ces3.adopet.service.UsuarioService;
import co.edu.poli.ces3.adopet.util.JsonUtil;
import co.edu.poli.ces3.adopet.util.RecursoNoEncontradoException;
import com.google.gson.JsonParseException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@WebServlet("/api/usuarios/*")
public class UsuarioServlet extends HttpServlet {

    private final UsuarioService servicio = new UsuarioService();

    @Override
    protected void doGet(HttpServletRequest solicitud, HttpServletResponse respuesta) throws IOException {
        try {
            String ruta = solicitud.getPathInfo();
            if (ruta == null || "/".equals(ruta)) {
                List<UsuarioRespuesta> usuarios = servicio.listar().stream()
                        .map(this::convertirRespuesta)
                        .toList();
                JsonUtil.escribirJson(respuesta, HttpServletResponse.SC_OK, usuarios);
                return;
            }
            JsonUtil.escribirJson(respuesta, HttpServletResponse.SC_OK,
                    convertirRespuesta(servicio.buscarPorId(obtenerId(ruta))));
        } catch (Exception error) {
            responderError(respuesta, error);
        }
    }

    @Override
    protected void doPost(HttpServletRequest solicitud, HttpServletResponse respuesta) throws IOException {
        try {
            validarRutaColeccion(solicitud);
            Usuario creado = servicio.crear(leerUsuario(solicitud));
            JsonUtil.escribirJson(respuesta, HttpServletResponse.SC_CREATED, convertirRespuesta(creado));
        } catch (Exception error) {
            responderError(respuesta, error);
        }
    }

    @Override
    protected void doPut(HttpServletRequest solicitud, HttpServletResponse respuesta) throws IOException {
        try {
            int id = obtenerId(solicitud.getPathInfo());
            Usuario actualizado = servicio.actualizar(id, leerUsuario(solicitud));
            JsonUtil.escribirJson(respuesta, HttpServletResponse.SC_OK, convertirRespuesta(actualizado));
        } catch (Exception error) {
            responderError(respuesta, error);
        }
    }

    @Override
    protected void doDelete(HttpServletRequest solicitud, HttpServletResponse respuesta) throws IOException {
        try {
            servicio.eliminar(obtenerId(solicitud.getPathInfo()));
            JsonUtil.escribirJson(respuesta, HttpServletResponse.SC_OK,
                    new MensajeJson("Usuario eliminado correctamente."));
        } catch (Exception error) {
            responderError(respuesta, error);
        }
    }

    private Usuario leerUsuario(HttpServletRequest solicitud) throws IOException {
        return JsonUtil.GSON.fromJson(solicitud.getReader(), Usuario.class);
    }

    private UsuarioRespuesta convertirRespuesta(Usuario usuario) {
        return new UsuarioRespuesta(
                usuario.getId(),
                usuario.getDocumento(),
                usuario.getPerfilId(),
                usuario.getNombres(),
                usuario.getApellidos(),
                usuario.getCorreo(),
                usuario.getTelefono(),
                usuario.getDireccion(),
                usuario.getFechaNacimiento(),
                usuario.getPerfilNombre(),
                usuario.getCreatedAt(),
                usuario.getUpdatedAt(),
                usuario.getDeletedAt());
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
            throw new IllegalArgumentException("La operación debe usar la ruta /api/usuarios.");
        }
    }

    private void responderError(HttpServletResponse respuesta, Exception error) throws IOException {
        if (error instanceof RecursoNoEncontradoException) {
            JsonUtil.responderError(respuesta, HttpServletResponse.SC_NOT_FOUND, error.getMessage());
        } else if (error instanceof IllegalArgumentException || error instanceof JsonParseException) {
            JsonUtil.responderError(respuesta, HttpServletResponse.SC_BAD_REQUEST, error.getMessage());
        } else {
            getServletContext().log("Error inesperado al procesar una solicitud de usuarios.", error);
            String mensaje = error instanceof SQLException
                    ? "Ocurrió un error al acceder a la base de datos."
                    : "Ocurrió un error interno.";
            JsonUtil.responderError(respuesta, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, mensaje);
        }
    }

    private record UsuarioRespuesta(
            int id,
            String documento,
            int perfilId,
            String nombres,
            String apellidos,
            String correo,
            String telefono,
            String direccion,
            LocalDate fechaNacimiento,
            String perfilNombre,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            LocalDateTime deletedAt) {
    }

    private record MensajeJson(String mensaje) {
    }
}
