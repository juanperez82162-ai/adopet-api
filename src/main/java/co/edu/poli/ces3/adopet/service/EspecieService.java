package co.edu.poli.ces3.adopet.service;

import co.edu.poli.ces3.adopet.model.Especie;
import co.edu.poli.ces3.adopet.repository.EspecieRepository;

import java.sql.SQLException;
import java.util.List;

public class EspecieService {

    private static final int LONGITUD_MAXIMA_NOMBRE = 30;

    private final EspecieRepository repositorio;

    public EspecieService() {
        this(new EspecieRepository());
    }

    public EspecieService(EspecieRepository repositorio) {
        this.repositorio = repositorio;
    }

    public List<Especie> listar() throws SQLException {
        return repositorio.listar();
    }

    public Especie buscarPorId(int id) throws SQLException {
        return repositorio.buscarPorId(id)
                .orElseThrow(() -> new EspecieNoEncontradaException(id));
    }

    public Especie crear(String nombre) throws SQLException {
        String nombreValidado = validarNombre(nombre);
        if (repositorio.existeNombre(nombreValidado, null)) {
            throw new IllegalArgumentException("Ya existe una especie con ese nombre.");
        }
        return repositorio.crear(nombreValidado);
    }

    public Especie actualizar(int id, String nombre) throws SQLException {
        buscarPorId(id);
        String nombreValidado = validarNombre(nombre);
        if (repositorio.existeNombre(nombreValidado, id)) {
            throw new IllegalArgumentException("Ya existe una especie con ese nombre.");
        }
        return repositorio.actualizar(id, nombreValidado)
                .orElseThrow(() -> new EspecieNoEncontradaException(id));
    }

    public void eliminar(int id) throws SQLException {
        buscarPorId(id);
        if (!repositorio.eliminarLogicamente(id)) {
            throw new EspecieNoEncontradaException(id);
        }
    }

    private String validarNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre de la especie es obligatorio.");
        }

        String nombreLimpio = nombre.trim();
        if (nombreLimpio.length() > LONGITUD_MAXIMA_NOMBRE) {
            throw new IllegalArgumentException("El nombre de la especie no puede superar 30 caracteres.");
        }
        return nombreLimpio;
    }

    public static class EspecieNoEncontradaException extends RuntimeException {

        public EspecieNoEncontradaException(int id) {
            super("No se encontró la especie con id " + id + ".");
        }
    }
}
