package co.edu.poli.ces3.adopet.repository;

import co.edu.poli.ces3.adopet.config.ConexionBD;
import co.edu.poli.ces3.adopet.model.Perfil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PerfilRepository {

    public List<Perfil> listar() throws SQLException {
        String sql = """
                SELECT id, nombre, rol, created_at, updated_at, deleted_at
                FROM perfiles
                WHERE deleted_at IS NULL
                ORDER BY id
                """;
        List<Perfil> perfiles = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql);
             ResultSet resultados = sentencia.executeQuery()) {
            while (resultados.next()) {
                perfiles.add(mapear(resultados));
            }
        }
        return perfiles;
    }

    public Optional<Perfil> buscarPorId(int id) throws SQLException {
        String sql = """
                SELECT id, nombre, rol, created_at, updated_at, deleted_at
                FROM perfiles
                WHERE id = ? AND deleted_at IS NULL
                """;

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, id);
            try (ResultSet resultados = sentencia.executeQuery()) {
                return resultados.next() ? Optional.of(mapear(resultados)) : Optional.empty();
            }
        }
    }

    public boolean existeNombre(String nombre, Integer idExcluir) throws SQLException {
        String sql = idExcluir == null
                ? "SELECT EXISTS (SELECT 1 FROM perfiles WHERE nombre = ?)"
                : "SELECT EXISTS (SELECT 1 FROM perfiles WHERE nombre = ? AND id <> ?)";

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, nombre);
            if (idExcluir != null) {
                sentencia.setInt(2, idExcluir);
            }
            try (ResultSet resultados = sentencia.executeQuery()) {
                resultados.next();
                return resultados.getBoolean(1);
            }
        }
    }

    public Perfil crear(Perfil perfil) throws SQLException {
        String sql = """
                INSERT INTO perfiles (nombre, rol)
                VALUES (?, ?)
                RETURNING id, nombre, rol, created_at, updated_at, deleted_at
                """;

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, perfil.getNombre());
            sentencia.setString(2, perfil.getRol());
            try (ResultSet resultados = sentencia.executeQuery()) {
                resultados.next();
                return mapear(resultados);
            }
        }
    }

    public Optional<Perfil> actualizar(int id, Perfil perfil) throws SQLException {
        String sql = """
                UPDATE perfiles
                SET nombre = ?, rol = ?
                WHERE id = ? AND deleted_at IS NULL
                RETURNING id, nombre, rol, created_at, updated_at, deleted_at
                """;

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, perfil.getNombre());
            sentencia.setString(2, perfil.getRol());
            sentencia.setInt(3, id);
            try (ResultSet resultados = sentencia.executeQuery()) {
                return resultados.next() ? Optional.of(mapear(resultados)) : Optional.empty();
            }
        }
    }

    public boolean eliminarLogicamente(int id) throws SQLException {
        String sql = """
                UPDATE perfiles
                SET deleted_at = CURRENT_TIMESTAMP
                WHERE id = ? AND deleted_at IS NULL
                """;

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, id);
            return sentencia.executeUpdate() > 0;
        }
    }

    private Perfil mapear(ResultSet resultados) throws SQLException {
        Perfil perfil = new Perfil();
        perfil.setId(resultados.getInt("id"));
        perfil.setNombre(resultados.getString("nombre"));
        perfil.setRol(resultados.getString("rol"));
        perfil.setCreatedAt(convertirFecha(resultados.getTimestamp("created_at")));
        perfil.setUpdatedAt(convertirFecha(resultados.getTimestamp("updated_at")));
        perfil.setDeletedAt(convertirFecha(resultados.getTimestamp("deleted_at")));
        return perfil;
    }

    private java.time.LocalDateTime convertirFecha(Timestamp fecha) {
        return fecha == null ? null : fecha.toLocalDateTime();
    }
}
