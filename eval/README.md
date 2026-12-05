# 🎯 Harness de relevancia

**Español** · [English](#-relevance-harness)

Un *harness* de relevancia es una prueba automática que mide qué tan bien ordena cada modo de búsqueda un conjunto fijo
de 40 consultas con juicios graduados (calificaciones de 0 a 3 por película). Usa
[`_rank_eval`](https://www.elastic.co/docs/reference/elasticsearch/rest-apis/search-rank-eval) en full-text y
vectorial, y `RrfFusion` con las mismas métricas en Java en la híbrida. Falla si el
$\color{#1F6FA8}{\textsf{MRR@10 o el nDCG@10}}$ de alguna configuración baja de su mínimo en
[`thresholds.json`](thresholds.json); P@10 y Recall@10 se informan, pero no tienen mínimo.

> [!TIP]
> ¿Primera vez aquí? Lee «Métricas» y el [Glosario](#-glosario) antes de las tablas de resultados.

## 🧪 Qué compara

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
Qwen3-Embedding-0.6B, así que el harness mide exactamente lo que la aplicación ejecuta: las configuraciones `bm25_*` y
`knn_*` se evalúan con `_rank_eval`, y las híbridas (`rrf_*`) lanzan el mismo `_msearch` de dos búsquedas (`k = 100`
cada una con `HybridRequestBuilder`), fusionan ambas listas con `RrfFusion` y calculan las cuatro métricas en Java
(`RankMetrics`) con la misma definición que `_rank_eval`. En cada corrida, una prueba cruzada verifica que el cálculo
en Java coincida con `_rank_eval` sobre `bm25_title` y `knn_plot_1024` (diferencia < 0.001 por configuración y por
consulta).

## 📏 Métricas

Todas miran los 10 primeros resultados de cada consulta y se promedian sobre las 40 consultas. Para MRR, precision y
recall, una película es **relevante** con calificación 2 o 3; nDCG usa la calificación completa (0 a 3). Una película
sin calificar cuenta como no relevante.

| Métrica | Pregunta que responde | Cómo se calcula (por consulta) |
|---|---|---|
| `mrr@10` | ¿En qué posición aparece la primera película relevante? | 1 ÷ posición de la primera relevante en el top 10; 0 si no hay ninguna |
| `p@10` | ¿Qué fracción de los resultados es relevante? | Relevantes en el top 10 ÷ resultados devueltos (como máximo 10) |
| `recall@10` | ¿Qué fracción de las películas relevantes aparece en los 10 primeros? | Relevantes en el top 10 ÷ todas las relevantes juzgadas de la consulta |
| `ndcg@10` | ¿Están las mejores calificaciones arriba? | DCG ÷ DCG ideal (abajo) |

En nDCG, la película en la posición $i$ aporta una ganancia $2^{g} - 1$ (donde $g$ es su calificación) dividida por
un descuento $\log_2(i + 1)$. El DCG ideal hace la misma suma con todas las calificaciones de la consulta ordenadas de
mayor a menor, así que un orden perfecto da 1:

```math
\mathrm{nDCG@10} = \frac{\mathrm{DCG@10}}{\mathrm{IDCG@10}}, \qquad
\mathrm{DCG@10} = \sum_{i=1}^{10} \frac{2^{g_i} - 1}{\log_2(i + 1)}
```

Las columnas **Correcta 1.º**, **Top 5** y **Top 10** cuentan cuántas de las 40 consultas tienen su película buscada
(el campo `target` de `judgments.jsonl`) en la posición 1, entre las 5 primeras y entre las 10 primeras.

## Medición actual · Qwen3-Embedding-0.6B

Corrida de `CopySpreadIT` el 2026-12-04 sobre el catálogo reconstruido `elastiflix-reloaded-20261204-202843` en el
clúster de 3 nodos de `compose.yml` (Elasticsearch 9.5.7 local, las 40 consultas, 6 899 películas y
Qwen3-Embedding-0.6B servido por TEI). En las cuatro métricas, cada cifra es el rango entre la primaria (`es01`) y la
réplica (`es02`); si coinciden al redondear a tres decimales, se muestra un solo valor. Cada copia tiene su propio grafo
HNSW. Las `bm25_*` y `knn_*` se calcularon con `RankMetrics` sobre la lista de esa copia, y las `rrf_*` con `_msearch`,
`RrfFusion` y `RankMetrics`. Los conteos `Correcta 1.º / Top 5 / Top 10` y el desglose por tipo de consulta muestran el
rango observado en las cuatro corridas de `RelevanceIT` sobre ese mismo índice.

| Configuración | MRR@10 | P@10 | Recall@10 | nDCG@10 | Correcta 1.º | Top 5 | Top 10 |
|---|---|---|---|---|---|---|---|
| `bm25_title` | 0.125 | 0.023–0.025 | 0.114–0.117 | 0.115–0.116 | 5 | 5 | 5 |
| `bm25_multi_match` | 0.125 | 0.023–0.025 | 0.114–0.117 | 0.117–0.118 | 5 | 5 | 5 |
| `bm25_plot` | 0.330 | 0.065 | 0.403 | 0.303 | 10 | 17 | 19 |
| `knn_plot_256` | 0.484–0.485 | 0.098 | 0.636 | 0.447 | 11 | 24 | 29 |
| `knn_plot_512` | 0.546–0.571 | 0.100–0.103 | 0.639–0.664 | 0.501–0.524 | 15–16 | 27–28 | 29–30 |
| `knn_plot_1024` | 0.528 | 0.110 | 0.700 | 0.507 | 14 | 27 | 32 |
| `rrf_title_knn256` | 0.304–0.305 | 0.078 | 0.491 | 0.306 | 7 | 16 | 22 |
| `rrf_title_knn1024` | 0.321 | 0.085 | 0.539 | 0.340 | 7 | 17 | 26 |
| `rrf_plot_knn256` | 0.494 | 0.095 | 0.619 | 0.450–0.451 | 15 | 24 | 29 |
| `rrf_plot_knn1024` | 0.520–0.521 | 0.098 | 0.644 | 0.481–0.482 | 17 | 24 | 30 |

nDCG@10 por tipo de consulta:

| Configuración | es · trama (15) | en · trama (15) | es · título (5) | en · título (5) |
|---|---|---|---|---|
| `bm25_title` | 0.000 | 0.002 | 0.000 | 0.914–0.921 |
| `bm25_multi_match` | 0.007 | 0.000 | 0.000 | 0.914–0.921 |
| `bm25_plot` | 0.000 | 0.595 | 0.000 | 0.641 |
| `knn_plot_256` | 0.448 | 0.514–0.515 | 0.017 | 0.673 |
| `knn_plot_512` | 0.450–0.511 | 0.647 | 0.038 | 0.680 |
| `knn_plot_1024` | 0.491 | 0.625 | 0.079 | 0.629 |
| `rrf_title_knn256` | 0.257 | 0.265 | 0.015 | 0.867 |
| `rrf_title_knn1024` | 0.276 | 0.335–0.336 | 0.039 | 0.846 |
| `rrf_plot_knn256` | 0.272 | 0.665–0.667 | 0.006 | 0.781 |
| `rrf_plot_knn1024` | 0.345 | 0.685–0.687 | 0.034 | 0.726 |

- **Juicios pendientes.** 763 pares (consulta, película) de algún top 10 de las 10 configuraciones todavía no tienen
  juicio y cuentan como no relevantes, así que Qwen3 puede estar algo submedido. Es el contenido de `pending.jsonl`
  de la última corrida de `RelevanceIT` de esta misma fecha. Califícalos con ese archivo (ver «Cómo correrlo»).
- **Frente al modelo anterior.** En este harness Qwen3 queda claramente por debajo: la medición M4 de la ronda 4 de
  calidad, con el modelo de embeddings anterior, dio 0.745 de nDCG@10 en `knn_plot_1024` (§6 de
  [`data-quality/BITACORA.md`](../data-quality/BITACORA.md#6-métricas-de-relevancia)). No es una comparación
  controlada: cambian a la vez el modelo, el clúster y la fecha.
- **Mínimos.** Solo MRR@10 y nDCG@10 tienen mínimo. Los de `thresholds.json` son el menor valor entre el mínimo
  vigente (fijado en mediciones anteriores del mismo catálogo) y el candidato de `elastiflix-reloaded-20261204-202843`
  (2026-12-04: peor copia menos 0.05, redondeado hacia abajo a 2 decimales; regla
  `final = min(vigente, candidato)`). Ningún candidato del índice nuevo quedó por debajo de los mínimos vigentes, así
  que `thresholds.json` no cambió; los rangos de posiciones de `VectorSearchIT` (`positions.md`) tampoco cambiaron.

| Configuración | MRR vigente | Candidato 2026-12-04 | nDCG vigente | Candidato 2026-12-04 |
|---|---|---|---|---|
| `bm25_title` | 0.07 | 0.07 | 0.06 | 0.06 |
| `bm25_multi_match` | 0.07 | 0.07 | 0.06 | 0.06 |
| `bm25_plot` | 0.28 | 0.28 | 0.25 | 0.25 |
| `knn_plot_256` | 0.43 | 0.43 | 0.39 | 0.39 |
| `knn_plot_512` | 0.47 | 0.49 | 0.42 | 0.45 |
| `knn_plot_1024` | 0.47 | 0.47 | 0.45 | 0.45 |
| `rrf_title_knn256` | 0.25 | 0.25 | 0.25 | 0.25 |
| `rrf_title_knn1024` | 0.26 | 0.27 | 0.28 | 0.28 |
| `rrf_plot_knn256` | 0.44 | 0.44 | 0.39 | 0.39 |
| `rrf_plot_knn1024` | 0.47 | 0.47 | 0.43 | 0.43 |

> [!NOTE]
> Los candidatos se calculan con los valores **sin redondear** de `target/eval/copies.json`, así que pueden quedar una
> centésima por debajo de lo que sugiere la cifra redondeada. Ejemplo: el nDCG@10 de `rrf_title_knn1024` se muestra
> como 0.340, pero vale 0.3399…; 0.3399… − 0.05 = 0.2899…, que redondeado hacia abajo da 0.28, no 0.29.

- **Criterio.** Desde la ronda 4, un cambio se acepta según las configuraciones `knn_*` y `rrf_title_knn*`;
  `bm25_plot` y `rrf_plot_*` solo se informan, porque las consultas de trama se escribieron con el vocabulario de las
  sinopsis que la ronda quitó (D-08 en [`data-quality/BITACORA.md`](../data-quality/BITACORA.md) y
  [R-14](../data-quality/bitacora/R-14.md)).

## 📁 Archivos

| Archivo | Contenido |
|---|---|
| [`judgments.jsonl`](judgments.jsonl) | 40 consultas (20 en español, 20 en inglés; 30 describen la trama y 10 buscan por título) con sus juicios |
| [`thresholds.json`](thresholds.json) | Mínimo de MRR@10 y nDCG@10 por configuración: el *gate* (la comprobación que hace fallar el build). P@10 y Recall@10 no tienen mínimo |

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

## ▶️ Cómo correrlo

Necesita el stack de `compose.yml` en marcha —con lo que la prueba toma las credenciales de `.cluster/elasticsearch.env`
automáticamente y llega a TEI en `127.0.0.1:8085`— (o un Elasticsearch configurado en `.env`/`.env.local`, con TEI) y
el catálogo de referencia de 6 899 películas ([`data/`](../data/README.md)); con otro catálogo, la prueba se omite y
el build sale en verde igual: una medición vale solo si `target/eval/report.md` se reescribió en esa corrida y su
tercera línea nombra el índice esperado. Solo lee: no crea ni borra índices.

```bash
./mvnw verify -Pit -Dit.test=RelevanceIT
```

`RelevanceIT` también corre con el resto de las pruebas de integración en `./mvnw verify -Pit`. Deja dos archivos en
`target/eval/`:

- `report.md`: promedios por configuración, desglose por idioma y tipo de consulta, y la posición de la película
  buscada en cada consulta.
- `pending.jsonl`: películas que aparecen en algún top 10 sin juicio, con su título, año y resumen. Para calificarlas,
  agrega cada `movie` con su calificación a `ratings` de su consulta en `judgments.jsonl` y vuelve a correr.

### Medición por copia

Cada copia del shard (primaria y réplica) construye su propio grafo HNSW, así que el k-NN aproximado puede
cambiar según el nodo que responda. `CopySpreadIT` mide las 10 configuraciones en cada copia `STARTED` del índice
concreto del alias, fijando la copia con `preference=_only_nodes:<nodo>` (en `_search` y en las dos cabeceras del
`_msearch`). Full-text usa el cuerpo de `FullTextRequestBuilder` con tamaño 10; k-NN usa `VectorRequestBuilder` con
`k = 100` y se queda con los 10 primeros; la híbrida usa `HybridRequestBuilder` con el mismo `preference` en las dos
búsquedas, fusiona con `RrfFusion` y calcula las métricas con `RankMetrics`.

No corre en un `./mvnw verify -Pit` normal. Después de reconstruir el catálogo:

```bash
./mvnw verify -Pit -Dit.test=CopySpreadIT -Deval.copies=true
```

Escribe `target/eval/copies.md`, `target/eval/copies.json` y `target/eval/positions.md`: las cuatro métricas por
configuración y copia, la medición más baja, el mínimo candidato que saldría de restarle 0.05 y redondear hacia abajo a
2 decimales, y las posiciones de `VectorSearchIT` por copia. Para `bm25_*` y `knn_*` comprueba que `_rank_eval` coincida
(< 0.001) con alguna de las copias. Solo lee.

> [!IMPORTANT]
> **Cuándo cambiar los mínimos.** Si cambias a propósito el modelo, el mapping o una configuración y las métricas
> mejoran, sube los mínimos de `thresholds.json` al candidato de `target/eval/copies.json` (peor copia − 0.05,
> redondeado hacia abajo a 2 decimales). Si solo reconstruiste el índice, aplica `final = min(vigente, candidato)`: un
> mínimo nunca sube por el ruido de HNSW. Si bajan a propósito, explícalo en el commit.

Los mínimos dejan margen porque el k-NN es aproximado: al reconstruir el índice, una película al borde puede moverse un
lugar.

## 📖 Glosario

| Término | Qué significa aquí |
|---|---|
| Juicio graduado | Calificación de 0 a 3 que dice cuánto sirve una película para una consulta (ver «Escala») |
| BM25 | Puntuación léxica de Elasticsearch: premia las palabras de la consulta que aparecen en el documento y son raras en el catálogo, con un tope por repetición y un ajuste por largo del texto |
| k-NN | *k nearest neighbors*: busca los `k` vectores de sinopsis más parecidos al vector de la consulta (aquí, por coseno) |
| HNSW | *Hierarchical Navigable Small World*: el grafo con el que Elasticsearch hace k-NN aproximado. Es rápido, pero no garantiza los vecinos exactos |
| `num_candidates` | Cuántos candidatos explora cada shard en el grafo HNSW antes de quedarse con los `k` mejores. Más candidatos: más exacto y más lento |
| RRF (k = 60) | *Reciprocal Rank Fusion*: mezcla dos listas sumando, para cada película, 1 ÷ (60 + posición) en cada lista. Usa posiciones, no puntuaciones; aquí se calcula en Java (`RrfFusion`) |
| Shard, primaria, réplica («copia») | Un índice se parte en shards; cada shard tiene una copia primaria y, aquí, una réplica en otro nodo. «Copia» es cualquiera de las dos |
| `_rank_eval` | API de Elasticsearch que ejecuta consultas con juicios y calcula métricas de relevancia (MRR, precision, recall, DCG) |
| `_msearch` | API que manda varias búsquedas en una sola petición; la híbrida la usa para la parte léxica y la k-NN |
| `preference=_only_nodes` | Parámetro de búsqueda que obliga a responder solo con las copias de los nodos indicados; `CopySpreadIT` lo usa para medir cada copia por separado |

---

# 🎯 Relevance harness

[Español](#-harness-de-relevancia) · **English**

A relevance *harness* is an automated test that measures how well each search mode ranks a fixed set of 40 queries
with graded judgments (ratings from 0 to 3 per movie). It uses
[`_rank_eval`](https://www.elastic.co/docs/reference/elasticsearch/rest-apis/search-rank-eval) for full-text and
vector search, and `RrfFusion` with the same metrics in Java for hybrid search. It fails if the
$\color{#1F6FA8}{\textsf{MRR@10 or nDCG@10}}$ of any configuration drops below its minimum in
[`thresholds.json`](thresholds.json); P@10 and Recall@10 are reported but have no minimum.

> [!TIP]
> First time here? Read «Metrics» and the [Glossary](#-glossary) before the results tables.

## 🧪 What it compares

| Configuration | What it is |
|---|---|
| `bm25_title` | Full-text, `match` on `title` (the app's default) |
| `bm25_multi_match` | Full-text, `multi_match` on `title` and `original_title` |
| `bm25_plot` | Full-text, `match` on the plot (`plot`) |
| `knn_plot_256` · `knn_plot_512` · `knn_plot_1024` | Vector search with each number of dimensions |
| `rrf_title_knn256` · `rrf_title_knn1024` | Hybrid RRF: `match` on `title` plus k-NN (the first is the default combination) |
| `rrf_plot_knn256` · `rrf_plot_knn1024` | Hybrid RRF: `match` on `plot` plus k-NN |

They all use the Home page defaults (`OR`, `k = 100`, `num_candidates = 200`). The requests come from **the same
builders the app uses**, and each query vector from the same TEI with Qwen3-Embedding-0.6B, so the harness measures
exactly what the app runs: the `bm25_*` and `knn_*` configurations are evaluated with `_rank_eval`, while the hybrid
ones (`rrf_*`) send the same two-search `_msearch` (`k = 100` each via `HybridRequestBuilder`), fuse both lists with
`RrfFusion`, and compute the four metrics in Java (`RankMetrics`) with the same definition as `_rank_eval`. On every
run, a cross-check test verifies that the Java computation matches `_rank_eval` on `bm25_title` and `knn_plot_1024`
(difference < 0.001 per configuration and per query).

## 📏 Metrics

All of them look at the top 10 results of each query and are averaged over the 40 queries. For MRR, precision, and
recall, a movie is **relevant** with a rating of 2 or 3; nDCG uses the full rating (0 to 3). An unrated movie counts
as not relevant.

| Metric | Question it answers | How it is computed (per query) |
|---|---|---|
| `mrr@10` | At what position does the first relevant movie appear? | 1 ÷ position of the first relevant movie in the top 10; 0 if there is none |
| `p@10` | What fraction of the results is relevant? | Relevant movies in the top 10 ÷ results returned (at most 10) |
| `recall@10` | What fraction of the relevant movies appears in the top 10? | Relevant movies in the top 10 ÷ all judged relevant movies for the query |
| `ndcg@10` | Are the best ratings at the top? | DCG ÷ ideal DCG (below) |

In nDCG, the movie at position $i$ contributes a gain of $2^{g} - 1$ (where $g$ is its rating) divided by a discount
of $\log_2(i + 1)$. The ideal DCG computes the same sum with all of the query's ratings sorted from highest to lowest, so
a perfect ranking scores 1:

```math
\mathrm{nDCG@10} = \frac{\mathrm{DCG@10}}{\mathrm{IDCG@10}}, \qquad
\mathrm{DCG@10} = \sum_{i=1}^{10} \frac{2^{g_i} - 1}{\log_2(i + 1)}
```

The **Correct 1st**, **Top 5**, and **Top 10** columns count how many of the 40 queries have the movie sought (the
`target` field in `judgments.jsonl`) at position 1, in the top 5, and in the top 10.

## Current measurement · Qwen3-Embedding-0.6B

`CopySpreadIT` run on 2026-12-04 over the rebuilt catalog `elastiflix-reloaded-20261204-202843` on the 3-node
`compose.yml` cluster (local Elasticsearch 9.5.7, the 40 queries, 6,899 movies, and Qwen3-Embedding-0.6B served by TEI).
For the four metrics, each figure is the range between the primary (`es01`) and the replica (`es02`); a single value
means the copies agreed after rounding to three decimals. Each copy has its own HNSW graph. `bm25_*` and `knn_*` were
scored with `RankMetrics` on that copy's list, and `rrf_*` with `_msearch`, `RrfFusion`, and `RankMetrics`. The
`Correct 1st / Top 5 / Top 10` counts and the breakdown by query type show the range observed across the four
`RelevanceIT` runs on that same index.

| Configuration | MRR@10 | P@10 | Recall@10 | nDCG@10 | Correct 1st | Top 5 | Top 10 |
|---|---|---|---|---|---|---|---|
| `bm25_title` | 0.125 | 0.023–0.025 | 0.114–0.117 | 0.115–0.116 | 5 | 5 | 5 |
| `bm25_multi_match` | 0.125 | 0.023–0.025 | 0.114–0.117 | 0.117–0.118 | 5 | 5 | 5 |
| `bm25_plot` | 0.330 | 0.065 | 0.403 | 0.303 | 10 | 17 | 19 |
| `knn_plot_256` | 0.484–0.485 | 0.098 | 0.636 | 0.447 | 11 | 24 | 29 |
| `knn_plot_512` | 0.546–0.571 | 0.100–0.103 | 0.639–0.664 | 0.501–0.524 | 15–16 | 27–28 | 29–30 |
| `knn_plot_1024` | 0.528 | 0.110 | 0.700 | 0.507 | 14 | 27 | 32 |
| `rrf_title_knn256` | 0.304–0.305 | 0.078 | 0.491 | 0.306 | 7 | 16 | 22 |
| `rrf_title_knn1024` | 0.321 | 0.085 | 0.539 | 0.340 | 7 | 17 | 26 |
| `rrf_plot_knn256` | 0.494 | 0.095 | 0.619 | 0.450–0.451 | 15 | 24 | 29 |
| `rrf_plot_knn1024` | 0.520–0.521 | 0.098 | 0.644 | 0.481–0.482 | 17 | 24 | 30 |

nDCG@10 by query type:

| Configuration | es · plot (15) | en · plot (15) | es · title (5) | en · title (5) |
|---|---|---|---|---|
| `bm25_title` | 0.000 | 0.002 | 0.000 | 0.914–0.921 |
| `bm25_multi_match` | 0.007 | 0.000 | 0.000 | 0.914–0.921 |
| `bm25_plot` | 0.000 | 0.595 | 0.000 | 0.641 |
| `knn_plot_256` | 0.448 | 0.514–0.515 | 0.017 | 0.673 |
| `knn_plot_512` | 0.450–0.511 | 0.647 | 0.038 | 0.680 |
| `knn_plot_1024` | 0.491 | 0.625 | 0.079 | 0.629 |
| `rrf_title_knn256` | 0.257 | 0.265 | 0.015 | 0.867 |
| `rrf_title_knn1024` | 0.276 | 0.335–0.336 | 0.039 | 0.846 |
| `rrf_plot_knn256` | 0.272 | 0.665–0.667 | 0.006 | 0.781 |
| `rrf_plot_knn1024` | 0.345 | 0.685–0.687 | 0.034 | 0.726 |

- **Pending judgments.** 763 (query, movie) pairs in some top 10 across the 10 configurations have no judgment yet and
  count as not relevant, so Qwen3 may be somewhat under-measured. This is the `pending.jsonl` content from the last
  `RelevanceIT` run on the same date. Rate those pairs with that file (see «How to run it»).
- **Against the previous model.** On this harness Qwen3 is clearly below it: the M4 measurement of quality round 4,
  with the previous embedding model, gave an nDCG@10 of 0.745 for `knn_plot_1024` (§6 of
  [`data-quality/BITACORA.md`](../data-quality/BITACORA.md#6-métricas-de-relevancia), in Spanish). It is not a
  controlled comparison: the model, the cluster, and the date all changed at once.
- **Minimums.** Only MRR@10 and nDCG@10 have a minimum. The ones in `thresholds.json` are the smaller value between
  the current minimum (set in earlier measurements of the same catalog) and the candidate from
  `elastiflix-reloaded-20261204-202843` (2026-12-04: worst copy minus 0.05, rounded down to 2 decimals; rule
  `final = min(current, candidate)`). None of the new index's candidates fell below the current minimums, so
  `thresholds.json` did not change; the position ranges in `VectorSearchIT` (`positions.md`) did not change either.

| Configuration | Current MRR | 2026-12-04 candidate | Current nDCG | 2026-12-04 candidate |
|---|---|---|---|---|
| `bm25_title` | 0.07 | 0.07 | 0.06 | 0.06 |
| `bm25_multi_match` | 0.07 | 0.07 | 0.06 | 0.06 |
| `bm25_plot` | 0.28 | 0.28 | 0.25 | 0.25 |
| `knn_plot_256` | 0.43 | 0.43 | 0.39 | 0.39 |
| `knn_plot_512` | 0.47 | 0.49 | 0.42 | 0.45 |
| `knn_plot_1024` | 0.47 | 0.47 | 0.45 | 0.45 |
| `rrf_title_knn256` | 0.25 | 0.25 | 0.25 | 0.25 |
| `rrf_title_knn1024` | 0.26 | 0.27 | 0.28 | 0.28 |
| `rrf_plot_knn256` | 0.44 | 0.44 | 0.39 | 0.39 |
| `rrf_plot_knn1024` | 0.47 | 0.47 | 0.43 | 0.43 |

> [!NOTE]
> Candidates are computed from the **unrounded** values in `target/eval/copies.json`, so they can be one hundredth
> below what the rounded figure suggests. Example: the nDCG@10 of `rrf_title_knn1024` shows as 0.340 but is
> 0.3399…; 0.3399… − 0.05 = 0.2899…, which rounds down to 0.28, not 0.29.

- **Criterion.** Since quality round 4, a change is accepted on the `knn_*` and `rrf_title_knn*` configurations;
  `bm25_plot` and `rrf_plot_*` are only reported, because the plot queries were written with the vocabulary of the
  plots the round removed (D-08 in [`data-quality/BITACORA.md`](../data-quality/BITACORA.md) and
  [R-14](../data-quality/bitacora/R-14.md), in Spanish).

## 📁 Files

| File | Contents |
|---|---|
| [`judgments.jsonl`](judgments.jsonl) | 40 queries (20 in Spanish, 20 in English; 30 describe the plot and 10 search by title) with their judgments |
| [`thresholds.json`](thresholds.json) | The MRR@10 and nDCG@10 minimums per configuration: the *gate* (the check that fails the build). P@10 and Recall@10 have no minimum |

Each line of `judgments.jsonl`:

```json
{"id": "es-plot-01", "lang": "es", "kind": "plot", "text": "un transatlántico de lujo choca con un iceberg…",
 "target": "597", "ratings": {"597": 3, "44918": 2, "1701": 0}}
```

Judgments are keyed by movie `id`, not by index: every bulk load creates a new index, and the harness resolves the
alias on each run.

### Rating scale

| Rating | Plot query (`plot`) | Title query (`title`) |
|---|---|---|
| **3** | The movie sought, or a new version of the same story | The movie sought, or a new version |
| **2** | Matches the essentials of the description | Another movie in the franchise, if the query names the franchise in general ("star wars") |
| **1** | Shares a central element but tells another story | Sequel, prequel, or spin-off, if the query names a specific movie |
| **0** | Not relevant: only loose words or the genre match | Not relevant |

## ▶️ How to run it

It needs the `compose.yml` stack running—so the test picks up credentials from `.cluster/elasticsearch.env`
automatically and reaches TEI on `127.0.0.1:8085`—(or an Elasticsearch configured in `.env`/`.env.local`, with TEI)
and the 6,899-movie reference catalog ([`data/`](../data/README.md)); with any other catalog the test is skipped and
the build still ends green: a measurement only counts if `target/eval/report.md` was rewritten in that run and its
third line names the expected index. It only reads: it never creates or deletes indices.

```bash
./mvnw verify -Pit -Dit.test=RelevanceIT
```

`RelevanceIT` also runs with the rest of the integration tests in `./mvnw verify -Pit`. It leaves two files in
`target/eval/`:

- `report.md`: averages per configuration, a breakdown by language and query kind, and the position of the movie sought
  for each query.
- `pending.jsonl`: movies that appear in some top 10 without a judgment, with their title, year, and overview. To rate
  them, add each `movie` with its rating to its query's `ratings` in `judgments.jsonl` and run it again.

### Measurement per copy

Each shard copy (primary and replica) builds its own HNSW graph, so approximate k-NN can change with the node that
answers. `CopySpreadIT` measures the 10 configurations on every `STARTED` copy of the alias's concrete index, pinning
the copy with `preference=_only_nodes:<node>` (on `_search` and on both `_msearch` headers). Full-text uses the
`FullTextRequestBuilder` body with size 10; k-NN uses `VectorRequestBuilder` with `k = 100` and keeps the top 10; hybrid
uses `HybridRequestBuilder` with the same `preference` on both searches, fuses with `RrfFusion`, and scores with
`RankMetrics`.

It does not run in a normal `./mvnw verify -Pit`. After rebuilding the catalog:

```bash
./mvnw verify -Pit -Dit.test=CopySpreadIT -Deval.copies=true
```

It writes `target/eval/copies.md`, `target/eval/copies.json`, and `target/eval/positions.md`: the four metrics per
configuration and copy, the lowest measurement, the candidate minimum that results from subtracting 0.05 and rounding
down to 2 decimals, and the `VectorSearchIT` positions per copy. For `bm25_*` and `knn_*` it checks that `_rank_eval`
matches (< 0.001) one of the copies. It only reads.

> [!IMPORTANT]
> **When to change the minimums.** If you deliberately change the model, the mapping, or a configuration and the
> metrics improve, raise the minimums in `thresholds.json` to the candidate in `target/eval/copies.json` (worst copy −
> 0.05, rounded down to 2 decimals). If you only rebuilt the index, apply `final = min(current, candidate)`: a minimum
> never rises from HNSW noise. If they drop on purpose, explain it in the commit.

The minimums leave a margin because k-NN is approximate: when the index is rebuilt, a movie at the edge can move one
place.

## 📖 Glossary

| Term | What it means here |
|---|---|
| Graded judgment | A rating from 0 to 3 that says how useful a movie is for a query (see «Rating scale») |
| BM25 | Elasticsearch's lexical score: it rewards query words that appear in the document and are rare in the catalog, with a cap on repetition and an adjustment for text length |
| k-NN | *k nearest neighbors*: finds the `k` plot vectors most similar to the query vector (here, by cosine) |
| HNSW | *Hierarchical Navigable Small World*: the graph Elasticsearch uses for approximate k-NN. It is fast but does not guarantee the exact neighbors |
| `num_candidates` | How many candidates each shard explores in the HNSW graph before keeping the best `k`. More candidates: more exact and slower |
| RRF (k = 60) | *Reciprocal Rank Fusion*: merges two lists by adding, for each movie, 1 ÷ (60 + position) in each list. It uses positions, not scores; here it is computed in Java (`RrfFusion`) |
| Shard, primary, replica («copy») | An index is split into shards; each shard has a primary copy and, here, one replica on another node. «Copy» means either one |
| `_rank_eval` | Elasticsearch API that runs queries with judgments and computes relevance metrics (MRR, precision, recall, DCG) |
| `_msearch` | API that sends several searches in a single request; hybrid search uses it for the lexical and k-NN parts |
| `preference=_only_nodes` | Search parameter that forces the answer to come only from the copies on the given nodes; `CopySpreadIT` uses it to measure each copy separately |
