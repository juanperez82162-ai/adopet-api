package co.edu.poli.ces3.adopet.service;

import co.edu.poli.ces3.adopet.model.Perfil;
import co.edu.poli.ces3.adopet.repository.PerfilRepository;
import co.edu.poli.ces3.adopet.util.RecursoNoEncontradoException;

import java.sql.SQLException;
import java.util.List;

public class PerfilService {

    private static final int LONGITUD_MAXIMA_NOMBRE = 50;

    private final PerfilRepository repositorio;

    public PerfilService() {
        this(new PerfilRepository());
    }

    public PerfilService(PerfilRepository repositorio) {
        this.repositorio = repositorio;
    }

    public List<Perfil> listar() throws SQLException {
        return repositorio.listar();
    }

    public Perfil buscarPorId(int id) throws SQLException {
        return repositorio.buscarPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("el perfil", id));
    }

    public Perfil crear(Perfil perfil) throws SQLException {
        validar(perfil);
        if (repositorio.existeNombre(perfil.getNombre(), null)) {
            throw new IllegalArgumentException("Ya existe un perfil con ese nombre.");
        }
        return repositorio.crear(perfil);
    }

    public Perfil actualizar(int id, Perfil perfil) throws SQLException {
        buscarPorId(id);
        validar(perfil);
        if (repositorio.existeNombre(perfil.getNombre(), id)) {
            throw new IllegalArgumentException("Ya existe un perfil con ese nombre.");
        }
        return repositorio.actualizar(id, perfil)
                .orElseThrow(() -> new RecursoNoEncontradoException("el perfil", id));
    }

    public void eliminar(int id) throws SQLException {
        buscarPorId(id);
        if (!repositorio.eliminarLogicamente(id)) {
            throw new RecursoNoEncontradoException("el perfil", id);
        }
    }

    private void validar(Perfil perfil) {
        if (perfil == null || perfil.getNombre() == null || perfil.getNombre().isBlank()) {
            throw new IllegalArgumentException("El nombre del perfil es obligatorio.");
        }
        if (perfil.getRol() == null || perfil.getRol().isBlank()) {
            throw new IllegalArgumentException("El rol del perfil es obligatorio.");
        }

        String nombre = perfil.getNombre().trim();
        if (nombre.length() > LONGITUD_MAXIMA_NOMBRE) {
            throw new IllegalArgumentException("El nombre del perfil no puede superar 50 caracteres.");
        }
        perfil.setNombre(nombre);

        String rol = perfil.getRol().trim();
        if (!"STAFF".equals(rol) && !"ADOPTANTE".equals(rol)) {
            throw new IllegalArgumentException("El rol debe ser STAFF o ADOPTANTE.");
        }
        perfil.setRol(rol);
    }
}
