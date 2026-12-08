package co.edu.poli.ces3.adopet.repository;

import co.edu.poli.ces3.adopet.config.ConexionBD;
import co.edu.poli.ces3.adopet.model.Usuario;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UsuarioRepository {

    private static final String CONSULTA_BASE = """
            SELECT u.id, u.documento, u.perfil_id, u.nombres, u.apellidos, u.correo,
                   u.telefono, u.direccion, u.fecha_nacimiento, p.nombre AS perfil_nombre,
                   u.created_at, u.updated_at, u.deleted_at
            FROM usuarios u
            JOIN perfiles p ON p.id = u.perfil_id
            """;

    public List<Usuario> listar() throws SQLException {
        String sql = CONSULTA_BASE + " WHERE u.deleted_at IS NULL ORDER BY u.id";
        List<Usuario> usuarios = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql);
             ResultSet resultados = sentencia.executeQuery()) {
            while (resultados.next()) {
                usuarios.add(mapear(resultados));
            }
        }
        return usuarios;
    }

    public Optional<Usuario> buscarPorId(int id) throws SQLException {
        String sql = CONSULTA_BASE + " WHERE u.id = ? AND u.deleted_at IS NULL";
        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, id);
            try (ResultSet resultados = sentencia.executeQuery()) {
                return resultados.next() ? Optional.of(mapear(resultados)) : Optional.empty();
            }
        }
    }

    public boolean existeDocumento(String documento, Integer idExcluir) throws SQLException {
        return existeValor("documento", documento, idExcluir);
    }

    public boolean existeCorreo(String correo, Integer idExcluir) throws SQLException {
        return existeValor("correo", correo, idExcluir);
    }

    public boolean existePerfilActivo(int perfilId) throws SQLException {
        String sql = "SELECT EXISTS (SELECT 1 FROM perfiles WHERE id = ? AND deleted_at IS NULL)";
        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, perfilId);
            try (ResultSet resultados = sentencia.executeQuery()) {
                resultados.next();
                return resultados.getBoolean(1);
            }
        }
    }

    public Usuario crear(Usuario usuario) throws SQLException {
        String sql = """
                INSERT INTO usuarios
                    (documento, perfil_id, nombres, apellidos, correo, contrasena,
                     telefono, direccion, fecha_nacimiento)
                VALUES (?, ?, ?, ?, ?, md5(?), ?, ?, ?)
                RETURNING id
                """;
        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            establecerDatos(sentencia, usuario);
            sentencia.setString(6, usuario.getContrasena());
            sentencia.setString(7, usuario.getTelefono());
            sentencia.setString(8, usuario.getDireccion());
            sentencia.setDate(9, Date.valueOf(usuario.getFechaNacimiento()));
            int id;
            try (ResultSet resultados = sentencia.executeQuery()) {
                resultados.next();
                id = resultados.getInt("id");
            }
            return buscarPorId(conexion, id)
                    .orElseThrow(() -> new SQLException("No fue posible consultar el usuario creado."));
        }
    }

    public Optional<Usuario> actualizar(int id, Usuario usuario) throws SQLException {
        String sql = """
                UPDATE usuarios
                SET documento = ?, perfil_id = ?, nombres = ?, apellidos = ?, correo = ?,
                    contrasena = CASE WHEN ? IS NULL THEN contrasena ELSE md5(?) END,
                    telefono = ?, direccion = ?, fecha_nacimiento = ?
                WHERE id = ? AND deleted_at IS NULL
                RETURNING id
                """;
        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, usuario.getDocumento());
            sentencia.setInt(2, usuario.getPerfilId());
            sentencia.setString(3, usuario.getNombres());
            sentencia.setString(4, usuario.getApellidos());
            sentencia.setString(5, usuario.getCorreo());
            sentencia.setString(6, usuario.getContrasena());
            sentencia.setString(7, usuario.getContrasena());
            sentencia.setString(8, usuario.getTelefono());
            sentencia.setString(9, usuario.getDireccion());
            sentencia.setDate(10, Date.valueOf(usuario.getFechaNacimiento()));
            sentencia.setInt(11, id);
            int idActualizado;
            try (ResultSet resultados = sentencia.executeQuery()) {
                if (!resultados.next()) {
                    return Optional.empty();
                }
                idActualizado = resultados.getInt("id");
            }
            return buscarPorId(conexion, idActualizado);
        }
    }

    public boolean eliminarLogicamente(int id) throws SQLException {
        String sql = """
                UPDATE usuarios
                SET deleted_at = CURRENT_TIMESTAMP
                WHERE id = ? AND deleted_at IS NULL
                """;
        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, id);
            return sentencia.executeUpdate() > 0;
        }
    }

    private boolean existeValor(String columna, String valor, Integer idExcluir) throws SQLException {
        String sql = idExcluir == null
                ? "SELECT EXISTS (SELECT 1 FROM usuarios WHERE " + columna + " = ?)"
                : "SELECT EXISTS (SELECT 1 FROM usuarios WHERE " + columna + " = ? AND id <> ?)";
        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, valor);
            if (idExcluir != null) {
                sentencia.setInt(2, idExcluir);
            }
            try (ResultSet resultados = sentencia.executeQuery()) {
                resultados.next();
                return resultados.getBoolean(1);
            }
        }
    }

    private void establecerDatos(PreparedStatement sentencia, Usuario usuario) throws SQLException {
        sentencia.setString(1, usuario.getDocumento());
        sentencia.setInt(2, usuario.getPerfilId());
        sentencia.setString(3, usuario.getNombres());
        sentencia.setString(4, usuario.getApellidos());
        sentencia.setString(5, usuario.getCorreo());
    }

    private Optional<Usuario> buscarPorId(Connection conexion, int id) throws SQLException {
        String sql = CONSULTA_BASE + " WHERE u.id = ? AND u.deleted_at IS NULL";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, id);
            try (ResultSet resultados = sentencia.executeQuery()) {
                return resultados.next() ? Optional.of(mapear(resultados)) : Optional.empty();
            }
        }
    }

    private Usuario mapear(ResultSet resultados) throws SQLException {
        Usuario usuario = new Usuario();
        usuario.setId(resultados.getInt("id"));
        usuario.setDocumento(resultados.getString("documento"));
        usuario.setPerfilId(resultados.getInt("perfil_id"));
        usuario.setNombres(resultados.getString("nombres"));
        usuario.setApellidos(resultados.getString("apellidos"));
        usuario.setCorreo(resultados.getString("correo"));
        usuario.setTelefono(resultados.getString("telefono"));
        usuario.setDireccion(resultados.getString("direccion"));
        usuario.setFechaNacimiento(resultados.getDate("fecha_nacimiento").toLocalDate());
        usuario.setPerfilNombre(resultados.getString("perfil_nombre"));
        usuario.setCreatedAt(convertirFecha(resultados.getTimestamp("created_at")));
        usuario.setUpdatedAt(convertirFecha(resultados.getTimestamp("updated_at")));
        usuario.setDeletedAt(convertirFecha(resultados.getTimestamp("deleted_at")));
        return usuario;
    }

    private java.time.LocalDateTime convertirFecha(Timestamp fecha) {
        return fecha == null ? null : fecha.toLocalDateTime();
    }
}
