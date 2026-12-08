package co.edu.poli.ces3.adopet.service;

import co.edu.poli.ces3.adopet.model.Usuario;
import co.edu.poli.ces3.adopet.repository.UsuarioRepository;
import co.edu.poli.ces3.adopet.util.RecursoNoEncontradoException;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class UsuarioService {

    private static final int LONGITUD_MAXIMA_DOCUMENTO = 20;
    private static final int LONGITUD_MAXIMA_NOMBRES = 100;
    private static final int LONGITUD_MAXIMA_APELLIDOS = 100;
    private static final int LONGITUD_MAXIMA_CORREO = 150;
    private static final int LONGITUD_MAXIMA_TELEFONO = 20;
    private static final int LONGITUD_MAXIMA_DIRECCION = 200;
    private static final String FORMATO_CORREO =
            "^[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+(?:\\.[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+)*"
                    + "@[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?"
                    + "(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)+$";

    private final UsuarioRepository repositorio;

    public UsuarioService() {
        this(new UsuarioRepository());
    }

    public UsuarioService(UsuarioRepository repositorio) {
        this.repositorio = repositorio;
    }

    public List<Usuario> listar() throws SQLException {
        return repositorio.listar();
    }

    public Usuario buscarPorId(int id) throws SQLException {
        return repositorio.buscarPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("el usuario", id));
    }

    public Usuario crear(Usuario usuario) throws SQLException {
        validar(usuario, true);
        validarDatosUnicos(usuario, null);
        validarPerfil(usuario.getPerfilId());
        validarMayorDeEdad(usuario.getFechaNacimiento());
        return repositorio.crear(usuario);
    }

    public Usuario actualizar(int id, Usuario usuario) throws SQLException {
        buscarPorId(id);
        validar(usuario, false);
        validarDatosUnicos(usuario, id);
        validarPerfil(usuario.getPerfilId());
        validarMayorDeEdad(usuario.getFechaNacimiento());
        return repositorio.actualizar(id, usuario)
                .orElseThrow(() -> new RecursoNoEncontradoException("el usuario", id));
    }

    public void eliminar(int id) throws SQLException {
        buscarPorId(id);
        if (!repositorio.eliminarLogicamente(id)) {
            throw new RecursoNoEncontradoException("el usuario", id);
        }
    }

    private void validar(Usuario usuario, boolean requiereContrasena) {
        if (usuario == null) {
            throw new IllegalArgumentException("Los datos del usuario son obligatorios.");
        }
        usuario.setDocumento(validarTexto(usuario.getDocumento(), "El documento", LONGITUD_MAXIMA_DOCUMENTO));
        usuario.setNombres(validarTexto(usuario.getNombres(), "Los nombres", LONGITUD_MAXIMA_NOMBRES));
        usuario.setApellidos(validarTexto(usuario.getApellidos(), "Los apellidos", LONGITUD_MAXIMA_APELLIDOS));
        usuario.setCorreo(validarTexto(usuario.getCorreo(), "El correo", LONGITUD_MAXIMA_CORREO));

        if (!usuario.getCorreo().matches(FORMATO_CORREO)) {
            throw new IllegalArgumentException("El correo no tiene un formato válido.");
        }
        if (usuario.getPerfilId() <= 0) {
            throw new IllegalArgumentException("El perfil es obligatorio y debe tener un id válido.");
        }
        if (usuario.getFechaNacimiento() == null) {
            throw new IllegalArgumentException("La fecha de nacimiento es obligatoria.");
        }
        if (requiereContrasena && (usuario.getContrasena() == null || usuario.getContrasena().isBlank())) {
            throw new IllegalArgumentException("La contraseña es obligatoria.");
        }
        if (!requiereContrasena && usuario.getContrasena() != null && usuario.getContrasena().isBlank()) {
            throw new IllegalArgumentException("La contraseña no puede estar vacía.");
        }

        if (usuario.getTelefono() != null && usuario.getTelefono().length() > LONGITUD_MAXIMA_TELEFONO) {
            throw new IllegalArgumentException("El teléfono no puede superar 20 caracteres.");
        }
        if (usuario.getDireccion() != null && usuario.getDireccion().length() > LONGITUD_MAXIMA_DIRECCION) {
            throw new IllegalArgumentException("La dirección no puede superar 200 caracteres.");
        }
        if (usuario.getTelefono() != null) {
            usuario.setTelefono(usuario.getTelefono().trim());
        }
        if (usuario.getDireccion() != null) {
            usuario.setDireccion(usuario.getDireccion().trim());
        }
    }

    private String validarTexto(String valor, String campo, int longitudMaxima) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(campo + " es obligatorio.");
        }
        String texto = valor.trim();
        if (texto.length() > longitudMaxima) {
            throw new IllegalArgumentException(campo + " no puede superar " + longitudMaxima + " caracteres.");
        }
        return texto;
    }

    private void validarDatosUnicos(Usuario usuario, Integer idExcluir) throws SQLException {
        if (repositorio.existeDocumento(usuario.getDocumento(), idExcluir)) {
            throw new IllegalArgumentException("Ya existe un usuario con ese documento.");
        }
        if (repositorio.existeCorreo(usuario.getCorreo(), idExcluir)) {
            throw new IllegalArgumentException("Ya existe un usuario con ese correo.");
        }
    }

    private void validarPerfil(int perfilId) throws SQLException {
        if (!repositorio.existePerfilActivo(perfilId)) {
            throw new IllegalArgumentException("El perfil indicado no existe o está borrado.");
        }
    }

    private void validarMayorDeEdad(LocalDate fechaNacimiento) {
        if (fechaNacimiento.isAfter(LocalDate.now().minusYears(18))) {
            throw new IllegalArgumentException("El usuario debe ser mayor de 18 años.");
        }
    }
}
