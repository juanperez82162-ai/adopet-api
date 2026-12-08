package co.edu.poli.ces3.adopet.util;

public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String recurso, int id) {
        super("No se encontró " + recurso + " con id " + id + ".");
    }
}
