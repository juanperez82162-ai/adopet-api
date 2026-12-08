package co.edu.poli.ces3.adopet.repository;

import co.edu.poli.ces3.adopet.config.ConexionBD;
import co.edu.poli.ces3.adopet.model.SolicitudAdopcion;
import co.edu.poli.ces3.adopet.util.RecursoNoEncontradoException;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SolicitudAdopcionRepository {

    private static final String CONSULTA_BASE = """
            SELECT s.id, s.usuario_id, s.mascota_id,
                   s.tiene_espacio_exterior, s.experiencia_previa,
                   s.tiene_ninos_hogar, s.tiene_otras_mascotas, s.estado,
                   s.fecha_solicitud, s.fecha_resolucion, s.observaciones,
                   u.nombres || ' ' || u.apellidos AS usuario_nombre,
                   m.nombre AS mascota_nombre,
                   s.created_at, s.updated_at, s.deleted_at
            FROM solicitudes_adopcion s
            JOIN usuarios u ON u.id = s.usuario_id
            JOIN mascotas m ON m.id = s.mascota_id
            """;

    public List<SolicitudAdopcion> listar(Integer usuarioId) throws SQLException {
        String sql = CONSULTA_BASE + (usuarioId == null
                ? " WHERE s.deleted_at IS NULL ORDER BY s.id"
                : " WHERE s.deleted_at IS NULL AND s.usuario_id = ? ORDER BY s.id");
        List<SolicitudAdopcion> solicitudes = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            if (usuarioId != null) {
                sentencia.setInt(1, usuarioId);
            }
            try (ResultSet resultados = sentencia.executeQuery()) {
                while (resultados.next()) {
                    solicitudes.add(mapear(resultados));
                }
            }
        }
        return solicitudes;
    }

    public Optional<SolicitudAdopcion> buscarPorId(int id) throws SQLException {
        String sql = CONSULTA_BASE + " WHERE s.id = ? AND s.deleted_at IS NULL";
        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, id);
            try (ResultSet resultados = sentencia.executeQuery()) {
                return resultados.next() ? Optional.of(mapear(resultados)) : Optional.empty();
            }
        }
    }

    public Optional<String> buscarPerfilDeUsuarioActivo(int usuarioId) throws SQLException {
        String sql = """
                SELECT p.nombre
                FROM usuarios u
                JOIN perfiles p ON p.id = u.perfil_id
                WHERE u.id = ? AND u.deleted_at IS NULL
                """;
        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, usuarioId);
            try (ResultSet resultados = sentencia.executeQuery()) {
                return resultados.next() ? Optional.of(resultados.getString("nombre")) : Optional.empty();
            }
        }
    }

    public Optional<String> buscarEstadoMascotaActiva(int mascotaId) throws SQLException {
        String sql = "SELECT estado FROM mascotas WHERE id = ? AND deleted_at IS NULL";
        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, mascotaId);
            try (ResultSet resultados = sentencia.executeQuery()) {
                return resultados.next() ? Optional.of(resultados.getString("estado")) : Optional.empty();
            }
        }
    }

    public SolicitudAdopcion crearConMascotaEnProceso(SolicitudAdopcion solicitud) throws SQLException {
        try (Connection conexion = ConexionBD.obtenerConexion()) {
            conexion.setAutoCommit(false);
            try {
                validarYBloquearUsuario(conexion, solicitud.getUsuarioId());
                validarYBloquearMascotaDisponible(conexion, solicitud.getMascotaId());
                cambiarEstadoMascota(conexion, solicitud.getMascotaId(), "EN_PROCESO");
                int id = insertarSolicitud(conexion, solicitud);
                SolicitudAdopcion creada = buscarPorId(conexion, id)
                        .orElseThrow(() -> new SQLException("No fue posible consultar la solicitud creada."));
                conexion.commit();
                return creada;
            } catch (SQLException | RuntimeException error) {
                revertir(conexion, error);
                throw error;
            }
        }
    }

    public Optional<SolicitudAdopcion> cambiarEstadoEnTransaccion(
            int id, String estado, String observaciones) throws SQLException {
        try (Connection conexion = ConexionBD.obtenerConexion()) {
            conexion.setAutoCommit(false);
            try {
                int mascotaId = bloquearSolicitudAbierta(conexion, id);
                actualizarSolicitud(conexion, id, estado, observaciones);
                if (esEstadoFinal(estado)) {
                    String estadoMascota = "APROBADA".equals(estado) ? "ADOPTADA" : "DISPONIBLE";
                    actualizarMascotaPorResultado(conexion, mascotaId, estadoMascota, estado);
                }
                SolicitudAdopcion actualizada = buscarPorId(conexion, id)
                        .orElseThrow(() -> new RecursoNoEncontradoException("la solicitud", id));
                conexion.commit();
                return Optional.of(actualizada);
            } catch (SQLException | RuntimeException error) {
                revertir(conexion, error);
                throw error;
            }
        }
    }

    public boolean eliminarLogicamente(int id) throws SQLException {
        String sql = """
                UPDATE solicitudes_adopcion
                SET deleted_at = CURRENT_TIMESTAMP
                WHERE id = ? AND deleted_at IS NULL
                  AND estado IN ('APROBADA', 'RECHAZADA', 'CANCELADA')
                """;
        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, id);
            return sentencia.executeUpdate() > 0;
        }
    }

    private void validarYBloquearUsuario(Connection conexion, int usuarioId) throws SQLException {
        String sql = """
                SELECT p.nombre AS perfil_nombre
                FROM usuarios u
                JOIN perfiles p ON p.id = u.perfil_id
                WHERE u.id = ? AND u.deleted_at IS NULL
                FOR UPDATE OF u, p
                """;
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, usuarioId);
            try (ResultSet resultados = sentencia.executeQuery()) {
                if (!resultados.next()) {
                    throw new RecursoNoEncontradoException("el usuario", usuarioId);
                }
                if ("Vetado".equalsIgnoreCase(resultados.getString("perfil_nombre"))) {
                    throw new IllegalArgumentException("El usuario tiene el perfil Vetado y no puede adoptar.");
                }
            }
        }
    }

    private void validarYBloquearMascotaDisponible(Connection conexion, int mascotaId) throws SQLException {
        String sql = "SELECT estado FROM mascotas WHERE id = ? AND deleted_at IS NULL FOR UPDATE";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, mascotaId);
            try (ResultSet resultados = sentencia.executeQuery()) {
                if (!resultados.next()) {
                    throw new RecursoNoEncontradoException("la mascota", mascotaId);
                }
                if (!"DISPONIBLE".equals(resultados.getString("estado"))) {
                    throw new IllegalArgumentException("La mascota no está disponible para adopción.");
                }
            }
        }
    }

    private void cambiarEstadoMascota(Connection conexion, int mascotaId, String estado) throws SQLException {
        String sql = """
                UPDATE mascotas
                SET estado = ?
                WHERE id = ? AND deleted_at IS NULL AND estado = 'DISPONIBLE'
                """;
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, estado);
            sentencia.setInt(2, mascotaId);
            if (sentencia.executeUpdate() == 0) {
                throw new IllegalArgumentException("La mascota ya no está disponible para adopción.");
            }
        }
    }

    private int insertarSolicitud(Connection conexion, SolicitudAdopcion solicitud) throws SQLException {
        String sql = """
                INSERT INTO solicitudes_adopcion
                    (usuario_id, mascota_id, tiene_espacio_exterior, experiencia_previa,
                     tiene_ninos_hogar, tiene_otras_mascotas, estado)
                VALUES (?, ?, ?, ?, ?, ?, 'SOLICITUD')
                RETURNING id
                """;
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, solicitud.getUsuarioId());
            sentencia.setInt(2, solicitud.getMascotaId());
            sentencia.setBoolean(3, solicitud.isTieneEspacioExterior());
            sentencia.setBoolean(4, solicitud.isExperienciaPrevia());
            sentencia.setBoolean(5, solicitud.isTieneNinosHogar());
            sentencia.setBoolean(6, solicitud.isTieneOtrasMascotas());
            try (ResultSet resultados = sentencia.executeQuery()) {
                resultados.next();
                return resultados.getInt("id");
            }
        }
    }

    private int bloquearSolicitudAbierta(Connection conexion, int id) throws SQLException {
        String sql = """
                SELECT mascota_id, estado
                FROM solicitudes_adopcion
                WHERE id = ? AND deleted_at IS NULL
                FOR UPDATE
                """;
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, id);
            try (ResultSet resultados = sentencia.executeQuery()) {
                if (!resultados.next()) {
                    throw new RecursoNoEncontradoException("la solicitud", id);
                }
                String estadoActual = resultados.getString("estado");
                if (!"SOLICITUD".equals(estadoActual) && !"EN_REVISION".equals(estadoActual)) {
                    throw new IllegalArgumentException(
                            "Solo se puede cambiar una solicitud en estado SOLICITUD o EN_REVISION.");
                }
                return resultados.getInt("mascota_id");
            }
        }
    }

    private void actualizarSolicitud(
            Connection conexion, int id, String estado, String observaciones) throws SQLException {
        String sql = """
                UPDATE solicitudes_adopcion
                SET estado = ?, observaciones = ?,
                    fecha_resolucion = CASE
                        WHEN ? IN ('APROBADA', 'RECHAZADA', 'CANCELADA') THEN CURRENT_DATE
                        ELSE NULL
                    END
                WHERE id = ? AND deleted_at IS NULL
                """;
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, estado);
            sentencia.setString(2, observaciones);
            sentencia.setString(3, estado);
            sentencia.setInt(4, id);
            sentencia.executeUpdate();
        }
    }

    private void actualizarMascotaPorResultado(
            Connection conexion, int mascotaId, String nuevoEstado, String estadoSolicitud) throws SQLException {
        String sql = """
                UPDATE mascotas
                SET estado = ?,
                    fecha_salida = CASE
                        WHEN ? = 'APROBADA' THEN CURRENT_DATE
                        ELSE fecha_salida
                    END
                WHERE id = ? AND deleted_at IS NULL AND estado = 'EN_PROCESO'
                """;
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, nuevoEstado);
            sentencia.setString(2, estadoSolicitud);
            sentencia.setInt(3, mascotaId);
            if (sentencia.executeUpdate() == 0) {
                throw new IllegalArgumentException("La mascota ya no está en proceso de adopción.");
            }
        }
    }

    private boolean esEstadoFinal(String estado) {
        return "APROBADA".equals(estado) || "RECHAZADA".equals(estado) || "CANCELADA".equals(estado);
    }

    private Optional<SolicitudAdopcion> buscarPorId(Connection conexion, int id) throws SQLException {
        String sql = CONSULTA_BASE + " WHERE s.id = ? AND s.deleted_at IS NULL";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, id);
            try (ResultSet resultados = sentencia.executeQuery()) {
                return resultados.next() ? Optional.of(mapear(resultados)) : Optional.empty();
            }
        }
    }

    private void revertir(Connection conexion, Exception error) {
        try {
            conexion.rollback();
        } catch (SQLException errorRollback) {
            error.addSuppressed(errorRollback);
        }
    }

    private SolicitudAdopcion mapear(ResultSet resultados) throws SQLException {
        SolicitudAdopcion solicitud = new SolicitudAdopcion();
        solicitud.setId(resultados.getInt("id"));
        solicitud.setUsuarioId(resultados.getInt("usuario_id"));
        solicitud.setMascotaId(resultados.getInt("mascota_id"));
        solicitud.setTieneEspacioExterior(resultados.getBoolean("tiene_espacio_exterior"));
        solicitud.setExperienciaPrevia(resultados.getBoolean("experiencia_previa"));
        solicitud.setTieneNinosHogar(resultados.getBoolean("tiene_ninos_hogar"));
        solicitud.setTieneOtrasMascotas(resultados.getBoolean("tiene_otras_mascotas"));
        solicitud.setEstado(resultados.getString("estado"));
        solicitud.setFechaSolicitud(resultados.getDate("fecha_solicitud").toLocalDate());
        Date fechaResolucion = resultados.getDate("fecha_resolucion");
        solicitud.setFechaResolucion(fechaResolucion == null ? null : fechaResolucion.toLocalDate());
        solicitud.setObservaciones(resultados.getString("observaciones"));
        solicitud.setUsuarioNombre(resultados.getString("usuario_nombre"));
        solicitud.setMascotaNombre(resultados.getString("mascota_nombre"));
        solicitud.setCreatedAt(convertirFecha(resultados.getTimestamp("created_at")));
        solicitud.setUpdatedAt(convertirFecha(resultados.getTimestamp("updated_at")));
        solicitud.setDeletedAt(convertirFecha(resultados.getTimestamp("deleted_at")));
        return solicitud;
    }

    private java.time.LocalDateTime convertirFecha(Timestamp fecha) {
        return fecha == null ? null : fecha.toLocalDateTime();
    }
}
