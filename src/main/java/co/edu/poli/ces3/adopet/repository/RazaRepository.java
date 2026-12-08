package co.edu.poli.ces3.adopet.repository;

import co.edu.poli.ces3.adopet.config.ConexionBD;
import co.edu.poli.ces3.adopet.model.Raza;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class RazaRepository {

    private static final String CONSULTA_BASE = """
            SELECT r.id, r.especie_id, r.nombre, e.nombre AS especie_nombre,
                   r.created_at, r.updated_at, r.deleted_at
            FROM razas r
            JOIN especies e ON e.id = r.especie_id
            """;

    public List<Raza> listar(Integer especieId) throws SQLException {
        String sql = CONSULTA_BASE + (especieId == null
                ? " WHERE r.deleted_at IS NULL ORDER BY r.id"
                : " WHERE r.deleted_at IS NULL AND r.especie_id = ? ORDER BY r.id");
        List<Raza> razas = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            if (especieId != null) {
                sentencia.setInt(1, especieId);
            }
            try (ResultSet resultados = sentencia.executeQuery()) {
                while (resultados.next()) {
                    razas.add(mapear(resultados));
                }
            }
        }
        return razas;
    }

    public Optional<Raza> buscarPorId(int id) throws SQLException {
        String sql = CONSULTA_BASE + " WHERE r.id = ? AND r.deleted_at IS NULL";

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, id);
            try (ResultSet resultados = sentencia.executeQuery()) {
                return resultados.next() ? Optional.of(mapear(resultados)) : Optional.empty();
            }
        }
    }

    public boolean existeNombre(int especieId, String nombre, Integer idExcluir) throws SQLException {
        String sql = idExcluir == null
                ? "SELECT EXISTS (SELECT 1 FROM razas WHERE especie_id = ? AND nombre = ?)"
                : "SELECT EXISTS (SELECT 1 FROM razas WHERE especie_id = ? AND nombre = ? AND id <> ?)";

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, especieId);
            sentencia.setString(2, nombre);
            if (idExcluir != null) {
                sentencia.setInt(3, idExcluir);
            }
            try (ResultSet resultados = sentencia.executeQuery()) {
                resultados.next();
                return resultados.getBoolean(1);
            }
        }
    }

    public boolean existeEspecieActiva(int especieId) throws SQLException {
        String sql = "SELECT EXISTS (SELECT 1 FROM especies WHERE id = ? AND deleted_at IS NULL)";
        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, especieId);
            try (ResultSet resultados = sentencia.executeQuery()) {
                resultados.next();
                return resultados.getBoolean(1);
            }
        }
    }

    public Raza crear(Raza raza) throws SQLException {
        String sql = "INSERT INTO razas (especie_id, nombre) VALUES (?, ?) RETURNING id";
        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, raza.getEspecieId());
            sentencia.setString(2, raza.getNombre());
            int id;
            try (ResultSet resultados = sentencia.executeQuery()) {
                resultados.next();
                id = resultados.getInt("id");
            }
            return buscarPorId(conexion, id)
                    .orElseThrow(() -> new SQLException("No fue posible consultar la raza creada."));
        }
    }

    public Optional<Raza> actualizar(int id, Raza raza) throws SQLException {
        String sql = """
                UPDATE razas
                SET especie_id = ?, nombre = ?
                WHERE id = ? AND deleted_at IS NULL
                RETURNING id
                """;
        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, raza.getEspecieId());
            sentencia.setString(2, raza.getNombre());
            sentencia.setInt(3, id);
            int idActualizada;
            try (ResultSet resultados = sentencia.executeQuery()) {
                if (!resultados.next()) {
                    return Optional.empty();
                }
                idActualizada = resultados.getInt("id");
            }
            return buscarPorId(conexion, idActualizada);
        }
    }

    public boolean eliminarLogicamente(int id) throws SQLException {
        String sql = """
                UPDATE razas
                SET deleted_at = CURRENT_TIMESTAMP
                WHERE id = ? AND deleted_at IS NULL
                """;
        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, id);
            return sentencia.executeUpdate() > 0;
        }
    }

    private Optional<Raza> buscarPorId(Connection conexion, int id) throws SQLException {
        String sql = CONSULTA_BASE + " WHERE r.id = ? AND r.deleted_at IS NULL";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, id);
            try (ResultSet resultados = sentencia.executeQuery()) {
                return resultados.next() ? Optional.of(mapear(resultados)) : Optional.empty();
            }
        }
    }

    private Raza mapear(ResultSet resultados) throws SQLException {
        Raza raza = new Raza();
        raza.setId(resultados.getInt("id"));
        raza.setEspecieId(resultados.getInt("especie_id"));
        raza.setNombre(resultados.getString("nombre"));
        raza.setEspecieNombre(resultados.getString("especie_nombre"));
        raza.setCreatedAt(convertirFecha(resultados.getTimestamp("created_at")));
        raza.setUpdatedAt(convertirFecha(resultados.getTimestamp("updated_at")));
        raza.setDeletedAt(convertirFecha(resultados.getTimestamp("deleted_at")));
        return raza;
    }

    private java.time.LocalDateTime convertirFecha(Timestamp fecha) {
        return fecha == null ? null : fecha.toLocalDateTime();
    }
}
