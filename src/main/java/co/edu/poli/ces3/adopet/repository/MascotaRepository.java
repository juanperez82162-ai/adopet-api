package co.edu.poli.ces3.adopet.repository;

import co.edu.poli.ces3.adopet.config.ConexionBD;
import co.edu.poli.ces3.adopet.model.Mascota;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MascotaRepository {

    private static final String CONSULTA_BASE = """
            SELECT m.id, m.nombre, m.raza_id, r.nombre AS raza_nombre,
                   e.nombre AS especie_nombre, m.sexo, m.tamanio, m.edad_meses,
                   m.compatible_ninos, m.compatible_otras_mascotas,
                   m.tiene_necesidades_especiales, m.descripcion_necesidades,
                   m.estado, m.fecha_ingreso, m.fecha_salida,
                   m.created_at, m.updated_at, m.deleted_at
            FROM mascotas m
            JOIN razas r ON r.id = m.raza_id
            JOIN especies e ON e.id = r.especie_id
            """;

    public List<Mascota> listar(String estado) throws SQLException {
        String sql = CONSULTA_BASE + (estado == null
                ? " WHERE m.deleted_at IS NULL ORDER BY m.id"
                : " WHERE m.deleted_at IS NULL AND m.estado = ? ORDER BY m.id");
        List<Mascota> mascotas = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            if (estado != null) {
                sentencia.setString(1, estado);
            }
            try (ResultSet resultados = sentencia.executeQuery()) {
                while (resultados.next()) {
                    mascotas.add(mapear(resultados));
                }
            }
        }
        return mascotas;
    }

    public Optional<Mascota> buscarPorId(int id) throws SQLException {
        String sql = CONSULTA_BASE + " WHERE m.id = ? AND m.deleted_at IS NULL";
        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, id);
            try (ResultSet resultados = sentencia.executeQuery()) {
                return resultados.next() ? Optional.of(mapear(resultados)) : Optional.empty();
            }
        }
    }

    public boolean existeRazaActiva(int razaId) throws SQLException {
        String sql = """
                SELECT EXISTS (
                    SELECT 1
                    FROM razas
                    WHERE id = ? AND deleted_at IS NULL
                )
                """;
        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, razaId);
            try (ResultSet resultados = sentencia.executeQuery()) {
                resultados.next();
                return resultados.getBoolean(1);
            }
        }
    }

    public Mascota crear(Mascota mascota) throws SQLException {
        String sql = """
                INSERT INTO mascotas
                    (nombre, raza_id, sexo, tamanio, edad_meses, compatible_ninos,
                     compatible_otras_mascotas, tiene_necesidades_especiales,
                     descripcion_necesidades, estado)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'DISPONIBLE')
                RETURNING id
                """;
        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            establecerDatos(sentencia, mascota);
            int id;
            try (ResultSet resultados = sentencia.executeQuery()) {
                resultados.next();
                id = resultados.getInt("id");
            }
            return buscarPorId(conexion, id)
                    .orElseThrow(() -> new SQLException("No fue posible consultar la mascota creada."));
        }
    }

    public Optional<Mascota> actualizar(int id, Mascota mascota) throws SQLException {
        String sql = """
                UPDATE mascotas
                SET nombre = ?, raza_id = ?, sexo = ?, tamanio = ?, edad_meses = ?,
                    compatible_ninos = ?, compatible_otras_mascotas = ?,
                    tiene_necesidades_especiales = ?, descripcion_necesidades = ?,
                    estado = ?, fecha_ingreso = COALESCE(?, fecha_ingreso), fecha_salida = ?
                WHERE id = ? AND deleted_at IS NULL
                RETURNING id
                """;
        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            establecerDatos(sentencia, mascota);
            sentencia.setString(10, mascota.getEstado());
            establecerFecha(sentencia, 11, mascota.getFechaIngreso());
            establecerFecha(sentencia, 12, mascota.getFechaSalida());
            sentencia.setInt(13, id);
            try (ResultSet resultados = sentencia.executeQuery()) {
                if (!resultados.next()) {
                    return Optional.empty();
                }
                return buscarPorId(conexion, id);
            }
        }
    }

    public boolean eliminarLogicamente(int id) throws SQLException {
        String sql = """
                UPDATE mascotas
                SET deleted_at = CURRENT_TIMESTAMP
                WHERE id = ? AND deleted_at IS NULL AND estado <> 'EN_PROCESO'
                """;
        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, id);
            return sentencia.executeUpdate() > 0;
        }
    }

    private Optional<Mascota> buscarPorId(Connection conexion, int id) throws SQLException {
        String sql = CONSULTA_BASE + " WHERE m.id = ? AND m.deleted_at IS NULL";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, id);
            try (ResultSet resultados = sentencia.executeQuery()) {
                return resultados.next() ? Optional.of(mapear(resultados)) : Optional.empty();
            }
        }
    }

    private void establecerDatos(PreparedStatement sentencia, Mascota mascota) throws SQLException {
        sentencia.setString(1, mascota.getNombre());
        sentencia.setInt(2, mascota.getRazaId());
        sentencia.setString(3, mascota.getSexo());
        sentencia.setString(4, mascota.getTamanio());
        sentencia.setInt(5, mascota.getEdadMeses());
        sentencia.setBoolean(6, mascota.isCompatibleNinos());
        sentencia.setBoolean(7, mascota.isCompatibleOtrasMascotas());
        sentencia.setBoolean(8, mascota.isTieneNecesidadesEspeciales());
        sentencia.setString(9, mascota.getDescripcionNecesidades());
    }

    private void establecerFecha(PreparedStatement sentencia, int indice, java.time.LocalDate fecha)
            throws SQLException {
        if (fecha == null) {
            sentencia.setNull(indice, Types.DATE);
        } else {
            sentencia.setDate(indice, Date.valueOf(fecha));
        }
    }

    private Mascota mapear(ResultSet resultados) throws SQLException {
        Mascota mascota = new Mascota();
        mascota.setId(resultados.getInt("id"));
        mascota.setNombre(resultados.getString("nombre"));
        mascota.setRazaId(resultados.getInt("raza_id"));
        mascota.setRazaNombre(resultados.getString("raza_nombre"));
        mascota.setEspecieNombre(resultados.getString("especie_nombre"));
        mascota.setSexo(resultados.getString("sexo"));
        mascota.setTamanio(resultados.getString("tamanio"));
        mascota.setEdadMeses(resultados.getInt("edad_meses"));
        mascota.setCompatibleNinos(resultados.getBoolean("compatible_ninos"));
        mascota.setCompatibleOtrasMascotas(resultados.getBoolean("compatible_otras_mascotas"));
        mascota.setTieneNecesidadesEspeciales(resultados.getBoolean("tiene_necesidades_especiales"));
        mascota.setDescripcionNecesidades(resultados.getString("descripcion_necesidades"));
        mascota.setEstado(resultados.getString("estado"));
        mascota.setFechaIngreso(resultados.getDate("fecha_ingreso").toLocalDate());
        Date fechaSalida = resultados.getDate("fecha_salida");
        mascota.setFechaSalida(fechaSalida == null ? null : fechaSalida.toLocalDate());
        mascota.setCreatedAt(convertirFecha(resultados.getTimestamp("created_at")));
        mascota.setUpdatedAt(convertirFecha(resultados.getTimestamp("updated_at")));
        mascota.setDeletedAt(convertirFecha(resultados.getTimestamp("deleted_at")));
        return mascota;
    }

    private java.time.LocalDateTime convertirFecha(Timestamp fecha) {
        return fecha == null ? null : fecha.toLocalDateTime();
    }
}
