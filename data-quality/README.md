# 🔬 data-quality

Registro histórico de la **ronda 4 de calidad del catálogo** `elastiflix-reloaded`: el análisis, sus hallazgos y los
cambios que dejaron `data/` como está hoy.

> [!IMPORTANT]
> **Registro histórico.** La ronda 4 se hizo del 12 al 13 de noviembre de 2026 sobre la versión anterior de la demo
> (Elasticsearch Serverless con el modelo jina-embeddings-v5-omni-small). Sus comandos, alias, índices, la palabra
> «producción», los turnos de agentes y las aprobaciones se refieren a ese entorno, que ya no forma parte del
> proyecto: **no los ejecutes contra el stack de `compose.yml`**.
>
> **Sigue en uso:** [`fuentes/plot-fuentes.tsv`](fuentes/plot-fuentes.tsv), la atribución CC BY-SA de las 5 403
> sinopsis de Wikipedia de `data/`, que citan `README.md`, `README.en.md` y «Acerca de». También sirve
> `analizar.py --desde-data`, que mide `data/` sin red ni Elasticsearch.

## ✅ Estado: ronda 4 cerrada

- El catálogo que dejó la ronda es el de `data/` (6 899 películas). Hoy se carga en el stack local con la propia
  aplicación ([paso 6 del README](../README.md#6-crea-el-catálogo-con-la-primera-carga)).
- La rama `dq/ronda-4` está integrada en `main`.
- Los turnos de agentes terminaron: no hay un turno que ejecutar.
- **C-01 T-08 y la revisión R-21b quedan fuera de alcance.** Eran la limpieza de dos índices del proyecto Serverless
  y la retrospectiva. Ese proyecto ya no forma parte de la demo y en este repositorio no queda registro de que se
  hicieran. La pausa de cargas bulk de la ronda no aplica al stack local.

## 🧭 Empezar

| Si quieres… | Lee |
|---|---|
| Entender qué se hizo, qué se aprendió y qué queda abierto | [`APRENDIZAJES.md`](APRENDIZAJES.md) |
| Ver el antes y el después de cada hallazgo | [`informe/informe-calidad-v2.html`](informe/informe-calidad-v2.html) (ábrelo en el navegador) |
| Saber qué se decidió, quién lo decidió y con qué palabras | [`BITACORA.md` §3 y §4](BITACORA.md#3-aprobaciones-y-decisiones-de-la-dueña-del-proyecto) |
| Las métricas de relevancia M0 a M4 | [`BITACORA.md` §6](BITACORA.md#6-métricas-de-relevancia) |
| Preparar una ronda 5 | [`APRENDIZAJES.md` §10](APRENDIZAJES.md#10-lo-que-queda-abierto-para-una-ronda-5), y después [`PLAN.md`](PLAN.md) y [`AGENTS.md`](AGENTS.md) como modelo de plan y de protocolo del equipo (adáptalos: el alias de staging, `cargar.py`, `publicar.py`, el worktree y los turnos son del entorno anterior) |

Para la ronda 4 trabajaron, por turnos, Google Antigravity, Cursor, GitHub Copilot y Gemma 4 E4B como ejecutores, y
Claude Code como revisor después de cada turno. El reparto completo está en `BITACORA.md` §1.1.

## 📁 Qué hay aquí

| Ruta | Contenido |
|---|---|
| `APRENDIZAJES.md` | Memoria de la ronda: qué se hizo, resultados, lecciones, lo que queda abierto y la documentación que toca |
| `informe/informe-calidad.html` | Informe del análisis del 12-nov-2026 (índice `elastiflix-reloaded-20261112-144129`, 6 899 películas) |
| `informe/informe-calidad-v2.html` | Informe v2: el estado de cada hallazgo y de las 10 recomendaciones después de la ronda |
| `hallazgos/hallazgos.csv` | Un hallazgo por fila: `id`, título, año, severidad, categoría, campo y detalle (2 514 filas, 2 401 películas) |
| `hallazgos/listas/` | Alcance congelado de cada WP (`.tsv` con `id` y título) |
| `hallazgos/salidas/m0/` | Línea base: salida de cada script del análisis, mapping vivo y listas de ids. No se sobrescribe |
| `hallazgos/salidas/<etiqueta>/` | Mediciones posteriores (`wp-05`, `m1` a `m4`…), una carpeta por corrida |
| `scripts/` | Análisis en Python y herramientas del plan |
| `PLAN.md` · `AGENTS.md` · `BITACORA.md` · `bitacora/` | Plan, protocolo del equipo, tablero, diarios por WP e informes de revisión (R-01 a R-22; R-00 está en el diario del plan, `BITACORA.md` §8) |
| `cambios/` | Los 85 lotes de cambios a `data/`, cada WP con su `estado.tsv`: el resultado y el motivo por película |
| `fuentes/plot-fuentes.tsv` | Atribución de las 5 403 sinopsis de Wikipedia (artículo, `revid` y fecha), como pide CC BY-SA |
| `work/` | Caché local fuera de git (`docs.json`, vectores, descargas) |

## 🔁 Volver a correr el análisis

Con el stack de hoy solo funciona sobre `data/`, sin red ni Elasticsearch. Necesita Python 3.11+ con `numpy`. La
salida queda en `hallazgos/salidas/<etiqueta>/`, que Git no ignora: bórrala si no la vas a commitear.

```bash
python data-quality/scripts/analizar.py --etiqueta prueba --desde-data
```

| Opción | Efecto |
|---|---|
| `--etiqueta X` | Obligatoria: carpeta `hallazgos/salidas/X/`. `m0` está congelada |
| `--desde-data` | Analiza `data/` sin red ni Elasticsearch (sin vectores) |
| `--sin-descarga` | Reutiliza `work/docs.json` |
| `--sin-vectores` | Omite `vectors.py`, que baja unos 165 MB y llama al servicio de inferencia |

Sin `--desde-data`, los scripts leen el índice con `es.py`, escrito para el proyecto Serverless de la ronda 4: toma
`ELASTICSEARCH_URL` y `ELASTICSEARCH_API_KEY` solo del `.env` (hoy comentadas a propósito, porque la app usa
`.cluster/elasticsearch.env`), no confía en la CA propia del clúster local, y `vectors.py` llama al endpoint de
inferencia `.jina-embeddings-v5-omni-small`, que el stack local no tiene. Se documentan como eran en la ronda 4.
Ningún script de análisis escribe en Elasticsearch, y `es.py` bloquea cualquier escritura fuera de los índices
`elastiflix-dq-staging*`.

| Script | Qué hace |
|---|---|
| `analizar.py` | Corre los siguientes en orden y guarda su salida |
| `dump.py` | Películas a `work/docs.json`, del índice (PIT y `search_after`) o de `data/` |
| `profile.py` | Presencia y tipo de cada campo |
| `deep.py` | Ids, duplicados, texto, fechas, números, vocabularios, rutas, colecciones, palabras clave, `enrichment` |
| `deep2.py` | Puntuaciones, conflictos de palabras clave, idiomas, países y montos |
| `plots.py` | Largo, origen, duplicados y contenido no narrativo de `plot` |
| `llm.py` | Firmas de texto generado, respuestas de asistente y reparto que no coincide con `cast` |
| `vectors.py` | Normas, proyección 1024 → 512 → 256, casi duplicados y frescura (vuelve a generar 52 vectores) |
| `findings_csv.py` | Escribe `hallazgos.csv` en la carpeta de salida |
| `listas.py` | Congeló `hallazgos/listas/` al crear el plan; no se vuelve a correr |
| `es.py` · `paths.py` | Cliente de Elasticsearch con las reglas de escritura y `aprobada()`, y rutas comunes |

Las herramientas que cambiaron el catálogo se escribieron en WP-00 y WP-05. Las que trabajan sobre `data/`
(`catalogo.py`, `aplicar_cambios.py`, `wiki_plot.py`, `proponer_trama.py`, `limpiar_enciclopedico.py` y
`revisar_reparto.py`) siguen sirviendo para una ronda nueva:

| Herramienta | Qué hace |
|---|---|
| `catalogo.py` | Lee y escribe las 7 partes de `data/` en JSON y CSV a la vez, con el mapping del repo en el sobre |
| `aplicar_cambios.py` | Aplica un lote a `data/`; es idempotente y rechaza el lote entero si un valor «antes» ya no coincide |
| `wiki_plot.py` | Busca la trama de una película en Wikipedia (por `imdb_id` → Wikidata) con las guardas contra tramas de otra obra |
| `proponer_trama.py` | Escribe los lotes de sinopsis de Wikipedia o de TMDB y su `estado.tsv` |
| `limpiar_enciclopedico.py` | Quita párrafos completos de ficha, producción o recepción, sin reescribir nada |
| `revisar_reparto.py` | Solo lectura: el estado de las películas cuya sinopsis nombra a protagonistas que no están en `cast` (se agregó con P-13) |
| `cargar.py` | Carga `data/` en staging con la app; se niega a cargar producción |
| `publicar.py` | Publica un índice de staging cambiando el alias de producción (`--revertir` vuelve atrás y `--borrar-anterior` borra un índice viejo); exige la aprobación de la dueña del proyecto |

> [!WARNING]
> `cargar.py` y `publicar.py` son del flujo de staging y publicación del proyecto Serverless. **No los corras contra
> el stack de `compose.yml`**: H-2 figura `APROBADA` en `BITACORA.md` §3, así que la guarda de `publicar.py` ya no
> detiene `--revertir` ni `--borrar-anterior`. Para cargar el catálogo hoy, usa la aplicación (paso 6 del README de la
> raíz).
