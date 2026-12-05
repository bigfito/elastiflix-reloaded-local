package com.bigfito.elastiflix.core.config;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.boot.env.OriginTrackedMapPropertySource;
import org.springframework.boot.env.PropertySourceLoader;
import org.springframework.boot.origin.OriginTrackedValue;
import org.springframework.boot.origin.TextResourceOrigin;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.Resource;

/**
 * Lee {@code .cluster/elasticsearch.env}, {@code .env} y {@code .env.local} como los lee Bash con
 * {@code set -a; . ./.env}, para que un mismo archivo sirva a la aplicación y a la terminal.
 *
 * <p>{@code application.yml} los importa con la pista {@code [.dotenv]}. Reglas:</p>
 * <ul>
 *   <li>Una línea vacía o que empieza con {@code #} se ignora, igual que una línea sin {@code =}.</li>
 *   <li>Se admite el prefijo {@code export}.</li>
 *   <li>Un valor entre comillas dobles o simples se toma sin ellas y tal cual, barras invertidas incluidas
 *       ({@code 'E:\certs\ca.crt'}). No hay secuencias de escape.</li>
 *   <li>Un valor sin comillas termina antes de un {@code #} precedido de espacio, que inicia un comentario.</li>
 * </ul>
 *
 * <p>El formato {@code .properties} que se usaba antes conservaba las comillas como parte del valor y convertía
 * {@code \0} en {@code 0}: una instrucción de TEI entrecomillada llegaba al modelo con comillas y una ruta de
 * Windows perdía sus separadores.</p>
 */
public final class DotenvPropertySourceLoader implements PropertySourceLoader {

    /** Extensión que activa este cargador en {@code spring.config.import}: {@code file:.env[.dotenv]}. */
    public static final String EXTENSION = "dotenv";

    private static final String EXPORT_PREFIX = "export ";
    private static final char BYTE_ORDER_MARK = '\uFEFF';

    @Override
    public String[] getFileExtensions() {
        return new String[] {EXTENSION};
    }

    @Override
    public List<PropertySource<?>> load(String name, Resource resource) throws IOException {
        List<String> lines;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            lines = reader.lines().toList();
        }
        Map<String, OriginTrackedValue> values = new LinkedHashMap<>();
        for (int index = 0; index < lines.size(); index++) {
            String line = index == 0 ? stripByteOrderMark(lines.get(index)) : lines.get(index);
            addEntry(values, line, new TextResourceOrigin(resource, new TextResourceOrigin.Location(index, 0)));
        }
        if (values.isEmpty()) {
            return List.of();
        }
        return List.of(new OriginTrackedMapPropertySource(name, Collections.unmodifiableMap(values), true));
    }

    /**
     * Interpreta el valor a la derecha del {@code =}, ya sin espacios en los extremos.
     *
     * @param raw texto tras el signo igual
     * @return valor sin comillas ni comentario final
     */
    static String value(String raw) {
        String text = raw.strip();
        if (text.length() >= 2 && isQuote(text.charAt(0))) {
            int closing = text.indexOf(text.charAt(0), 1);
            if (closing > 0) {
                return text.substring(1, closing);
            }
        }
        return withoutComment(text);
    }

    private static void addEntry(Map<String, OriginTrackedValue> values, String line, TextResourceOrigin origin) {
        String text = line.strip();
        if (text.isEmpty() || text.charAt(0) == '#') {
            return;
        }
        if (text.startsWith(EXPORT_PREFIX)) {
            text = text.substring(EXPORT_PREFIX.length()).stripLeading();
        }
        int equals = text.indexOf('=');
        if (equals <= 0) {
            return;
        }
        String key = text.substring(0, equals).strip();
        values.put(key, OriginTrackedValue.of(value(text.substring(equals + 1)), origin));
    }

    private static String withoutComment(String text) {
        for (int index = 1; index < text.length(); index++) {
            if (text.charAt(index) == '#' && Character.isWhitespace(text.charAt(index - 1))) {
                return text.substring(0, index).stripTrailing();
            }
        }
        return text;
    }

    private static boolean isQuote(char character) {
        return character == '"' || character == '\'';
    }

    private static String stripByteOrderMark(String line) {
        return !line.isEmpty() && line.charAt(0) == BYTE_ORDER_MARK ? line.substring(1) : line;
    }
}
