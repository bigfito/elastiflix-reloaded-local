# 🎯 Harness de relevancia

**Español** · [English](#-relevance-harness)

Mide con [`_rank_eval`](https://www.elastic.co/docs/reference/elasticsearch/rest-apis/search-rank-eval) qué tan bien
ordena cada modo de búsqueda un conjunto fijo de consultas con juicios graduados, y falla si alguna métrica baja de su
mínimo.

## Qué compara

| Configuración | Qué es |
|---|---|
| `bm25_title` | Full-text, `match` sobre `title` (lo que hace la aplicación por defecto) |
| `bm25_multi_match` | Full-text, `multi_match` sobre `title` y `original_title` |
| `bm25_plot` | Full-text, `match` sobre la sinopsis (`plot`) |
| `knn_plot_256` · `knn_plot_512` · `knn_plot_1024` | Vectorial con cada número de dimensiones |
| `rrf_title_knn256` · `rrf_title_knn1024` | Híbrida RRF: `match` sobre `title` más k-NN (la primera es la combinación por defecto) |
| `rrf_plot_knn256` · `rrf_plot_knn1024` | Híbrida RRF: `match` sobre `plot` más k-NN |

Todas usan los valores por defecto de la página de Inicio (`OR`, `k = 100`, `num_candidates = 200`). Las peticiones
salen de los **mismos armadores que usa la aplicación** y el vector de cada consulta del mismo TEI con
Qwen3-Embedding-0.6B, así que el harness mide lo que la aplicación envía. Excepción: las configuraciones `rrf_*` todavía
se evalúan con `_rank_eval` solo sobre su parte léxica, porque la aplicación fusiona las dos listas en Java y
`_rank_eval` evalúa una sola búsqueda. Calcular sus métricas híbridas en Java está pendiente.

## Métricas

Todas sobre los 10 primeros resultados. Para MRR, precision y recall, una película es relevante con calificación 2 o 3;
nDCG usa la calificación completa. Una película sin calificar cuenta como no relevante.

| Métrica | Pregunta que responde |
|---|---|
| `mrr@10` | ¿En qué posición aparece la primera película relevante? |
| `p@10` | ¿Qué fracción de los 10 resultados es relevante? |
| `recall@10` | ¿Qué fracción de las películas relevantes aparece en los 10 primeros? |
| `ndcg@10` | ¿Están las mejores calificaciones arriba? |

## Medición actual · Qwen3-Embedding-0.6B

Estudio de viabilidad del 2 dic 2026: Elasticsearch 9.5.7 local, las mismas 40 consultas, 6 899 películas y
Qwen3-Embedding-0.6B servido por TEI. Las configuraciones `rrf_*` se midieron con RRF calculado del lado del cliente,
como lo hace la aplicación. La última columna cuenta en cuántas de las 40 consultas la película buscada quedó primera,
entre las 5 primeras y entre las 10 primeras.

| Configuración | MRR@10 | nDCG@10 | 1.er lugar / top 5 / top 10 |
|---|---|---|---|
| `bm25_title` | 0.125 | 0.115 | 5 / 5 / 5 |
| `bm25_multi_match` | 0.125 | 0.117 | 5 / 5 / 5 |
| `bm25_plot` | 0.331 | 0.304 | 10 / 17 / 19 |
| `knn_plot_256` | 0.484 | 0.447 | 11 / 24 / 29 |
| `knn_plot_512` | 0.571 | 0.524 | 16 / 28 / 30 |
| `knn_plot_1024` | 0.528 | 0.507 | 14 / 27 / 32 |
| `rrf_title_knn256` | 0.305 | 0.306 | 7 / 16 / 22 |
| `rrf_title_knn1024` | 0.322 | 0.340 | 7 / 17 / 26 |
| `rrf_plot_knn256` | 0.496 | 0.449 | 15 / 24 / 29 |
| `rrf_plot_knn1024` | 0.520 | 0.481 | 17 / 24 / 30 |

nDCG@10 por grupo (es · trama / en · trama / es · título / en · título): `knn_plot_1024` 0.491 / 0.625 / 0.079 /
0.629; `rrf_title_knn256` 0.257 / 0.265 / 0.015 / 0.867; `rrf_plot_knn1024` 0.345 / 0.683 / 0.034 / 0.726.

- **Juicios pendientes.** 599 pares (consulta, película) del top 10 de Qwen3 todavía no tienen juicio y cuentan como no
  relevantes, así que Qwen3 puede estar algo submedido. Califícalos con `pending.jsonl` (ver «Cómo correrlo»).
- **Frente al modelo anterior.** En este harness Qwen3 queda claramente por debajo: la medición M4 de la ronda 4, con
  jina-embeddings-v5-omni-small en Elasticsearch Serverless, dio 0.745 de nDCG@10 en `knn_plot_1024`.
- **Mínimos.** Los de `thresholds.json` son esta medición menos 0.05, redondeados hacia abajo a 2 decimales.
- **Criterio.** Desde la ronda 4, un cambio se acepta según las configuraciones `knn_*` y `rrf_title_knn*`;
  `bm25_plot` y `rrf_plot_*` solo se informan, porque las consultas de trama se escribieron con el vocabulario de las
  sinopsis que la ronda quitó (D-08, R-14 en [`data-quality/BITACORA.md`](../data-quality/BITACORA.md)).

## Archivos

| Archivo | Contenido |
|---|---|
| [`judgments.jsonl`](judgments.jsonl) | 40 consultas (20 en español, 20 en inglés; 30 describen la trama y 10 buscan por título) con sus juicios |
| [`thresholds.json`](thresholds.json) | Mínimo de cada métrica por configuración: el gate |

Cada línea de `judgments.jsonl`:

```json
{"id": "es-plot-01", "lang": "es", "kind": "plot", "text": "un transatlántico de lujo choca con un iceberg…",
 "target": "597", "ratings": {"597": 3, "44918": 2, "1701": 0}}
```

Los juicios van por `id` de película, no por índice: cada carga bulk crea un índice nuevo y el harness resuelve el
alias en cada corrida.

### Escala

| Calificación | Consulta de trama (`plot`) | Consulta de título (`title`) |
|---|---|---|
| **3** | La película buscada, o una nueva versión de la misma historia | La película buscada, o una nueva versión |
| **2** | Cumple lo esencial de la descripción | Otra película de la saga, si la consulta nombra la saga en general («star wars») |
| **1** | Comparte un elemento central, pero cuenta otra historia | Secuela, precuela o derivada, si la consulta nombra una película concreta |
| **0** | No relevante: solo coinciden palabras sueltas o el género | No relevante |

## Cómo correrlo

Necesita `.env` con el clúster local, TEI en marcha y el catálogo de referencia de 6 899 películas ([`data/`](../data/README.md)); con otro catálogo, la
prueba se omite y el build sale en verde igual: una medición vale solo si `target/eval/report.md` se
reescribió en esa corrida y su tercera línea nombra el índice esperado. Solo lee: no crea ni borra índices.

```bash
./mvnw verify -Pit -Dit.test=RelevanceIT
```

También corre con el resto de las pruebas de integración en `./mvnw verify -Pit`. Deja dos archivos en `target/eval/`:

- `report.md`: promedios por configuración, desglose por idioma y tipo de consulta, y la posición de la película
  buscada en cada consulta.
- `pending.jsonl`: películas que aparecen en algún top 10 sin juicio, con su título, año y resumen. Para calificarlas,
  agrega cada `movie` con su calificación a `ratings` de su consulta en `judgments.jsonl` y vuelve a correr.

Si cambias el modelo, el mapping o una configuración y las métricas mejoran, sube los mínimos de `thresholds.json`:
cada mínimo es la medición menos 0.05, redondeado hacia abajo a 2 decimales.
Si bajan a propósito, explica el cambio en el commit. Los mínimos dejan margen porque el k-NN es aproximado: al
reconstruir el índice, una película al borde puede moverse un lugar.

---

# 🎯 Relevance harness

[Español](#-harness-de-relevancia) · **English**

It uses [`_rank_eval`](https://www.elastic.co/docs/reference/elasticsearch/rest-apis/search-rank-eval) to measure how
well each search mode ranks a fixed set of queries with graded judgments, and it fails if any metric drops below its
minimum.

## What it compares

| Configuration | What it is |
|---|---|
| `bm25_title` | Full-text, `match` on `title` (the app's default) |
| `bm25_multi_match` | Full-text, `multi_match` on `title` and `original_title` |
| `bm25_plot` | Full-text, `match` on the plot (`plot`) |
| `knn_plot_256` · `knn_plot_512` · `knn_plot_1024` | Vector search with each number of dimensions |
| `rrf_title_knn256` · `rrf_title_knn1024` | Hybrid RRF: `match` on `title` plus k-NN (the first is the default combination) |
| `rrf_plot_knn256` · `rrf_plot_knn1024` | Hybrid RRF: `match` on `plot` plus k-NN |

They all use the Home page defaults (`OR`, `k = 100`, `num_candidates = 200`). The requests come from **the same
builders the app uses**, and each query vector from the same TEI with Qwen3-Embedding-0.6B, so the harness measures what
the app sends. Exception: the `rrf_*` configurations are still evaluated with `_rank_eval` on their lexical part only,
because the app fuses the two lists in Java and `_rank_eval` evaluates a single search. Computing their hybrid metrics
in Java is pending work.

## Metrics

All over the top 10 results. For MRR, precision, and recall, a movie is relevant with a rating of 2 or 3; nDCG uses the
full rating. An unrated movie counts as not relevant.

| Metric | Question it answers |
|---|---|
| `mrr@10` | At what position does the first relevant movie appear? |
| `p@10` | What fraction of the 10 results is relevant? |
| `recall@10` | What fraction of the relevant movies appears in the top 10? |
| `ndcg@10` | Are the best ratings at the top? |

## Current measurement · Qwen3-Embedding-0.6B

Feasibility study of 2 Dec 2026: local Elasticsearch 9.5.7, the same 40 queries, 6,899 movies, and
Qwen3-Embedding-0.6B served by TEI. The `rrf_*` configurations were measured with RRF computed client-side, the way the
app does it. The last column counts in how many of the 40 queries the movie sought ranked first, in the top 5, and in
the top 10.

| Configuration | MRR@10 | nDCG@10 | 1st / top 5 / top 10 |
|---|---|---|---|
| `bm25_title` | 0.125 | 0.115 | 5 / 5 / 5 |
| `bm25_multi_match` | 0.125 | 0.117 | 5 / 5 / 5 |
| `bm25_plot` | 0.331 | 0.304 | 10 / 17 / 19 |
| `knn_plot_256` | 0.484 | 0.447 | 11 / 24 / 29 |
| `knn_plot_512` | 0.571 | 0.524 | 16 / 28 / 30 |
| `knn_plot_1024` | 0.528 | 0.507 | 14 / 27 / 32 |
| `rrf_title_knn256` | 0.305 | 0.306 | 7 / 16 / 22 |
| `rrf_title_knn1024` | 0.322 | 0.340 | 7 / 17 / 26 |
| `rrf_plot_knn256` | 0.496 | 0.449 | 15 / 24 / 29 |
| `rrf_plot_knn1024` | 0.520 | 0.481 | 17 / 24 / 30 |

nDCG@10 by group (es · plot / en · plot / es · title / en · title): `knn_plot_1024` 0.491 / 0.625 / 0.079 / 0.629;
`rrf_title_knn256` 0.257 / 0.265 / 0.015 / 0.867; `rrf_plot_knn1024` 0.345 / 0.683 / 0.034 / 0.726.

- **Pending judgments.** 599 (query, movie) pairs in Qwen3's top 10 have no judgment yet and count as not relevant, so
  Qwen3 may be somewhat under-measured. Rate them with `pending.jsonl` (see «How to run it»).
- **Against the previous model.** On this harness Qwen3 is clearly below it: the M4 measurement of quality round 4,
  with the previous model, gave an nDCG@10 of 0.745 for `knn_plot_1024`.
- **Minimums.** The ones in `thresholds.json` are this measurement minus 0.05, rounded down to 2 decimals.
- **Criterion.** Since quality round 4, a change is accepted on the `knn_*` and `rrf_title_knn*` configurations;
  `bm25_plot` and `rrf_plot_*` are only reported, because the plot queries were written with the vocabulary of the
  plots the round removed (D-08, R-14 in [`data-quality/BITACORA.md`](../data-quality/BITACORA.md), in Spanish).

## Files

| File | Contents |
|---|---|
| [`judgments.jsonl`](judgments.jsonl) | 40 queries (20 in Spanish, 20 in English; 30 describe the plot and 10 search by title) with their judgments |
| [`thresholds.json`](thresholds.json) | The minimum of each metric per configuration: the gate |

Judgments are keyed by movie `id`, not by index: every bulk load creates a new index, and the harness resolves the
alias on each run. The rating scale is the table in the Spanish section above: **3** the movie sought (or a remake),
**2** matches the essentials of the description (or, for a franchise query, another film of the franchise), **1**
shares one central element (or is a sequel when the query names a specific film), **0** not relevant.

## How to run it

It needs `.env` with the local cluster, TEI running, and the 6,899-movie reference catalog ([`data/`](../data/README.md)); with any other catalog the test
is skipped and the build still ends green: a measurement only counts if `target/eval/report.md` was rewritten
in that run and its third line names the expected index. It only reads: it never creates or deletes indices.

```bash
./mvnw verify -Pit -Dit.test=RelevanceIT
```

It also runs with the rest of the integration tests in `./mvnw verify -Pit`. It leaves two files in `target/eval/`:

- `report.md`: averages per configuration, a breakdown by language and query kind, and the position of the movie sought
  for each query.
- `pending.jsonl`: movies that appear in some top 10 without a judgment, with their title, year, and overview. To rate
  them, add each `movie` with its rating to its query's `ratings` in `judgments.jsonl` and run it again.

If you change the model, the mapping, or a configuration and the metrics improve, raise the minimums in
`thresholds.json`: each minimum is the measurement minus 0.05, rounded down to 2 decimals. If they drop on purpose, explain the change in the commit. The minimums leave a margin because k-NN
is approximate: when the index is rebuilt, a movie at the edge can move one place.
