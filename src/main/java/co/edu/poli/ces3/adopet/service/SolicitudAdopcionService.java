package co.edu.poli.ces3.adopet.service;

import co.edu.poli.ces3.adopet.model.SolicitudAdopcion;
import co.edu.poli.ces3.adopet.repository.SolicitudAdopcionRepository;
import co.edu.poli.ces3.adopet.util.RecursoNoEncontradoException;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class SolicitudAdopcionService {

    private static final List<String> ESTADOS = List.of(
            "SOLICITUD", "EN_REVISION", "APROBADA", "RECHAZADA", "CANCELADA");
    private static final List<String> ESTADOS_RESUELTOS = List.of("APROBADA", "RECHAZADA", "CANCELADA");
    private static final int LONGITUD_MAXIMA_OBSERVACIONES = 500;

    private final SolicitudAdopcionRepository repositorio;

    public SolicitudAdopcionService() {
        this(new SolicitudAdopcionRepository());
    }

    public SolicitudAdopcionService(SolicitudAdopcionRepository repositorio) {
        this.repositorio = repositorio;
    }

    public List<SolicitudAdopcion> listar(Integer usuarioId) throws SQLException {
        if (usuarioId != null && usuarioId <= 0) {
            throw new IllegalArgumentException("El parámetro usuarioId debe ser mayor que cero.");
        }
        return repositorio.listar(usuarioId);
    }

    public SolicitudAdopcion buscarPorId(int id) throws SQLException {
        return repositorio.buscarPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("la solicitud", id));
    }

    public SolicitudAdopcion crear(SolicitudAdopcion solicitud) throws SQLException {
        validarDatosObligatorios(solicitud);
        validarUsuario(solicitud.getUsuarioId());
        validarMascotaDisponible(solicitud.getMascotaId());
        solicitud.setEstado("SOLICITUD");
        return repositorio.crearConMascotaEnProceso(solicitud);
    }

    public SolicitudAdopcion cambiarEstado(int id, SolicitudAdopcion cambio) throws SQLException {
        buscarPorId(id);
        if (cambio == null || cambio.getEstado() == null || cambio.getEstado().isBlank()) {
            throw new IllegalArgumentException("El estado de la solicitud es obligatorio.");
        }

        String estado = cambio.getEstado().trim();
        if (!ESTADOS.contains(estado)) {
            throw new IllegalArgumentException("El estado de la solicitud no es válido.");
        }
        String observaciones = cambio.getObservaciones();
        if (observaciones != null) {
            observaciones = observaciones.trim();
            if (observaciones.length() > LONGITUD_MAXIMA_OBSERVACIONES) {
                throw new IllegalArgumentException("Las observaciones no pueden superar 500 caracteres.");
            }
        }

        return repositorio.cambiarEstadoEnTransaccion(id, estado, observaciones)
                .orElseThrow(() -> new RecursoNoEncontradoException("la solicitud", id));
    }

    public void eliminar(int id) throws SQLException {
        SolicitudAdopcion solicitud = buscarPorId(id);
        if (!ESTADOS_RESUELTOS.contains(solicitud.getEstado())) {
            throw new IllegalArgumentException("Solo se pueden borrar solicitudes ya resueltas.");
        }
        if (!repositorio.eliminarLogicamente(id)) {
            throw new RecursoNoEncontradoException("la solicitud", id);
        }
    }

    private void validarDatosObligatorios(SolicitudAdopcion solicitud) {
        if (solicitud == null) {
            throw new IllegalArgumentException("Los datos de la solicitud son obligatorios.");
        }
        if (solicitud.getUsuarioId() == null || solicitud.getUsuarioId() <= 0) {
            throw new IllegalArgumentException("El usuario es obligatorio y debe tener un id válido.");
        }
        if (solicitud.getMascotaId() == null || solicitud.getMascotaId() <= 0) {
            throw new IllegalArgumentException("La mascota es obligatoria y debe tener un id válido.");
        }
    }

    private void validarUsuario(int usuarioId) throws SQLException {
        Optional<String> perfil = repositorio.buscarPerfilDeUsuarioActivo(usuarioId);
        String nombrePerfil = perfil.orElseThrow(() -> new RecursoNoEncontradoException("el usuario", usuarioId));
        if ("Vetado".equalsIgnoreCase(nombrePerfil)) {
            throw new IllegalArgumentException("El usuario tiene el perfil Vetado y no puede adoptar.");
        }
    }

    private void validarMascotaDisponible(int mascotaId) throws SQLException {
        Optional<String> estado = repositorio.buscarEstadoMascotaActiva(mascotaId);
        String estadoMascota = estado.orElseThrow(
                () -> new RecursoNoEncontradoException("la mascota", mascotaId));
        if (!"DISPONIBLE".equals(estadoMascota)) {
            throw new IllegalArgumentException("La mascota no está disponible para adopción.");
        }
    }
}
