package co.edu.poli.ces3.adopet.service;

import co.edu.poli.ces3.adopet.model.Raza;
import co.edu.poli.ces3.adopet.repository.RazaRepository;
import co.edu.poli.ces3.adopet.util.RecursoNoEncontradoException;

import java.sql.SQLException;
import java.util.List;

public class RazaService {

    private static final int LONGITUD_MAXIMA_NOMBRE = 50;

    private final RazaRepository repositorio;

    public RazaService() {
        this(new RazaRepository());
    }

    public RazaService(RazaRepository repositorio) {
        this.repositorio = repositorio;
    }

    public List<Raza> listar(Integer especieId) throws SQLException {
        return repositorio.listar(especieId);
    }

    public Raza buscarPorId(int id) throws SQLException {
        return repositorio.buscarPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("la raza", id));
    }

    public Raza crear(Raza raza) throws SQLException {
        validar(raza);
        validarEspecie(raza.getEspecieId());
        validarNombreUnico(raza, null);
        return repositorio.crear(raza);
    }

    public Raza actualizar(int id, Raza raza) throws SQLException {
        buscarPorId(id);
        validar(raza);
        validarEspecie(raza.getEspecieId());
        validarNombreUnico(raza, id);
        return repositorio.actualizar(id, raza)
                .orElseThrow(() -> new RecursoNoEncontradoException("la raza", id));
    }

    public void eliminar(int id) throws SQLException {
        buscarPorId(id);
        if (!repositorio.eliminarLogicamente(id)) {
            throw new RecursoNoEncontradoException("la raza", id);
        }
    }

    private void validar(Raza raza) {
        if (raza == null || raza.getNombre() == null || raza.getNombre().isBlank()) {
            throw new IllegalArgumentException("El nombre de la raza es obligatorio.");
        }
        if (raza.getEspecieId() <= 0) {
            throw new IllegalArgumentException("La especie es obligatoria y debe tener un id válido.");
        }

        String nombre = raza.getNombre().trim();
        if (nombre.length() > LONGITUD_MAXIMA_NOMBRE) {
            throw new IllegalArgumentException("El nombre de la raza no puede superar 50 caracteres.");
        }
        raza.setNombre(nombre);
    }

    private void validarEspecie(int especieId) throws SQLException {
        if (!repositorio.existeEspecieActiva(especieId)) {
            throw new IllegalArgumentException("La especie indicada no existe o está borrada.");
        }
    }

    private void validarNombreUnico(Raza raza, Integer idExcluir) throws SQLException {
        if (repositorio.existeNombre(raza.getEspecieId(), raza.getNombre(), idExcluir)) {
            throw new IllegalArgumentException("Ya existe una raza con ese nombre para la especie indicada.");
        }
    }
}
