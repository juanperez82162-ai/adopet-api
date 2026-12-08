package co.edu.poli.ces3.adopet.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class JsonUtil {

    public static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(LocalDate.class,
                    (JsonSerializer<LocalDate>) (fecha, tipo, contexto) ->
                            fecha == null ? null : new JsonPrimitive(fecha.toString()))
            .registerTypeAdapter(LocalDate.class,
                    (com.google.gson.JsonDeserializer<LocalDate>) (json, tipo, contexto) ->
                            json == null || json.isJsonNull() ? null : LocalDate.parse(json.getAsString()))
            .registerTypeAdapter(LocalDateTime.class,
                    (JsonSerializer<LocalDateTime>) (fecha, tipo, contexto) ->
                            fecha == null ? null : new JsonPrimitive(fecha.toString()))
            .registerTypeAdapter(LocalDateTime.class,
                    (com.google.gson.JsonDeserializer<LocalDateTime>) (json, tipo, contexto) ->
                            json == null || json.isJsonNull() ? null : LocalDateTime.parse(json.getAsString()))
            .create();

    private JsonUtil() {
    }

    public static void escribirJson(HttpServletResponse respuesta, int codigo, Object contenido)
            throws IOException {
        respuesta.setStatus(codigo);
        respuesta.setContentType("application/json");
        respuesta.setCharacterEncoding("UTF-8");
        respuesta.getWriter().write(GSON.toJson(contenido));
    }

    public static void responderError(HttpServletResponse respuesta, int codigo, String mensaje)
            throws IOException {
        escribirJson(respuesta, codigo, new ErrorJson(mensaje));
    }

    private record ErrorJson(String error) {
    }
}
