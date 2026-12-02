package com.bigfito.elastiflix.core.embedding;

import java.util.List;

/**
 * Genera vectores de 1024 dimensiones para una consulta o para una lista de sinopsis.
 *
 * <p>Quien llama entrega siempre el texto crudo, sin prefijos ni instrucciones de formato; cada proveedor
 * aplica internamente la representación y el tamaño de lote que su modelo requiere.</p>
 */
public interface EmbeddingService {

    /**
     * Convierte el texto crudo de una consulta de búsqueda en un vector de 1024 dimensiones.
     *
     * @param text consulta cruda escrita por la persona, sin prefijo ni instrucción
     * @return vector de 1024 dimensiones con valores finitos
     */
    float[] embedQuery(String text);

    /**
     * Convierte una lista de sinopsis crudas en sus vectores de 1024 dimensiones.
     *
     * @param texts sinopsis crudas, en el orden en que se esperan los vectores
     * @return un vector de 1024 dimensiones por cada texto, conservando el orden de entrada
     */
    List<float[]> embedDocuments(List<String> texts);
}
