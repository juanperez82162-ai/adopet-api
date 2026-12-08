package co.edu.poli.ces3.adopet.service;

import co.edu.poli.ces3.adopet.model.Mascota;
import co.edu.poli.ces3.adopet.repository.MascotaRepository;
import co.edu.poli.ces3.adopet.util.RecursoNoEncontradoException;

import java.sql.SQLException;
import java.util.List;

public class MascotaService {

    private static final int LONGITUD_MAXIMA_NOMBRE = 50;
    private static final int LONGITUD_MAXIMA_DESCRIPCION = 500;
    private static final List<String> ESTADOS = List.of(
            "DISPONIBLE", "EN_TRATAMIENTO", "EN_PROCESO", "ADOPTADA");

    private final MascotaRepository repositorio;

    public MascotaService() {
        this(new MascotaRepository());
    }

    public MascotaService(MascotaRepository repositorio) {
        this.repositorio = repositorio;
    }

    public List<Mascota> listar(String estado) throws SQLException {
        String estadoValidado = estado == null ? null : validarEstado(estado);
        List<Mascota> mascotas = repositorio.listar(estadoValidado);
        mascotas.forEach(this::agregarEdadTexto);
        return mascotas;
    }

    public Mascota buscarPorId(int id) throws SQLException {
        Mascota mascota = repositorio.buscarPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("la mascota", id));
        agregarEdadTexto(mascota);
        return mascota;
    }

    public Mascota crear(Mascota mascota) throws SQLException {
        validar(mascota);
        validarRaza(mascota.getRazaId());
        mascota.setEstado("DISPONIBLE");
        Mascota creada = repositorio.crear(mascota);
        agregarEdadTexto(creada);
        return creada;
    }

    public Mascota actualizar(int id, Mascota mascota) throws SQLException {
        Mascota actual = buscarPorId(id);
        validar(mascota);
        validarRaza(mascota.getRazaId());
        if (mascota.getEstado() == null || mascota.getEstado().isBlank()) {
            mascota.setEstado(actual.getEstado());
        } else {
            mascota.setEstado(validarEstado(mascota.getEstado()));
        }
        if (mascota.getFechaIngreso() == null) {
            mascota.setFechaIngreso(actual.getFechaIngreso());
        }
        if (mascota.getFechaSalida() == null) {
            mascota.setFechaSalida(actual.getFechaSalida());
        }
        if (mascota.getFechaSalida() != null
                && mascota.getFechaSalida().isBefore(mascota.getFechaIngreso())) {
            throw new IllegalArgumentException("La fecha de salida no puede ser anterior a la fecha de ingreso.");
        }
        Mascota actualizada = repositorio.actualizar(id, mascota)
                .orElseThrow(() -> new RecursoNoEncontradoException("la mascota", id));
        agregarEdadTexto(actualizada);
        return actualizada;
    }

    public void eliminar(int id) throws SQLException {
        Mascota mascota = buscarPorId(id);
        if ("EN_PROCESO".equals(mascota.getEstado())) {
            throw new IllegalArgumentException("No se puede borrar una mascota en estado EN_PROCESO.");
        }
        if (!repositorio.eliminarLogicamente(id)) {
            throw new RecursoNoEncontradoException("la mascota", id);
        }
    }

    private void validar(Mascota mascota) {
        if (mascota == null) {
            throw new IllegalArgumentException("Los datos de la mascota son obligatorios.");
        }
        if (mascota.getNombre() == null || mascota.getNombre().isBlank()) {
            throw new IllegalArgumentException("El nombre de la mascota es obligatorio.");
        }
        if (mascota.getRazaId() == null || mascota.getRazaId() <= 0) {
            throw new IllegalArgumentException("La raza es obligatoria y debe tener un id válido.");
        }
        if (mascota.getSexo() == null || mascota.getSexo().isBlank()) {
            throw new IllegalArgumentException("El sexo de la mascota es obligatorio.");
        }
        if (mascota.getTamanio() == null || mascota.getTamanio().isBlank()) {
            throw new IllegalArgumentException("El tamaño de la mascota es obligatorio.");
        }
        if (mascota.getEdadMeses() == null) {
            throw new IllegalArgumentException("La edad en meses es obligatoria.");
        }

        String nombre = mascota.getNombre().trim();
        if (nombre.length() > LONGITUD_MAXIMA_NOMBRE) {
            throw new IllegalArgumentException("El nombre de la mascota no puede superar 50 caracteres.");
        }
        mascota.setNombre(nombre);

        String sexo = mascota.getSexo().trim();
        if (!"MACHO".equals(sexo) && !"HEMBRA".equals(sexo)) {
            throw new IllegalArgumentException("El sexo debe ser MACHO o HEMBRA.");
        }
        mascota.setSexo(sexo);

        String tamanio = mascota.getTamanio().trim();
        if (!List.of("PEQUENO", "MEDIANO", "GRANDE").contains(tamanio)) {
            throw new IllegalArgumentException("El tamaño debe ser PEQUENO, MEDIANO o GRANDE.");
        }
        mascota.setTamanio(tamanio);

        if (mascota.getEdadMeses() < 0 || mascota.getEdadMeses() > 360) {
            throw new IllegalArgumentException("La edad debe estar entre 0 y 360 meses.");
        }
        if (mascota.isTieneNecesidadesEspeciales()
                && (mascota.getDescripcionNecesidades() == null
                || mascota.getDescripcionNecesidades().isBlank())) {
            throw new IllegalArgumentException(
                    "La descripción de necesidades es obligatoria para una mascota con necesidades especiales.");
        }
        if (mascota.getDescripcionNecesidades() != null) {
            String descripcion = mascota.getDescripcionNecesidades().trim();
            if (descripcion.length() > LONGITUD_MAXIMA_DESCRIPCION) {
                throw new IllegalArgumentException("La descripción no puede superar 500 caracteres.");
            }
            mascota.setDescripcionNecesidades(descripcion);
        }
    }

    private String validarEstado(String estado) {
        String estadoValidado = estado.trim();
        if (!ESTADOS.contains(estadoValidado)) {
            throw new IllegalArgumentException("El estado de la mascota no es válido.");
        }
        return estadoValidado;
    }

    private void validarRaza(int razaId) throws SQLException {
        if (!repositorio.existeRazaActiva(razaId)) {
            throw new IllegalArgumentException("La raza indicada no existe o está borrada.");
        }
    }

    private void agregarEdadTexto(Mascota mascota) {
        int meses = mascota.getEdadMeses();
        int anios = meses / 12;
        int mesesRestantes = meses % 12;
        String textoAnios = anios + (anios == 1 ? " año" : " años");
        String textoMeses = mesesRestantes + (mesesRestantes == 1 ? " mes" : " meses");

        if (anios == 0) {
            mascota.setEdadTexto(textoMeses);
        } else if (mesesRestantes == 0) {
            mascota.setEdadTexto(textoAnios);
        } else {
            mascota.setEdadTexto(textoAnios + " y " + textoMeses);
        }
    }
}
