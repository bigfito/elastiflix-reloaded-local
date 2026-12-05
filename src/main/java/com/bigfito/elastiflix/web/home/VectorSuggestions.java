package com.bigfito.elastiflix.web.home;

import java.util.ArrayList;
import java.util.List;

import com.bigfito.elastiflix.web.locale.SupportedLocale;

/**
 * Sugerencias vectoriales en español e inglés. La posición de cada película cambia con el campo.
 *
 * <p>Posiciones medidas el 2026-12-04 con Qwen3-Embedding-0.6B (TEI) sobre las 6 899 películas de
 * {@code elastiflix-reloaded-20261204-202843}, con {@code k = 100} y 200 candidatos, en el orden
 * {@code plot_256 plot_512 plot_1024}; {@code 0} es fuera de los 100. La posición depende solo del texto, no del
 * idioma de la interfaz. Las consultas son datos de cada idioma; las etiquetas salen del catálogo de mensajes.</p>
 */
final class VectorSuggestions {

    private static final List<String> FIELDS = List.of("plot_256", "plot_512", "plot_1024");
    private static final String WALL_E = "WALL·E";
    private static final String ROBOT_ES = "un robot solitario que limpia la Tierra";
    private static final String ROBOT_EN = "a lonely robot cleaning up Earth";
    private static final String ROBOT = "🤖";
    private static final String ROBOT_ES_RANKS = "6 2 5";
    private static final String ROBOT_EN_RANKS = "3 1 1";

    private static final List<Example> SPANISH = List.of(
            new Example("Titanic", "🚢", "un romance a bordo del transatlántico que se hunde en el Atlántico Norte "
                    + "en 1912", "9 4 3", false),
            new Example("Inception", "🌀", "un ladrón roba secretos entrando en los sueños de las personas",
                    "0 5 1", false),
            new Example(WALL_E, ROBOT, ROBOT_ES, ROBOT_ES_RANKS, false),
            new Example(WALL_E, ROBOT, ROBOT_EN, ROBOT_EN_RANKS, true),
            new Example("Life of Pi", "🐅", "tras el naufragio de un barco, un adolescente indio queda a la deriva "
                    + "en un bote con un tigre de Bengala", "47 6 9", false),
            new Example("Spirited Away", "🏮", "una niña queda atrapada en un mundo de espíritus y trabaja en una "
                    + "casa de baños para salvar a sus padres convertidos en cerdos", "5 5 5", false),
            new Example("E.T.", "🚲",
                    "un niño esconde a un pequeño extraterrestre perdido y lo ayuda a volver a su planeta",
                    "2 1 1", false));

    private static final List<Example> ENGLISH = List.of(
            new Example("Titanic", "🚢", "a romance aboard the ocean liner that sinks in the North Atlantic in 1912",
                    "2 1 1", false),
            new Example("Inception", "🌀", "a thief steals secrets by entering people's dreams", "4 1 1", false),
            new Example(WALL_E, ROBOT, ROBOT_EN, ROBOT_EN_RANKS, false),
            new Example(WALL_E, ROBOT, ROBOT_ES, ROBOT_ES_RANKS, true),
            new Example("Life of Pi", "🐅", "after a shipwreck, an Indian teenager drifts at sea in a lifeboat with "
                    + "a Bengal tiger", "20 4 4", false),
            new Example("Spirited Away", "🏮", "a girl is trapped in a spirit world and works in a bathhouse "
                    + "to save her parents, who were turned into pigs", "4 3 1", false),
            new Example("E.T.", "🚲", "a boy hides a small lost alien and helps him get back to his planet",
                    "2 2 2", false));

    private VectorSuggestions() {
    }

    /**
     * Un conjunto por campo de vector, con k 100 y 200 candidatos.
     *
     * @param tags etiquetas en el idioma de la persona
     * @return los tres conjuntos, ocultos al empezar
     */
    static List<SuggestionSet> all(SuggestionTags tags) {
        List<Example> examples = SupportedLocale.isEnglish(tags.locale()) ? ENGLISH : SPANISH;
        List<SuggestionSet> sets = new ArrayList<>();
        for (int index = 0; index < FIELDS.size(); index++) {
            String field = FIELDS.get(index);
            List<SuggestionLink> links = new ArrayList<>();
            for (Example example : examples) {
                links.add(example.link(field, index, tags));
            }
            sets.add(new SuggestionSet("vectorial-" + field, false, List.copyOf(links)));
        }
        return List.copyOf(sets);
    }

    /**
     * Una consulta de ejemplo y la posición medida de su película en cada campo.
     *
     * @param movie         película que debería encontrar
     * @param emoji         icono de la sugerencia
     * @param query         consulta
     * @param ranks         posiciones en {@code plot_256 plot_512 plot_1024}, separadas por espacios
     * @param otherLanguage {@code true} si la consulta está en el otro idioma
     */
    private record Example(String movie, String emoji, String query, String ranks, boolean otherLanguage) {

        SuggestionLink link(String field, int index, SuggestionTags tags) {
            String tag = tags.place(movie, ranks.split(" ")[index]);
            if (otherLanguage) {
                tag = tags.otherLanguage(tag);
            }
            return new SuggestionLink(query, tag, emoji, SearchHref.vector(query, field));
        }
    }
}
