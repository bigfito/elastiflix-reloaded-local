<div align="center">

# 🎬 Elastiflix-Movies Java

*(repo: elastiflix-reloaded-local, la variante local de elastiflix-reloaded)*

**Busca películas por palabras, por significado o combinando ambos, y compara cómo responde cada modo.**

Demo web de búsqueda **full-text (BM25)**, **vectorial (k-NN)** e **híbrida (RRF)** sobre un catálogo de películas en
un **Elasticsearch local**, con embeddings de **Qwen3-Embedding-0.6B** servidos por **Text Embeddings Inference (TEI)**
e interfaz en español e inglés.

![Java](https://img.shields.io/badge/Java-25_LTS-FFCDB2?style=for-the-badge&logo=openjdk&logoColor=2E2A3B&labelColor=FBF7F1)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.2.0-BDE8D7?style=for-the-badge&logo=springboot&logoColor=1E7A5C&labelColor=FBF7F1)
![Maven](https://img.shields.io/badge/Maven-3.10.2-FBE7A1?style=for-the-badge&logo=apachemaven&logoColor=A9502A&labelColor=FBF7F1)
![Elasticsearch](https://img.shields.io/badge/Elasticsearch-local_9.x-BFE0F6?style=for-the-badge&logo=elasticsearch&logoColor=1F6FA8&labelColor=FBF7F1)
![TEI](https://img.shields.io/badge/TEI_1.10.1-Qwen3--Embedding--0.6B-F6D6E8?style=for-the-badge&logo=huggingface&logoColor=A33A73&labelColor=FBF7F1)
![Thymeleaf](https://img.shields.io/badge/Thymeleaf-3.1.7-CDBDF6?style=for-the-badge&logo=thymeleaf&logoColor=6A50C8&labelColor=FBF7F1)

**Español** · [English](README.en.md)

</div>

---

## 🗂️ Familia Elastiflix

**elastiflix-reloaded** es la demo vigente de Elastiflix. Este repositorio, **elastiflix-reloaded-local**, es su
variante local: corre solo en tu máquina, con un Elasticsearch propio y embeddings de Qwen3 servidos por TEI.

- **[elastiflix-reloaded](https://github.com/bigfito/elastiflix-reloaded)**: la demo vigente (Java 25, Spring Boot 4.1, Elasticsearch Serverless; búsqueda full-text, k-NN e híbrida con RRF, y carga de datos incluida).
- [elastiflix-java](https://github.com/bigfito/elastiflix-java): versión anterior, que compara seis modos de búsqueda (ELSER, E5, reranking).
- [elastiflix-loader-java](https://github.com/bigfito/elastiflix-loader-java): cargador masivo del índice `elastiflix-movies` que usa `elastiflix-java`.
- Inspirada en la demo original de Elastic, [elastic/Elastiflix](https://github.com/elastic/Elastiflix) (fork en [bigfito/elastiflix](https://github.com/bigfito/elastiflix)).

## 🎯 Objetivo

Elastiflix-Movies Java es una demo académica que pone lado a lado las tres formas de buscar en Elasticsearch:

- **Full-text:** encuentra las películas cuyo título o sinopsis contiene tus palabras.
- **Vectorial:** encuentra las películas cuya sinopsis *significa* algo parecido a lo que describes, aunque no comparta
  ninguna palabra.
- **Híbrida:** combina las dos listas en una sola.

Cada resultado muestra de dónde sale su puntuación, así que puedes ver por qué una película aparece primero en un
modo y más abajo en otro. La aplicación también deja **cargar y validar** películas (una por una o desde archivos
`.json` y `.csv`) y genera los vectores de cada sinopsis con Qwen3-Embedding-0.6B, servido por TEI.

> [!NOTE]
> **Proyecto con fines exclusivamente académicos y demostrativos.** No persigue ni pretende obtener ningún lucro
> comercial. La información de las películas pertenece a sus fuentes, [TMDB](https://www.themoviedb.org/) y
> [Wikipedia](https://en.wikipedia.org/); ver [Créditos y aviso de uso](#-créditos-y-aviso-de-uso).

## 📚 Contenido

- [🗂️ Familia Elastiflix](#️-familia-elastiflix)
- [✨ Qué puedes hacer](#-qué-puedes-hacer)
- [🚀 Guía de inicio, de principio a fin](#-guía-de-inicio-de-principio-a-fin)
- [🔎 Los tres modos de búsqueda](#-los-tres-modos-de-búsqueda)
- [🎛️ Resultados, filtros y paginación](#️-resultados-filtros-y-paginación)
- [📥 Carga de datos](#-carga-de-datos)
- [🧼 Procedencia del catálogo](#-procedencia-del-catálogo)
- [⚙️ Configuración](#️-configuración)
- [🧪 Pruebas](#-pruebas)
- [🩺 Solución de problemas](#-solución-de-problemas)
- [🏗️ Arquitectura](#️-arquitectura)
- [📁 Estructura del repositorio](#-estructura-del-repositorio)
- [🧰 Stack](#-stack)
- [✅ Calidad de código](#-calidad-de-código)
- [📸 Capturas](#-capturas)
- [📖 Documentación](#-documentación)
- [🙏 Créditos y aviso de uso](#-créditos-y-aviso-de-uso)

---

## ✨ Qué puedes hacer

| | Página | Qué ofrece |
|---|---|---|
| 🏠 | **Inicio** `GET /` | Escribir una búsqueda, elegir el modo y sus ajustes, o probar una sugerencia |
| 📋 | **Resultados** `GET /buscar` | Puntuaciones de cada modo, filtros con conteos, paginación de 25 · 50 · 100 |
| 🎬 | **Detalle** `GET /pelicula/{id}` | Ficha técnica completa, cifras en USD y regreso a los resultados con la búsqueda intacta |
| 📥 | **Cargar datos** `GET /cargar` | Registro individual o archivos `.json` / `.csv`, validados contra el mapping; modos append y bulk |
| ℹ️ | **Acerca de** `GET /acerca` | Cómo funciona cada modo, los resultados y filtros, cómo se cargan y validan los datos, la precisión medida, todos los campos del catálogo y los créditos |

Toda la interfaz está en **español e inglés**: selector «ES · EN» en el encabezado, parámetro `?lang=en` y cookie
`elastiflix-lang`. El pie muestra el índice vigente y cuántas películas tiene.

---

## 🚀 Guía de inicio, de principio a fin

Al terminar estos pasos tendrás la aplicación en http://localhost:8080 con un catálogo propio en tu Elasticsearch
local, y habrás hecho una búsqueda en cada modo.

### 1. Requisitos

| Necesitas | Para qué |
|---|---|
| ☕ **JDK 25** | Compilar y ejecutar. Maven no hace falta: el repositorio trae el Maven Wrapper (`./mvnw`) |
| 🐙 **Git** | Clonar el repositorio. En **Windows**, usa **Git Bash** para todos los comandos de esta guía |
| 🐳 **Docker** con GPU NVIDIA, o solo CPU | Correr TEI con el modelo Qwen3-Embedding-0.6B. Con GPU es más rápido; sin GPU funciona igual |
| 🗄️ **Un Elasticsearch 9.x local** | Guardar el catálogo y buscar. Probado con 9.5.7, licencia `basic`, TLS con CA propia y API key. Se administra fuera de este repositorio |
| 🌐 Un navegador | Usar la aplicación |
| 🟢 Node.js 22 o más *(opcional)* | Para las pruebas y la regeneración de capturas con Playwright |

### 2. Reúne los datos de tu Elasticsearch

Este repositorio no levanta Elasticsearch: usa el que ya tienes en marcha. Necesitas tres datos:

1. La **URL** del clúster, por ejemplo `https://localhost:9200`.
2. La **ruta absoluta al certificado de la CA** (PEM) que firmó el certificado TLS del clúster. Si lo firmó una CA que
   tu sistema ya reconoce, no hace falta.
3. Una **API key** del clúster, creada en Kibana (**Stack Management › API keys**) o con `POST /_security/api_key`.
   Sin restricciones funciona. Si prefieres limitarla, estos son los privilegios que usa la aplicación:

   ```json
   {
     "elastiflix": {
       "cluster": ["monitor", "cancel_task"],
       "indices": [
         {
           "names": ["elastiflix-*"],
           "privileges": ["create_index", "delete_index", "read", "write", "view_index_metadata", "manage"]
         }
       ]
     }
   }
   ```

   `manage` sirve para mover el alias del catálogo; `monitor` y `cancel_task`, solo para el comando de migración del
   paso opcional. Guía oficial:
   [claves de API de Elasticsearch](https://www.elastic.co/docs/deploy-manage/api-keys/elasticsearch-api-keys).

### 3. Clona el repositorio y arranca TEI

```bash
git clone https://github.com/bigfito/elastiflix-reloaded-local.git
cd elastiflix-reloaded-local

docker compose -f compose.tei.yml up -d tei                     # con GPU NVIDIA
docker compose -f compose.tei.yml --profile cpu up -d tei-cpu   # o, sin GPU
```

Arranca solo uno de los dos: usan el mismo puerto. TEI escucha en `127.0.0.1:8085`, solo en tu máquina. La primera vez
descarga el modelo de Hugging Face y tarda unos minutos; queda guardado en el volumen `tei-models` para las siguientes.
Comprueba que está listo:

```bash
curl -sS -o /dev/null -w '%{http_code}\n' http://127.0.0.1:8085/health
```

Debe imprimir `200`. Mientras el modelo se descarga, la conexión falla; el avance se ve con
`docker compose -f compose.tei.yml logs -f tei` (o `tei-cpu`).

### 4. Configura `.env` y comprueba la conexión

```bash
cp .env.example .env
```

Abre `.env` y completa las dos variables obligatorias y la ruta de la CA:

```dotenv
ELASTICSEARCH_URL=https://localhost:9200
ELASTICSEARCH_API_KEY=<tu-api-key>
ELASTICSEARCH_CA_CERT=<ruta-absoluta-al-pem-de-la-ca>
```

La aplicación lee `.env` como lo lee Bash: si un valor tiene espacios, ponlo entre comillas, y una ruta de Windows,
entre comillas simples (`ELASTICSEARCH_CA_CERT='E:\mis certificados\ca.crt'`); las comillas no forman parte del
valor. El resto ya trae valores por defecto, incluida la URL de TEI (ver [Configuración](#️-configuración)). `.env` está en
`.gitignore`: nunca se sube al repositorio. Si quieres cambiar algo sin tocar `.env`, ponlo en `.env.local`, que
también está en `.gitignore` y se lee después: sus valores ganan.

> [!IMPORTANT]
> Ejecuta todos los comandos **desde la raíz del repositorio**: la aplicación lee `.env` de la carpeta donde se
> ejecuta.

Comprueba que Elasticsearch responde con esos datos:

```bash
set -a; . ./.env; set +a      # exporta las variables de .env a esta terminal (solo para el curl)

curl -sS --ssl-no-revoke --cacert "$ELASTICSEARCH_CA_CERT" \
  -H "Authorization: ApiKey $ELASTICSEARCH_API_KEY" "$ELASTICSEARCH_URL"
```

Devuelve el nombre del clúster y su versión. Si dejaste `ELASTICSEARCH_CA_CERT` vacía, quita `--cacert` y su valor.
En Windows, `--ssl-no-revoke` evita el error 60 de Schannel cuando no puede comprobar la revocación de una CA privada;
la CA se sigue validando. En otros sistemas, si tu `curl` no reconoce esa opción, quítala. Un error de certificado
indica que la CA no es la que firmó el certificado del clúster; un `401`, que la API key no es válida.

### 5. Compila y verifica

```bash
./mvnw verify
```

Compila, corre las pruebas unitarias y las de arquitectura, y revisa el estilo con Checkstyle y PMD. No necesita
red ni Elasticsearch. Debe terminar con `BUILD SUCCESS`.

### 6. Arranca la aplicación

```bash
./mvnw spring-boot:run
```

Abre http://localhost:8080. Con un clúster sin catálogo, el encabezado dice **«Conectado · el catálogo todavía no
existe»**: la conexión funciona y falta cargar películas.

Otras formas de arrancarla:

```bash
./mvnw -q package -DskipTests
java -jar target/elastiflix-reloaded-0.1.0-SNAPSHOT.jar      # el mismo resultado, desde el jar
```

- **IntelliJ IDEA:** abre la carpeta raíz como proyecto Maven y ejecuta
  `com.bigfito.elastiflix.ElastiflixApplication` con la raíz del repositorio como directorio de trabajo.
- **Otro puerto:** `SERVER_PORT=8090 ./mvnw spring-boot:run`.
- **Detenerla:** `Ctrl+C` en la terminal.

### 7. Crea el catálogo con la primera carga

El catálogo es el alias `elastiflix-reloaded` (configurable), que apunta a un índice
`elastiflix-reloaded-<AAAAMMDD-HHMMSS>`. **La primera carga lo crea**, con el mapping del repositorio. El mapping es
estricto (`"dynamic": "strict"`): Elasticsearch rechaza un documento con un campo que no declara, y la validación de
la carga ya rechaza ese archivo antes de escribir (`EFX-ING-007`). Rige para los índices que se crean desde esta
versión.

1. Ve a **Cargar datos** (http://localhost:8080/cargar) y abre la pestaña **Importar .json**.
2. La tarjeta «Modo de carga» ya trae **bulk** marcado; append está deshabilitado mientras no haya catálogo.
3. Elige `elasticsearch/fixtures/movies-sample.json`: cuatro películas reales (Titanic, Inception, WALL·E y The
   Equalizer 2).
4. Pulsa **Validar archivo**. Cuando la validación termine, pulsa **Reemplazar el catálogo con 4 registros**.
5. Cuando el paso 5, «Publicación», quede completado, recarga la página: el pie muestra el índice nuevo y
   **4 películas**.

Para tener el **catálogo completo de 6 899 películas**, usa los archivos de [`data/`](data/README.md): carga
`elastiflix-reloaded_01.json` en **bulk** y después `_02` a `_07` en **append** (o los mismos en `.csv`). Cada parte
pesa menos de 5 MB y también sirve sola, en bulk, como un catálogo más chico de unas 985 películas. Cada sinopsis
se vectoriza con TEI al cargarla: con GPU, el catálogo completo tarda unos minutos; con CPU, bastante más.

También puedes crear el catálogo guardando una película en la pestaña **Registro individual** (`id`, `title` y
`plot` son obligatorios). Para cargar tu propio catálogo, prepara un `.json` o un `.csv` como se explica en
[Carga de datos](#-carga-de-datos); «Acerca de» › «El catálogo» lista cada campo y si es obligatorio.

### 8. Busca

En **Inicio**, prueba:

| Modo | Escribe | Qué esperar |
|---|---|---|
| Full-text | `titanic` | Coincidencia por palabra en el título |
| Vectorial | `un barco de lujo choca con un iceberg en su viaje inaugural` | Titanic primero en los tres campos vectoriales, aunque ninguna palabra coincida con el título |
| Híbrida | `sueños dentro de sueños` | Inception primero; cada tarjeta muestra BM25, k-NN, RRF y su posición en cada lista |

Pulsa el título de una película para ver su detalle, y cambia a **EN** en el encabezado para ver la interfaz en
inglés. Con solo cuatro películas, cualquier búsqueda vectorial devuelve las cuatro en algún orden: el interés está en
el orden y en las puntuaciones.

### 9. Opcional: convierte un índice concreto en alias

Si tu clúster ya tiene un **índice concreto** llamado `elastiflix-reloaded` (no un alias), la aplicación no lo
usa para cargar. Este comando lo copia a `elastiflix-reloaded-<AAAAMMDD-HHMMSS>` y, en una sola llamada, borra el
índice concreto y crea el alias. El índice nuevo usa el mapping estricto: si el índice concreto tiene campos que el
mapping no declara, la copia falla con `EFX-ES-006` y el índice concreto queda igual. Termina solo:

```bash
./mvnw spring-boot:run "-Dspring-boot.run.arguments=--elastiflix.bootstrap.enabled=true --spring.main.web-application-type=none"
```

Si el nombre ya es un alias, no crea ni borra nada: el log dice a qué índice apunta y el proceso termina con código 0.
Si el nombre no existe, se detiene sin crear nada: en ese caso, el catálogo lo crea la primera carga (paso 7).

---

## 🔎 Los tres modos de búsqueda

### 🔤 Full-text (léxica) · BM25

Busca coincidencias de términos en los títulos (`title`, `original_title`) o en la sinopsis (`plot`), todos `text`.
Las sinopsis están en inglés: con `plot`, una consulta en español casi no encuentra coincidencias. `plot` y `overview`
usan el analizador `english` (raíces y palabras vacías en inglés: «dreams» encuentra «dream»); los títulos, el estándar.

| Ajuste | Opciones |
|---|---|
| Tipo de consulta | `match` (un campo: `title`, `original_title` **o** `plot`) · `multi-match` (`best_fields` sobre los dos títulos) |
| Operador | `OR` (basta una palabra; por defecto) · `AND` (todas; con `multi-match`, en un mismo campo) |

> [!TIP]
> **BM25** es el algoritmo de puntuación por defecto de Elasticsearch: favorece los términos poco comunes
> en el catálogo; `k1 = 1.2` limita cuánto suma repetir un término y `b = 0.75` ajusta por la longitud
> del campo.

### 🧭 Vectorial · k-NN

Tu consulta se convierte en un vector con **Qwen3-Embedding-0.6B**, servido por TEI, y Elasticsearch devuelve las
películas cuya sinopsis (`plot`) tiene el vector más cercano, con un grafo **HNSW**.

| Campo | Dimensiones | Origen |
|---|---|---|
| `plot_256` | 256 | Primeros valores del vector de 1024, renormalizados por la aplicación (Matryoshka) |
| `plot_512` | 512 | Primeros valores del vector de 1024, renormalizados por la aplicación (Matryoshka) |
| `plot_1024` | 1024 | Vector completo del modelo |

| Ajuste | Por defecto | Regla |
|---|---|---|
| `k` | 100 | Resultados que devuelve la búsqueda vectorial |
| `num_candidates` | 200 | `k ≤ num_candidates ≤ 10 000` |

Los tres campos usan la misma configuración (`hnsw`, `m = 16`, `ef_construction = 100`, `cosine`, float
sin cuantización): la única diferencia es el número de dimensiones. **Precisión medida** con el
[harness de relevancia](eval/README.md): 40 consultas en español e inglés, con juicios graduados, sobre el catálogo de
6 899 películas.

| Campo | 🥇 Correcta en 1.er lugar | Top 5 | Top 10 | MRR@10 | nDCG@10 |
|---|---|---|---|---|---|
| `plot_256` | 11 de 40 (28 %) | 24 | 29 | 0.484 | 0.447 |
| `plot_512` | 16 de 40 (40 %) | 28 | 30 | 0.571 | 0.524 |
| `plot_1024` | 14 de 40 (35 %) | 27 | 32 | 0.528 | 0.507–0.509 |

> Medición del 2 dic 2026 con Qwen3-Embedding-0.6B, Elasticsearch 9.5.7 local y el índice vigente
> `elastiflix-reloaded-20261203-024733`. Cada copia del índice tiene su propio grafo HNSW: cuando la primaria y la
> réplica difieren al redondear a tres decimales, se muestra el rango menor–mayor. Aquí 512 dimensiones queda por
> encima de 1024. 760 pares (consulta, película) de algún top 10 de las 10 configuraciones todavía no tienen juicio
> y cuentan como no relevantes, así que Qwen3 puede estar algo submedido. Aun así, en este harness queda claramente
> por debajo del modelo anterior (ver [eval/README.md](eval/README.md)).

Las consultas se envían a TEI con la instrucción
`Instruct: Given a web search query, retrieve relevant passages that answer the query\nQuery:` delante del texto
(`\n` es un salto de línea y no hay espacio después de `Query:`); las sinopsis van tal cual, sin prefijo. La
aplicación llama a `POST /embed` de TEI en lotes de 32.

### 🔀 Híbrida · RRF

La aplicación hace las dos búsquedas en una sola llamada `_msearch`: la full-text y la vectorial (`knn`), cada una
con tamaño `k` y con los filtros. Después las **fusiona en Java** con RRF, según la **posición** de cada película en
cada lista, no según su puntuación, porque las escalas de BM25 y de la similitud no son comparables. No usa el
retriever `rrf` de Elasticsearch: necesita una licencia de pago y el clúster local tiene licencia `basic`.

| Parámetro | Valor |
|---|---|
| `rank_constant` | 60 |
| Ventana de cada lista | igual a `k` |
| Empates | Primero la mejor posición en alguna de las dos listas; después, el `id` |

Cada resultado muestra su puntuación BM25, su similitud k-NN, su posición en cada lista y la puntuación
RRF: `Σ 1 / (60 + posición)`. La lista fusionada se corta en `k`.

### 📏 Qué modo conviene, según el harness

nDCG@10 del [harness de relevancia](eval/README.md): 40 consultas con juicios graduados, donde 1 significa que las
mejores películas quedaron arriba.

| Configuración | Total | es · trama | en · trama | es · título | en · título |
|---|---|---|---|---|---|
| `knn_plot_1024` | **0.507–0.509** | **0.491** | 0.625 | **0.079–0.091** | 0.629–0.630 |
| `rrf_title_knn256` (por defecto) | 0.305 | 0.254 | 0.265 | 0.015 | **0.867–0.868** |
| `rrf_plot_knn1024` | 0.482 | 0.345 | **0.686** | 0.034 | 0.726–0.728 |

Medición del 2 dic 2026 con `RelevanceIT` y `CopySpreadIT`, con Qwen3-Embedding-0.6B sobre el índice vigente
`elastiflix-reloaded-20261203-024733`. Las configuraciones `bm25_*` y `knn_*` se evalúan con `_rank_eval`, y las
`rrf_*` con el mismo `_msearch` de dos búsquedas y la fusión `RrfFusion` de la aplicación.

- **La vectorial de 512 dimensiones es la mejor en total:** `knn_plot_512` llega a 0.524, por encima de
  `knn_plot_1024` (0.507–0.509). Esta última encuentra la película por su trama en los dos idiomas (0.491 en español
  y 0.625 en inglés), pero casi nunca un título en español (0.079–0.091).
- **La híbrida por defecto sirve para buscar por título en inglés** (0.867–0.868), pero queda en 0.305 en total.
  `rrf_plot_knn1024`, que mezcla la sinopsis, llega a 0.482 y es la mejor con tramas en inglés (0.686).
- **BM25 sobre el título solo sirve para buscar por título en inglés**; en total queda en 0.116. `bm25_plot` queda en
  0.303–0.304: las sinopsis están en inglés.
- **Límites de esta medición.** 760 pares (consulta, película) que aparecen en algún top 10 de las 10 configuraciones
  aún no tienen juicio (`target/eval/pending.jsonl`): si alguna de esas películas es correcta, la medición la cuenta
  como no relevante. Como dato histórico, los mínimos actuales de `eval/thresholds.json` se fijaron con la peor copia
  de `elastiflix-reloaded-20261202-232935` y `elastiflix-reloaded-20261203-024733`, menos 0.05 y redondeada hacia abajo.

## 🎛️ Resultados, filtros y paginación

| | Full-text | Vectorial | Híbrida |
|---|---|---|---|
| **Puntuación** | BM25 (sin escala fija) | `(1 + coseno) / 2`, entre 0 y 1 | BM25 + k-NN + RRF |
| **Máximo de resultados** | 10 000 (`index.max_result_window`) | `k` | `k` (corte de la fusión) |
| **Filtros en Elasticsearch** | contexto `filter` | `filter` del retriever `knn` | en cada una de las dos búsquedas del `_msearch` |
| **Conteos de filtros** | agregaciones `terms` | calculados en la aplicación | calculados en la aplicación |

- **Filtros:** `adult`, `genres`, `release_date` (desde–hasta), `spoken_languages`, `rating`. Entre
  filtros distintos se cumplen todos; dentro de uno basta con un valor. Se aplican con **APLICAR**. Ninguna película
  del catálogo de `data/` es para adultos; el filtro `adult` se mantiene para los catálogos que cargue un usuario.
- **Valores dinámicos:** cada filtro muestra solo los valores presentes en los resultados, con su conteo.
- **Sin resultados:** la página sugiere ajustes según el modo, o quitar filtros si estos vaciaron la
  lista.
- **Pósters:** se cargan del CDN de imágenes de TMDB a partir de `poster_path`.
- **Detalle:** se abre desde un resultado y conserva la búsqueda en la URL para volver a ella. Un enlace directo
  sin búsqueda responde 400 (`EFX-SRCH-012`) y un `id` que no existe, 404.

## 📥 Carga de datos

```mermaid
flowchart LR
  A["1 · Comprobación<br/>en el navegador"] --> B["2 · Subida<br/>al servidor"]
  B --> C["3 · Validación<br/>contra el mapping"]
  C -->|"un solo error"| X["⛔ Se detiene<br/>no se importa nada"]
  C -->|"append (por defecto)"| W["4 · Escritura en el catálogo<br/>por el alias · lotes de 100"]
  W -->|"falla o se cancela"| V["⏸️ Lo escrito se queda<br/>la página dice cuántas"]
  C -->|"bulk"| D["4 · Importación<br/>borra huérfanos · índice temporal<br/>solo con el archivo"]
  D --> E["5 · Publicación<br/>swap atómico del alias<br/>y borrado del índice anterior"]
  D -->|"falla"| Y["↩️ Se borra el temporal<br/>catálogo intacto"]
  E -->|"no se confirma y el alias<br/>no se puede leer"| Z["⚠️ EFX-IMP-006<br/>el temporal se deja"]
```

Un archivo se carga en uno de dos modos, que se elige en la tarjeta «Modo de carga»:

- **Append** (por defecto, no borra nada): las películas se agregan al índice vigente por el alias, en lotes de 100 y
  sin índice temporal. Un `id` que ya existe se reemplaza; antes de empezar, la página dice cuántas se reemplazarán.
  Si un lote se rechaza (`EFX-IMP-008`) o la carga se cancela (`EFX-IMP-009`), lo ya escrito se queda y la página
  dice cuántas se agregaron.
- **Bulk** (reemplaza el catálogo): las películas se escriben en un índice temporal nuevo que tiene **solo** las del
  archivo; al publicar, el alias pasa a ese índice en una sola operación y el índice anterior se borra. Antes de importar,
  la carga también borra los índices `<alias>-<AAAAMMDD-HHMMSS>` que no son el vigente (restos de cargas anteriores);
  un índice que tiene otro alias nunca se borra. La página
  avisa cuántas películas tiene el catálogo que se borra. Si algo falla antes de publicar, el catálogo queda como
  estaba.
- **Sin catálogo:** bulk y el registro individual crean el índice con el mapping y el alias; append queda bloqueado
  (`EFX-IMP-010`) hasta que el catálogo exista.

Un catálogo de más de 25 MB se carga con un bulk (el primer archivo) y varios append. Así se carga el catálogo
completo que trae [`data/`](data/README.md), repartido en 7 partes.

| Forma | Formato |
|---|---|
| ✍️ Registro individual | Formulario con los campos del mapping (`id`, `title` y `plot` obligatorios, `plot` de al menos 40 caracteres); se revisa con las mismas reglas que un archivo y se escribe **directamente en el catálogo** |
| 🧾 `.json` | Exportación del índice (objeto con `documents` y, opcionalmente, `mapping` y `document_count`), arreglo de películas o NDJSON |
| 📊 `.csv` | UTF-8 con o sin BOM, separador coma, punto y coma o tabulador, **encabezado obligatorio**; listas, objetos anidados y `enrichment` como JSON en la celda |

- **Campos obligatorios:** en los dos formatos y en los dos modos, `id`, `title` y `plot` con valor (en `.csv`, como
  columnas del encabezado); el resto es opcional. «Acerca de» › «El catálogo» lo dice campo por campo, y el mapping
  completo está en [`elasticsearch/elastiflix-reloaded-mapping.json`](elasticsearch/elastiflix-reloaded-mapping.json).
- **Antes de subir:** solo `.json` o `.csv`, sin dobles extensiones, máximo **25 MB** (tope fijo), UTF-8.
- **Contra el mapping:** se revisa el archivo completo, todo o nada. Si algo no coincide, se muestra cada error
  (registro, `id`, campo, valor recibido, lo que espera el mapping) y se puede descargar el informe en CSV.
- **Ceros y listas:** un `0` en `budget`, `revenue`, `runtime`, `vote_average` o `vote_count` se guarda sin valor
  (`EFX-ING-023`): en este catálogo el cero significa desconocido. Un texto opcional vacío también se guarda sin
  valor (`EFX-ING-022`) y un hueco en una lista se omite (`EFX-ING-021`). Un texto repetido en `genres`, `cast`,
  `production_companies`, `production_countries` o `spoken_languages`, o una palabra clave con el mismo `id`, se
  omite y se conserva la primera aparición (`EFX-ING-024`).
- **Texto:** al validar, un texto, un ítem de una lista de textos, el nombre de una palabra clave o de una
  colección y una etiqueta de `enrichment` se recortan, el espacio duro (U+00A0) pasa a espacio, los espacios
  repetidos quedan en uno (los saltos de línea no se tocan) y el resultado se guarda en NFC. Si el valor cambia, se avisa (`EFX-ING-029`) y se conserva el texto ya normalizado. Si al
  recortar queda vacío, sigue la regla de vacíos y esta advertencia no se suma. El `id` no se toca: un espacio
  en él forma parte del identificador.
- **Sinopsis:** un `plot` que es un marcador (por ejemplo `[No information found]` o `[No match found]`), que abre
  con una negativa del asistente («I don't have information», «Please provide») o que tiene menos de 40
  caracteres rechaza el archivo, o el registro individual (`EFX-ING-025`). Esas negativas solo cuentan al inicio:
  un personaje puede decirlas dentro de la trama. Restos de un modelo de lenguaje (por ejemplo «I couldn't find»,
  «find any information», «knowledge cutoff», «is a 2004 film, not 2005», «please provide more information» o
  «here's a summary»), markdown y una aclaración «, not Nombre» justo después de «directed by» o «produced by»
  se avisan y no detienen la carga (`EFX-ING-026`). Una disculpa entre comillas («I'm sorry») es diálogo y no se
  avisa. Una sinopsis repetida dentro del mismo archivo también se avisa (`EFX-ING-027`). Un ensayo de temas (por
  ejemplo «main themes», «the main theme of», «at its core», «explores the theme of», «delves into the
  complexities», «one of the primary themes» o un encabezado «Themes:») también se avisa (`EFX-ING-028`). «the
  complexities of their relationships» y «delves into the struggle» no entran: son prosa de una trama. Son
  advertencias porque un error rechazaría el archivo entero. El catálogo de [`data/`](data/README.md) no trae las
  fórmulas que rechazan la carga, no conserva esas frases de ensayo y no comparte sinopsis.
- **Vectores:** `plot_256`, `plot_512` y `plot_1024` **siempre** se generan desde `plot` con TEI
  (Qwen3-Embedding-0.6B). Si el archivo los trae, se ignoran con una advertencia; el formulario no los pide.
- **Procedencia:** `enrichment` es opcional (`null` o ausente también vale). Si viene, es un objeto cuyas claves
  son las 21 que el mapping declara dentro de `enrichment` (por ejemplo `plot`, `budget` o `poster_path`) y cuyos
  valores son textos keyword con la fuente de ese dato. Una clave desconocida
  rechaza el archivo (`EFX-ING-007`); un valor que no es texto, también (`EFX-ING-012`); un texto en blanco se
  omite con la advertencia `EFX-ING-022`. En CSV va como JSON compacto en la columna `enrichment`, igual que los
  demás objetos; una celda vacía es null. El formulario de registro individual no lo pide.
- **Un solo usuario:** la demo está pensada para una persona a la vez; no tiene controles de concurrencia.

## 🧼 Procedencia del catálogo

El catálogo de [`data/`](data/README.md) pasó por una ronda de calidad en noviembre de 2026. Unas 1 400 sinopsis eran
texto generado por un modelo y unas 3 700 abrían con la ficha enciclopédica de la película en lugar de la trama.
Ninguna se reescribió: cada cambio copió, con código, el texto de una fuente verificable.

| Origen de `plot` | Etiqueta `enrichment.plot` | Películas |
|---|---|---|
| Sección de trama de Wikipedia en inglés (artículo hallado por `imdb_id` → Wikidata → enwiki) | `wikipedia_plot_2026-11-12` · `wikipedia_plot_2026-11-13` | 5 403 |
| Overview de TMDB | `tmdb_overview` | 1 065 |
| Sin fuente verificable: queda el texto anterior | `unverified` | 429 |
| Otros | `tmdb_metadata_summary` · `tmdb_overview_translated:zh-CN` | 2 |

- El artículo y la revisión de cada sinopsis de Wikipedia están en
  [`data-quality/fuentes/plot-fuentes.tsv`](data-quality/fuentes/plot-fuentes.tsv) (ver
  [Créditos](#-créditos-y-aviso-de-uso)).
- La ronda amplió las reglas de carga sobre la sinopsis (`EFX-ING-025`, `026` y `028`) y agregó la normalización de
  textos (`EFX-ING-029`). El catálogo de `data/` carga sin advertencias, y `ShippedCatalogValidationTest` lo comprueba
  en cada `./mvnw verify`.
- Qué se corrigió, cómo se midió (M0 a M4) y qué quedó abierto está en
  [`data-quality/APRENDIZAJES.md`](data-quality/APRENDIZAJES.md). El diagrama
  [`docs/operacion-catalogo.mermaid`](docs/operacion-catalogo.mermaid) muestra el ciclo: cambios en `data/`, staging,
  medición, publicación por alias, vuelta atrás y limpieza.
- **Catálogo local.** El catálogo de `data/` se carga en tu clúster con la propia aplicación: la parte `_01` en bulk y
  las demás en append (paso 7). Los vectores se generan al cargar, con TEI.

## ⚙️ Configuración

Todo se configura en `.env` (o con variables de entorno, que tienen prioridad). La aplicación lee `.env` y después
`.env.local`, si existe; lo que pongas en `.env.local` gana. `.env.example` trae la lista completa:

| Variable | Por defecto | Qué controla |
|---|---|---|
| `ELASTICSEARCH_URL` | — (obligatoria) | URL del clúster local, por ejemplo `https://localhost:9200`. Sin ella, la aplicación no arranca (`EFX-CFG-001`) |
| `ELASTICSEARCH_API_KEY` | — (obligatoria) | API key del clúster. Sin ella, la aplicación no arranca (`EFX-CFG-002`) |
| `ELASTICSEARCH_CA_CERT` | vacía | Ruta absoluta al PEM de la CA del clúster. Vacía, se usan las CA del sistema. Una ruta o un archivo inválidos detienen el arranque (`EFX-CFG-007`) |
| `ELASTIFLIX_INDEX_ALIAS` | `elastiflix-reloaded` | Alias del catálogo. Los índices se llaman `<alias>-<AAAAMMDD-HHMMSS>` |
| `ELASTIFLIX_TEI_URL` | `http://127.0.0.1:8085` | URL base de TEI. Una URL inválida detiene el arranque (`EFX-CFG-006`) |
| `ELASTIFLIX_TEI_QUERY_INSTRUCTION` | `Given a web search query, retrieve relevant passages that answer the query` | Tarea de la instrucción de cada consulta: se envía `Instruct: <tarea>\nQuery:<consulta>`. Las sinopsis van sin prefijo |
| `ELASTIFLIX_TEI_CONNECT_TIMEOUT` | `5s` | Tiempo máximo para conectar con TEI. Un valor inválido detiene el arranque (`EFX-CFG-006`) |
| `ELASTIFLIX_TEI_RESPONSE_TIMEOUT` | `30s` | Tiempo máximo de cada respuesta de TEI. Un valor inválido detiene el arranque (`EFX-CFG-006`) |
| `ELASTIFLIX_EMBEDDING_MODEL_LABEL` | `Qwen3-Embedding-0.6B` | Nombre del modelo que muestra la interfaz |
| `ELASTIFLIX_INGEST_BATCH_SIZE` | `100` | Películas por lote al cargar un archivo |
| `ELASTIFLIX_POSTER_BASE_URL` | `https://image.tmdb.org/t/p/w342` | Prefijo de las imágenes de los pósters |
| `SERVER_PORT` | `8080` | Puerto de la aplicación |

`GET /actuator/health` muestra el estado del catálogo (alias, índice vigente y conteo) y el de TEI (indicador `tei`).

## 🧪 Pruebas

| Comando | Qué corre | Necesita |
|---|---|---|
| `./mvnw verify` | Pruebas unitarias, de arquitectura (ArchUnit), Checkstyle y PMD | Nada más |
| `./mvnw verify -Pit` | Lo anterior más las pruebas de integración y el smoke test | `.env` con el clúster local y TEI en marcha |
| `./mvnw verify -Pit -Dit.test=RelevanceIT` | Solo el [harness de relevancia](eval/README.md): evalúa las 10 configuraciones contra `eval/judgments.jsonl` (`_rank_eval` en full-text y vectorial; `_msearch` + `RrfFusion` en las híbridas, más la prueba cruzada), con los mínimos de `eval/thresholds.json` como gate | `.env`, TEI en marcha y el catálogo de referencia |
| `./mvnw verify -Pit -Dit.test=CopySpreadIT -Deval.copies=true` | Mide las 10 configuraciones por separado en cada copia del índice; escribe `target/eval/copies.md`, `copies.json` y `positions.md`. Se ejecuta después de recargar el catálogo y se omite sin `-Deval.copies=true` | `.env`, TEI en marcha y el catálogo de referencia; ver [Medición por copia](eval/README.md#medición-por-copia) |
| `npm test` en `src/test/browser` | Pruebas del JavaScript de las páginas con Playwright | La aplicación en marcha y Node.js; ver [su README](src/test/browser/README.md) |
| `npm run capturas` en `src/test/browser` | Regenera las 22 capturas de `docs/capturas/`; valida archivos sin importarlos y llena el registro sin guardarlo | Aplicación con el catálogo de referencia, TEI y Node.js; ver [Capturas](src/test/browser/README.md#capturas) |

- `./mvnw verify` también carga las 14 partes de `data/` con el validador (`ShippedCatalogValidationTest`): deben pasar
  sin errores ni advertencias, así que una regla de carga nueva que avise sobre `data/` rompe el build.
- Las pruebas de integración que **escriben** usan alias propios `elastiflix-it-<aleatorio>` y los borran al
  terminar; nunca tocan el catálogo.
- Las que **leen** el catálogo están pensadas para el catálogo de referencia de 6 899 películas con el que se midió la
  precisión. Con otro catálogo, las que comparan conteos y posiciones se omiten y algunas pueden fallar, porque
  buscan películas concretas (por ejemplo, la `597`, Titanic).

## 🩺 Solución de problemas

| Síntoma | Causa probable | Qué hacer |
|---|---|---|
| No arranca con `EFX-CFG-001` o `EFX-CFG-002` | Falta `ELASTICSEARCH_URL` o `ELASTICSEARCH_API_KEY` | Revisa `.env` y arranca desde la raíz del repositorio |
| No arranca con `EFX-CFG-007` | `ELASTICSEARCH_CA_CERT` apunta a un archivo que no existe o que no es un PEM válido | Usa la ruta absoluta del certificado de la CA, o déjala vacía si la CA es del sistema |
| Encabezado «Sin conexión · EFX-ES-001» | URL, API key o CA incorrectas, o Elasticsearch no responde | Revisa `ELASTICSEARCH_URL`, `ELASTICSEARCH_API_KEY` y `ELASTICSEARCH_CA_CERT`, y repite el `curl` del paso 4 |
| Encabezado «Conectado · el catálogo todavía no existe» | El alias no existe | Haz la primera carga (paso 7) |
| Append rechazado con `EFX-IMP-010` | Todavía no hay catálogo | Carga primero en modo bulk o guarda un registro individual |
| La búsqueda vectorial o la carga fallan con `EFX-EMB-005` | TEI no está en marcha o no responde | Arranca el contenedor (paso 3) y comprueba `http://127.0.0.1:8085/health` |
| TEI tarda en responder la primera vez | Está descargando y cargando el modelo | Espera a que `/health` responda `200`; el avance se ve en `docker compose -f compose.tei.yml logs -f` |
| No arranca con `EFX-CFG-006` | `ELASTIFLIX_TEI_URL` o uno de los tiempos de espera de TEI no son válidos | Corrige el valor en `.env` o en `.env.local` |
| Carga rechazada con `EFX-IMP-004` | El nombre del catálogo es un índice concreto, no un alias | Conviértelo en alias (paso 9) |
| `RelevanceIT` o `VectorSearchIT` fallan después de recargar el catálogo | La recarga construye grafos HNSW nuevos y cada copia del índice tiene el suyo; las métricas y posiciones aproximadas pueden cambiar | Ejecuta `./mvnw verify -Pit -Dit.test=CopySpreadIT -Deval.copies=true`; revisa `target/eval/copies.md`, `copies.json` y `positions.md`, y recalibra las expectativas con esa evidencia siguiendo [Medición por copia](eval/README.md#medición-por-copia). No bajes mínimos para ocultar una regresión |
| `Port 8080 was already in use` | Otro proceso usa el puerto | Usa `SERVER_PORT=8090` |
| IntelliJ: `ClassNotFoundException` al arrancar | Compilación incremental incompleta tras un `./mvnw clean` | **Build › Rebuild Project** |
| Comandos que fallan en Windows | `cmd` o PowerShell no entienden `./mvnw`, `set -a` ni `cp` | Usa **Git Bash** |

Cada error de la aplicación tiene un código `EFX-<ÁREA>-<NNN>` y explica qué pasó, la causa probable y qué hacer.

## 🏗️ Arquitectura

```mermaid
flowchart LR
  user(["👤 Usuario"]) --> web["🌐 web<br/>Thymeleaf + Spring MVC"]
  web --> search["🔎 search<br/>BM25 · k-NN · RRF · facetas"]
  web --> ingest["📥 ingest<br/>validación · importación"]
  search --> core["⚙️ core<br/>cliente ES · catálogo · embeddings"]
  ingest --> core
  core --> es[("🗄️ Elasticsearch local<br/>alias elastiflix-reloaded")]
  core -->|"POST /embed"| tei["🧠 TEI en Docker<br/>Qwen3-Embedding-0.6B"]
```

Es una sola aplicación Spring Boot en un solo módulo de Maven. `core`, `search`, `ingest` y `web` son paquetes de
`com.bigfito.elastiflix`; `ArchitectureTest` (ArchUnit) comprueba que cada uno use solo lo que le toca, como indican
las flechas. El diagrama completo, con los flujos numerados de búsqueda, detalle y carga, está en
[`docs/arquitectura.mermaid`](docs/arquitectura.mermaid).

- **Lectura siempre por el alias.** Una carga bulk publica el índice nuevo con una sola llamada atómica a
  `_aliases` (`add` al nuevo y `remove_index` del anterior), así que nunca hay un momento sin catálogo.
- **Salud:** el indicador del catálogo consulta el alias y su conteo; el indicador `tei` consulta la salud de TEI.
- **RRF en la aplicación:** la híbrida pide las dos listas en un `_msearch` y las fusiona en Java; no depende de
  una licencia de pago.
- **Vectores fuera de las respuestas:** las búsquedas excluyen `plot_256`, `plot_512` y `plot_1024` de `_source`.
- **Facetas:** en Full-text salen de agregaciones `terms`; en Vectorial e Híbrida se calculan en la aplicación sobre
  los resultados devueltos.

## 📁 Estructura del repositorio

```
elastiflix-reloaded-local/
├── 📄 README.md · README.en.md
├── 📄 LICENSE                               MIT: solo el código, no los datos de películas
├── 📦 pom.xml · mvnw · mvnw.cmd · .mvn/     build de Maven (un solo módulo)
├── 🐳 compose.tei.yml                       TEI con Qwen3-Embedding-0.6B (GPU o CPU) en 127.0.0.1:8085
├── 🔑 .env.example                          variables para el clúster local y TEI (cópialo como .env)
├── ☕ src/main/java/com/bigfito/elastiflix/
│   ├── ElastiflixApplication.java          punto de entrada
│   ├── ⚙️  core/                            modelo · cliente ES · alias e índices · embeddings · errores
│   ├── 🔎 search/                          match / multi_match · knn · rrf · filtros · facetas
│   ├── 📥 ingest/                          validación · lectores JSON/CSV · importación
│   └── 🌐 web/                             controladores y 5 páginas Thymeleaf en español e inglés
├── 🖼️  src/main/resources/                  application.yml · plantillas · estáticos · mensajes ES/EN
├── 🧪 src/test/                            java/ (mismos paquetes) · resources/ · browser/ (pruebas y capturas Playwright)
├── 🎯 eval/                                consultas, juicios, mínimos y medición por copia del harness
├── 🎞️  data/                               catálogo completo de 6 899 películas en 7 partes (.json y .csv)
├── 🧼 data-quality/                       ronda 4 de calidad del catálogo: fuente de cada sinopsis, cambios, informes
├── 🗄️  elasticsearch/                       mapping del índice y películas de ejemplo (.json y .csv)
├── 🧹 config/                              reglas de Checkstyle y PMD
├── 📚 docs/                                convenciones de código · arquitectura · operación del catálogo · capturas
└── 🎨 design/                              mockups y tokens de diseño
```

## 🧰 Stack

| | Componente | Versión |
|---|---|---|
| ☕ | Java (LTS) | 25 |
| 🍃 | Spring Boot | 4.2.0 |
| 📦 | Maven (Maven Wrapper) | 3.10.2 |
| 🖼️ | Thymeleaf | 3.1.7 |
| 🔍 | Cliente Java de Elasticsearch | 9.5.6 (gestionado por Spring Boot) |
| 🧩 | Jackson 3 (`Jackson3JsonpMapper`) | 3.1.8 |
| 🧠 | Qwen3-Embedding-0.6B, servido por Text Embeddings Inference (TEI) | TEI 1.10.1 en Docker |
| 🧹 | Checkstyle · PMD · ArchUnit (`archunit-junit6`) | 14.5.0 · 7.30.0 · 1.5.1 |

Sin Spring Data Elasticsearch ni Lombok: la aplicación usa directamente el cliente Java de Elasticsearch para
controlar el retriever `knn`, el `_msearch` de la híbrida y los alias. RRF se calcula en Java y TEI se llama por HTTP.

## ✅ Calidad de código

`./mvnw verify` falla ante la primera violación:

| Herramienta | Revisa |
|---|---|
| Checkstyle 14.5.0 | Tamaño y complejidad de métodos, nombres, Javadoc, `catch` vacíos, `System.out`, inyección por campo, secretos literales |
| PMD 7.30.0 | Complejidad cognitiva, clases dios, excepciones genéricas, código sin uso |
| ArchUnit 1.5.1 | Dependencias entre los paquetes `core`, `search`, `ingest` y `web`; Spring MVC y Servlet solo en `web`; la web no usa el cliente de Elasticsearch |

Las reglas de estilo y diseño (Java 25 con mesura, SOLID, métodos cortos, errores con códigos `EFX-*`, logging con
SLF4J, Javadoc) están en [`docs/convenciones-java.md`](docs/convenciones-java.md).

**Seguridad.** La demo no tiene autenticación ni protección CSRF: es intencional, porque no hay sesión que proteger y
la usa una persona a la vez. Los secretos van solo en `.env` o `.env.local`, en tu máquina; nunca en el código, el
YAML, las pruebas ni los logs.

## 📸 Capturas

Páginas completas de la aplicación actual, conectada al catálogo local de 6 899 películas, en español e inglés
(ventana de 1440 px). Se regeneran con `npm run capturas` en `src/test/browser`; las instrucciones están en
[su README](src/test/browser/README.md).

| Página | Español | English |
|---|---|---|
| Inicio `GET /` | ![Inicio](docs/capturas/inicio.png) | ![Inicio (EN)](docs/capturas/inicio-en.png) |
| Resultados · Full-text | ![Resultados · Full-text](docs/capturas/resultados-fulltext.png) | ![Resultados · Full-text (EN)](docs/capturas/resultados-fulltext-en.png) |
| Resultados · Vectorial | ![Resultados · Vectorial](docs/capturas/resultados-vectorial.png) | ![Resultados · Vectorial (EN)](docs/capturas/resultados-vectorial-en.png) |
| Resultados · Híbrida | ![Resultados · Híbrida](docs/capturas/resultados-hibrida.png) | ![Resultados · Híbrida (EN)](docs/capturas/resultados-hibrida-en.png) |
| Detalle de película `GET /pelicula/{id}` | ![Detalle de película](docs/capturas/detalle.png) | ![Detalle de película (EN)](docs/capturas/detalle-en.png) |
| Detalle sin búsqueda (`EFX-SRCH-012`) | ![Detalle sin búsqueda](docs/capturas/detalle-sin-busqueda.png) | ![Detalle sin búsqueda (EN)](docs/capturas/detalle-sin-busqueda-en.png) |
| Cargar datos · Registro individual | ![Cargar datos · Registro individual](docs/capturas/cargar-registro.png) | ![Cargar datos · Registro individual (EN)](docs/capturas/cargar-registro-en.png) |
| Cargar datos · CSV válido, listo para importar | ![Cargar datos · CSV válido](docs/capturas/cargar-csv-valido.png) | ![Cargar datos · CSV válido (EN)](docs/capturas/cargar-csv-valido-en.png) |
| Cargar datos · CSV que no coincide con el mapping | ![Cargar datos · CSV inválido](docs/capturas/cargar-csv-invalido.png) | ![Cargar datos · CSV inválido (EN)](docs/capturas/cargar-csv-invalido-en.png) |
| Acerca de `GET /acerca` | ![Acerca de](docs/capturas/acerca.png) | ![Acerca de (EN)](docs/capturas/acerca-en.png) |
| Ruta desconocida | ![Ruta desconocida](docs/capturas/no-encontrada.png) | ![Ruta desconocida (EN)](docs/capturas/no-encontrada-en.png) |

## 📖 Documentación

| Documento | Para qué |
|---|---|
| 🏗️ [`docs/arquitectura.mermaid`](docs/arquitectura.mermaid) | Arquitectura y flujos numerados de búsqueda, detalle y carga |
| 🔁 [`docs/operacion-catalogo.mermaid`](docs/operacion-catalogo.mermaid) | Operación del catálogo: ronda de calidad, staging, medición, publicación por alias y vuelta atrás |
| 📐 [`docs/convenciones-java.md`](docs/convenciones-java.md) | Cómo está escrito el código y qué verifica el build |
| 🗄️ [`elasticsearch/elastiflix-reloaded-mapping.json`](elasticsearch/elastiflix-reloaded-mapping.json) | Mapping del índice: 34 campos, estricto (`dynamic: strict`), analizador `english` en `plot` y `overview` |
| 🎯 [`eval/README.md`](eval/README.md) | Harness de relevancia: consultas, escala de juicios, métricas y cómo correrlo |
| 🎞️ [`data/README.md`](data/README.md) | Catálogo completo en 7 partes: cómo cargarlo y su formato |
| 🧼 [`data-quality/APRENDIZAJES.md`](data-quality/APRENDIZAJES.md) | Ronda 4 de calidad del catálogo (noviembre de 2026): qué se corrigió, con qué fuentes y qué quedó abierto |
| 📜 [`data-quality/fuentes/plot-fuentes.tsv`](data-quality/fuentes/plot-fuentes.tsv) | Artículo y revisión de Wikipedia de cada sinopsis |
| 🎬 [`elasticsearch/fixtures/`](elasticsearch/fixtures/) | Cuatro películas de ejemplo en `.json` y `.csv`, y un vector de consulta |
| 🎨 [`design/README.md`](design/README.md) | Mockups de las páginas y tokens de diseño |
| 🧪 [`src/test/browser/README.md`](src/test/browser/README.md) | Pruebas de navegador |
| 📸 [`docs/capturas/`](docs/capturas/) | Capturas de las páginas |
| ⚖️ [`LICENSE`](LICENSE) | Licencia MIT del código. No cubre los datos de TMDB ni de Wikipedia |

**Referencias de Elasticsearch:**
[match](https://www.elastic.co/docs/reference/query-languages/query-dsl/query-dsl-match-query) ·
[multi_match](https://www.elastic.co/docs/reference/query-languages/query-dsl/query-dsl-multi-match-query) ·
[kNN retriever](https://www.elastic.co/docs/reference/elasticsearch/rest-apis/retrievers/knn-retriever) ·
[_msearch](https://www.elastic.co/docs/api/doc/elasticsearch/operation/operation-msearch) ·
[RRF](https://www.elastic.co/docs/reference/elasticsearch/rest-apis/retrievers/rrf-retriever) ·
[dense_vector](https://www.elastic.co/docs/reference/elasticsearch/mapping-reference/dense-vector) ·
[alias](https://www.elastic.co/docs/manage-data/data-store/aliases)

## 🙏 Créditos y aviso de uso

**Fines académicos y demostrativos.** Elastiflix-Movies Java es un proyecto académico que demuestra técnicas de
búsqueda full-text, vectorial e híbrida. No es un producto comercial: no se vende, no muestra publicidad y de ninguna
manera pretende obtener un lucro comercial con él ni con la información que usa.

**Licencia.** El código se publica bajo licencia [MIT](LICENSE); esa licencia cubre solo el código, no los datos de
películas, que conservan la licencia de sus fuentes (TMDB, con sus términos de uso; Wikipedia, CC BY-SA 4.0).

**Créditos de la información.** Los créditos de la información de las películas corresponden a:

- **[TMDB](https://www.themoviedb.org/)** (The Movie Database): datos de las películas y pósters.
  *This product uses the TMDB API but is not endorsed or certified by TMDB.* La atribución también aparece en el pie de
  cada página y en «Acerca de» › «Créditos y aviso de uso», que también trae el aviso de fines académicos.
- **[Wikipedia en inglés](https://en.wikipedia.org/)**: sinopsis de las películas cuya etiqueta `enrichment.plot` es
  `wikipedia_plot_AAAA-MM-DD`. Son extractos de la sección de trama, de 3 000 caracteres como máximo y con los
  espacios normalizados; el artículo y la revisión de cada una están en
  [`data-quality/fuentes/plot-fuentes.tsv`](data-quality/fuentes/plot-fuentes.tsv) (cada revisión se abre en
  `https://en.wikipedia.org/w/index.php?oldid=<revid>`). Las demás sinopsis son el overview de TMDB
  (`tmdb_overview`) o de origen sin verificar (`unverified`); ver [Procedencia del catálogo](#-procedencia-del-catálogo). El contenido de
  Wikipedia se publica bajo la licencia
  [Creative Commons Atribución-CompartirIgual 4.0](https://creativecommons.org/licenses/by-sa/4.0/deed.es).

Los nombres, marcas, pósters y textos pertenecen a sus respectivos titulares. Este proyecto no está afiliado ni
avalado por TMDB ni por Wikipedia.

---

<div align="center">

Hecho con ☕ y 🍿

</div>
