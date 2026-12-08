package co.edu.poli.ces3.adopet.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class ConexionBD {

    private static final String URL_PREDETERMINADA = "jdbc:postgresql://localhost:5432/adopet";
    private static final String USUARIO_PREDETERMINADO = "adopet";
    private static final String CLAVE_PREDETERMINADA = "adopet123";

    // Carga el driver de PostgreSQL una sola vez.
    // En Tomcat es necesario: si no, aparece "No suitable driver".
    static {
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("No se encontró el driver de PostgreSQL", e);
        }
    }

    private ConexionBD() {
    }

    public static Connection obtenerConexion() throws SQLException {
        String url = obtenerVariable("DB_URL", URL_PREDETERMINADA);
        String usuario = obtenerVariable("DB_USER", USUARIO_PREDETERMINADO);
        String clave = obtenerVariable("DB_PASSWORD", CLAVE_PREDETERMINADA);
        return DriverManager.getConnection(url, usuario, clave);
    }

    private static String obtenerVariable(String nombre, String valorPredeterminado) {
        String valor = System.getenv(nombre);
        return valor == null || valor.isBlank() ? valorPredeterminado : valor;
    }
}