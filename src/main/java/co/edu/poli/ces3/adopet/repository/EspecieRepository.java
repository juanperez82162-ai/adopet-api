package co.edu.poli.ces3.adopet.repository;

import co.edu.poli.ces3.adopet.config.ConexionBD;
import co.edu.poli.ces3.adopet.model.Especie;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class EspecieRepository {

    public List<Especie> listar() throws SQLException {
        String sql = """
                SELECT id, nombre, created_at, updated_at, deleted_at
                FROM especies
                WHERE deleted_at IS NULL
                ORDER BY id
                """;
        List<Especie> especies = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql);
             ResultSet resultados = sentencia.executeQuery()) {
            while (resultados.next()) {
                especies.add(mapear(resultados));
            }
        }

        return especies;
    }

    public Optional<Especie> buscarPorId(int id) throws SQLException {
        String sql = """
                SELECT id, nombre, created_at, updated_at, deleted_at
                FROM especies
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
                ? "SELECT EXISTS (SELECT 1 FROM especies WHERE nombre = ?)"
                : "SELECT EXISTS (SELECT 1 FROM especies WHERE nombre = ? AND id <> ?)";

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

    public Especie crear(String nombre) throws SQLException {
        String sql = """
                INSERT INTO especies (nombre)
                VALUES (?)
                RETURNING id, nombre, created_at, updated_at, deleted_at
                """;

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, nombre);
            try (ResultSet resultados = sentencia.executeQuery()) {
                resultados.next();
                return mapear(resultados);
            }
        }
    }

    public Optional<Especie> actualizar(int id, String nombre) throws SQLException {
        String sql = """
                UPDATE especies
                SET nombre = ?
                WHERE id = ? AND deleted_at IS NULL
                RETURNING id, nombre, created_at, updated_at, deleted_at
                """;

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, nombre);
            sentencia.setInt(2, id);
            try (ResultSet resultados = sentencia.executeQuery()) {
                return resultados.next() ? Optional.of(mapear(resultados)) : Optional.empty();
            }
        }
    }

    public boolean eliminarLogicamente(int id) throws SQLException {
        String sql = """
                UPDATE especies
                SET deleted_at = CURRENT_TIMESTAMP
                WHERE id = ? AND deleted_at IS NULL
                """;

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, id);
            return sentencia.executeUpdate() > 0;
        }
    }

    private Especie mapear(ResultSet resultados) throws SQLException {
        Especie especie = new Especie();
        especie.setId(resultados.getInt("id"));
        especie.setNombre(resultados.getString("nombre"));
        especie.setCreatedAt(convertirFecha(resultados.getTimestamp("created_at")));
        especie.setUpdatedAt(convertirFecha(resultados.getTimestamp("updated_at")));
        especie.setDeletedAt(convertirFecha(resultados.getTimestamp("deleted_at")));
        return especie;
    }

    private java.time.LocalDateTime convertirFecha(Timestamp fecha) {
        return fecha == null ? null : fecha.toLocalDateTime();
    }
}
