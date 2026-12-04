<div align="center">

# 🎬 Elastiflix-Movies Java

*(repo: elastiflix-reloaded-local, the local variant of elastiflix-reloaded)*

**Search movies by keywords, by meaning, or by both, and compare how each mode responds.**

A web demo of **full-text (BM25)**, **vector (k-NN)**, and **hybrid (RRF)** search over a movie catalog in a
**local Elasticsearch**, with **Qwen3-Embedding-0.6B** embeddings served by **Text Embeddings Inference (TEI)** and a
Spanish and English interface.

![Java](https://img.shields.io/badge/Java-25_LTS-FFCDB2?style=for-the-badge&logo=openjdk&logoColor=2E2A3B&labelColor=FBF7F1)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.2.0-BDE8D7?style=for-the-badge&logo=springboot&logoColor=1E7A5C&labelColor=FBF7F1)
![Maven](https://img.shields.io/badge/Maven-3.10.2-FBE7A1?style=for-the-badge&logo=apachemaven&logoColor=A9502A&labelColor=FBF7F1)
![Elasticsearch](https://img.shields.io/badge/Elasticsearch-local_9.x-BFE0F6?style=for-the-badge&logo=elasticsearch&logoColor=1F6FA8&labelColor=FBF7F1)
![TEI](https://img.shields.io/badge/TEI_1.10.1-Qwen3--Embedding--0.6B-F6D6E8?style=for-the-badge&logo=huggingface&logoColor=A33A73&labelColor=FBF7F1)
![Thymeleaf](https://img.shields.io/badge/Thymeleaf-3.1.7-CDBDF6?style=for-the-badge&logo=thymeleaf&logoColor=6A50C8&labelColor=FBF7F1)

[Español](README.md) · **English**

</div>

---

## 🗂️ Elastiflix family

**elastiflix-reloaded** is the current Elastiflix demo. This repository, **elastiflix-reloaded-local**, is its local
variant: it runs only on your machine, with your own Elasticsearch and Qwen3 embeddings served by TEI.

- **[elastiflix-reloaded](https://github.com/bigfito/elastiflix-reloaded)**: the current demo (Java 25, Spring Boot 4.1, Elasticsearch Serverless; full-text, k-NN and hybrid RRF search, with built-in data loading).
- [elastiflix-java](https://github.com/bigfito/elastiflix-java): previous version, which compares six search modes (ELSER, E5, reranking).
- [elastiflix-loader-java](https://github.com/bigfito/elastiflix-loader-java): bulk loader for the `elastiflix-movies` index that `elastiflix-java` uses.
- Inspired by Elastic's original demo [elastic/Elastiflix](https://github.com/elastic/Elastiflix) (forked at [bigfito/elastiflix](https://github.com/bigfito/elastiflix)).

## 🎯 Goal

Elastiflix-Movies Java is an academic demo that puts the three ways of searching in Elasticsearch side by side:

- **Full-text:** finds the movies whose title or plot contains your words.
- **Vector:** finds the movies whose plot *means* something similar to what you describe, even if it shares no
  words with it.
- **Hybrid:** combines both lists into one.

Every result shows where its score comes from, so you can see why a movie ranks first in one mode and lower in
another. The app also lets you **load and validate** movies (one at a time or from `.json` and `.csv` files) and
generates the vector of each plot with Qwen3-Embedding-0.6B, served by TEI.

> [!NOTE]
> **A project for academic and demonstration purposes only.** It does not seek or intend any commercial profit. The
> movie information belongs to its sources, [TMDB](https://www.themoviedb.org/) and [Wikipedia](https://en.wikipedia.org/); see
> [Credits and terms of use](#-credits-and-terms-of-use).

## 📚 Contents

- [🗂️ Elastiflix family](#️-elastiflix-family)
- [✨ What you can do](#-what-you-can-do)
- [🚀 Getting started, end to end](#-getting-started-end-to-end)
- [🔎 The three search modes](#-the-three-search-modes)
- [🎛️ Results, filters, and pagination](#️-results-filters-and-pagination)
- [📥 Loading data](#-loading-data)
- [🧼 Catalog provenance](#-catalog-provenance)
- [⚙️ Configuration](#️-configuration)
- [🧪 Tests](#-tests)
- [🩺 Troubleshooting](#-troubleshooting)
- [🏗️ Architecture](#️-architecture)
- [📁 Repository layout](#-repository-layout)
- [🧰 Stack](#-stack)
- [✅ Code quality](#-code-quality)
- [📸 Screenshots](#-screenshots)
- [📖 Documentation](#-documentation)
- [🙏 Credits and terms of use](#-credits-and-terms-of-use)

---

## ✨ What you can do

| | Page | What it offers |
|---|---|---|
| 🏠 | **Home** `GET /` | Type a query, pick the mode and its settings, or try a suggestion |
| 📋 | **Results** `GET /buscar` | Scores for each mode, filters with counts, pages of 25 · 50 · 100 |
| 🎬 | **Detail** `GET /pelicula/{id}` | Full movie record, amounts in USD, and a way back to the results with the search intact |
| 📥 | **Load data** `GET /cargar` | A single record or `.json` / `.csv` files, validated against the mapping; append and bulk modes |
| ℹ️ | **About the demo** `GET /acerca` | How each mode works, results and filters, how data is loaded and validated, the measured precision, every catalog field, and the credits |

The whole interface is in **Spanish and English**: an «ES · EN» switch in the header, the `?lang=en` parameter,
and the `elastiflix-lang` cookie. The footer shows the current index and how many movies it holds.

---

## 🚀 Getting started, end to end

When you finish these steps, the app will be running at http://localhost:8080 with your own catalog in your local
Elasticsearch, and you will have run a search in each mode.

### 1. Requirements

| You need | For |
|---|---|
| ☕ **JDK 25** | Building and running. You don't need Maven: the repository ships the Maven Wrapper (`./mvnw`) |
| 🐙 **Git** | Cloning the repository. On **Windows**, use **Git Bash** for every command in this guide |
| 🐳 **Docker** with an NVIDIA GPU, or CPU only | Running TEI with the Qwen3-Embedding-0.6B model. A GPU is faster; without one it works the same |
| 🗄️ **A local Elasticsearch 9.x** | Storing the catalog and searching. Tested with 9.5.7, `basic` license, TLS with its own CA, and an API key. It is managed outside this repository |
| 🌐 A browser | Using the app |
| 🟢 Node.js 22 or later *(optional)* | For Playwright tests and screenshot regeneration |

### 2. Gather your Elasticsearch details

This repository doesn't start Elasticsearch: it uses the one you already run. You need three things:

1. The cluster **URL**, for example `https://localhost:9200`.
2. The **absolute path to the CA certificate** (PEM) that signed the cluster's TLS certificate. If a CA your system
   already trusts signed it, you don't need it.
3. A cluster **API key**, created in Kibana (**Stack Management › API keys**) or with `POST /_security/api_key`. An
   unrestricted key works. If you prefer to limit it, these are the privileges the app uses:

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

   `manage` moves the catalog alias; `monitor` and `cancel_task` are only needed by the migration command in the
   optional step. Official guide:
   [Elasticsearch API keys](https://www.elastic.co/docs/deploy-manage/api-keys/elasticsearch-api-keys).

### 3. Clone the repository and start TEI

```bash
git clone https://github.com/bigfito/elastiflix-reloaded-local.git
cd elastiflix-reloaded-local

docker compose -f compose.tei.yml up -d tei                     # with an NVIDIA GPU
docker compose -f compose.tei.yml --profile cpu up -d tei-cpu   # or, without a GPU
```

Start only one of them: they use the same port. TEI listens on `127.0.0.1:8085`, on your machine only. The first time,
it downloads the model from Hugging Face and takes a few minutes; the model stays in the `tei-models` volume for the
next runs. Check that it is ready:

```bash
curl -sS -o /dev/null -w '%{http_code}\n' http://127.0.0.1:8085/health
```

It must print `200`. While the model downloads, the connection fails; you can follow the progress with
`docker compose -f compose.tei.yml logs -f tei` (or `tei-cpu`).

### 4. Configure `.env` and check the connection

```bash
cp .env.example .env
```

Open `.env` and fill in the two required variables and the CA path:

```dotenv
ELASTICSEARCH_URL=https://localhost:9200
ELASTICSEARCH_API_KEY=<your-api-key>
ELASTICSEARCH_CA_CERT=<absolute-path-to-the-ca-pem>
```

The application reads `.env` the way Bash does: put a value with spaces in quotes, and a Windows path in single
quotes (`ELASTICSEARCH_CA_CERT='E:\my certificates\ca.crt'`); the quotes are not part of the value. Everything else
already has a default, including the TEI URL (see [Configuration](#️-configuration)). `.env` is in
`.gitignore`: it is never committed. To change something without editing `.env`, put it in `.env.local`, which is also
in `.gitignore` and is read afterwards: its values win.

> [!IMPORTANT]
> Run every command **from the repository root**: the app reads `.env` from the folder it runs in.

Check that Elasticsearch answers with those details:

```bash
set -a; . ./.env; set +a      # exports the .env variables to this terminal (only for the curl call)

curl -sS --ssl-no-revoke --cacert "$ELASTICSEARCH_CA_CERT" \
  -H "Authorization: ApiKey $ELASTICSEARCH_API_KEY" "$ELASTICSEARCH_URL"
```

It returns the cluster name and version. If you left `ELASTICSEARCH_CA_CERT` empty, drop `--cacert` and its value.
On Windows, `--ssl-no-revoke` prevents Schannel error 60 when it cannot check revocation for a private CA; the CA is
still validated. On other systems, if your `curl` does not recognize that option, drop it. A certificate error means
the CA is not the one that signed the cluster's certificate; a `401`, that the API key is not valid.

### 5. Build and verify

```bash
./mvnw verify
```

It compiles, runs the unit and architecture tests, and checks the style with Checkstyle and PMD. It needs no network
and no Elasticsearch. It must end with `BUILD SUCCESS`.

### 6. Start the app

```bash
./mvnw spring-boot:run
```

Open http://localhost:8080. With a cluster that has no catalog yet, the header says **«Conectado · el catálogo todavía no existe»**
(«Connected · the catalog doesn't exist yet» in English): the connection works and there are no movies yet.

Other ways to start it:

```bash
./mvnw -q package -DskipTests
java -jar target/elastiflix-reloaded-0.1.0-SNAPSHOT.jar      # same result, from the jar
```

- **IntelliJ IDEA:** open the root folder as a Maven project and run
  `com.bigfito.elastiflix.ElastiflixApplication` with the repository root as the working directory.
- **Another port:** `SERVER_PORT=8090 ./mvnw spring-boot:run`.
- **Stop it:** `Ctrl+C` in the terminal.

### 7. Create the catalog with the first load

The catalog is the `elastiflix-reloaded` alias (configurable), which points to an
`elastiflix-reloaded-<YYYYMMDD-HHMMSS>` index. **The first load creates it**, with the repository's mapping. The
mapping is strict (`"dynamic": "strict"`): Elasticsearch rejects a document with a field it does not declare, and
the load validation already rejects that file before writing (`EFX-ING-007`). It applies to indices created from this
version on.

1. Go to **Load data** (http://localhost:8080/cargar?lang=en) and open the **Import .json** tab.
2. The «Load mode» card already has **bulk** selected; append is disabled while there is no catalog.
3. Pick `elasticsearch/fixtures/movies-sample.json`: four real movies (Titanic, Inception, WALL·E, and The
   Equalizer 2).
4. Click **Validate file**. When validation finishes, click **Replace the catalog with 4 records**.
5. When step 5, «Publication», is completed, reload the page: the footer shows the new index and **4 movies**.

To get the **full 6,899-movie catalog**, use the files in [`data/`](data/README.md#english): load
`elastiflix-reloaded_01.json` in **bulk** and then `_02` to `_07` in **append** (or the same ones in `.csv`). Each part
is under 5 MB and also works on its own, in bulk, as a smaller catalog of about 985 movies. Each plot is embedded with
TEI as it loads: with a GPU, the full catalog takes a few minutes; with a CPU, quite a bit longer.

You can also create the catalog by saving a movie in the **Single record** tab (`id`, `title`, and `plot` are
required). To load your own catalog, prepare a `.json` or `.csv` file as described in [Loading data](#-loading-data);
«About» › «The catalog» lists every field and whether it is required.

### 8. Search

On **Home**, try:

| Mode | Type | What to expect |
|---|---|---|
| Full-text | `titanic` | A keyword match on the title |
| Vector | `a luxury liner hits an iceberg on its maiden voyage` | Titanic first on all three vector fields, even though no word matches the title |
| Hybrid | `dreams within dreams` | Inception first; every card shows BM25, k-NN, RRF, and its position in each list |

Click a movie title to see its detail, and switch to **ES** in the header to see the Spanish interface. With only
four movies, any vector search returns all four in some order: what matters is the order and the scores.

### 9. Optional: turn a concrete index into an alias

If your cluster already has a **concrete index** named `elastiflix-reloaded` (not an alias), the app won't load
data into it. This command copies it to `elastiflix-reloaded-<YYYYMMDD-HHMMSS>` and, in a single call, deletes the
concrete index and creates the alias. The new index uses the strict mapping: if the concrete index has fields the
mapping does not declare, the copy fails with `EFX-ES-006` and the concrete index stays as it was. It exits on its own:

```bash
./mvnw spring-boot:run "-Dspring-boot.run.arguments=--elastiflix.bootstrap.enabled=true --spring.main.web-application-type=none"
```

If the name is already an alias, it creates and deletes nothing: the log says which index it points to and the
process exits with code 0. If the name doesn't exist, it stops without creating anything: in that case, the first
load creates the catalog (step 7).

---

## 🔎 The three search modes

### 🔤 Full-text (lexical) · BM25

Matches terms in the titles (`title`, `original_title`) or in the plot (`plot`), all `text`. Plots are in English:
with `plot`, a query in Spanish finds almost no matches. `plot` and `overview` use the `english` analyzer (English
stemming and stop words: "dreams" finds "dream"); titles use the standard one.

| Setting | Options |
|---|---|
| Query type | `match` (one field: `title`, `original_title`, **or** `plot`) · `multi-match` (`best_fields` over both titles) |
| Operator | `OR` (one word is enough; default) · `AND` (all words; with `multi-match`, in the same field) |

> [!TIP]
> **BM25** is Elasticsearch's default scoring algorithm: it favors terms that are rare in the catalog;
> `k1 = 1.2` limits how much repeating a term adds and `b = 0.75` adjusts for the field length.

### 🧭 Vector · k-NN

Your query is turned into a vector with **Qwen3-Embedding-0.6B**, served by TEI, and Elasticsearch returns the movies
whose plot (`plot`) has the closest vector, using an **HNSW** graph.

| Field | Dimensions | Source |
|---|---|---|
| `plot_256` | 256 | First values of the 1024 vector, renormalized by the app (Matryoshka) |
| `plot_512` | 512 | First values of the 1024 vector, renormalized by the app (Matryoshka) |
| `plot_1024` | 1024 | The model's full vector |

| Setting | Default | Rule |
|---|---|---|
| `k` | 100 | Results returned by the vector search |
| `num_candidates` | 200 | `k ≤ num_candidates ≤ 10,000` |

The three fields share the same configuration (`hnsw`, `m = 16`, `ef_construction = 100`, `cosine`, float without
quantization): the only difference is the number of dimensions. **Measured precision** with the
[relevance harness](eval/README.md#-relevance-harness): 40 queries in Spanish and English, with graded judgments, on the
6,899-movie catalog.

| Field | 🥇 Correct in 1st place | Top 5 | Top 10 | MRR@10 | nDCG@10 |
|---|---|---|---|---|---|
| `plot_256` | 11 of 40 (28%) | 24 | 29 | 0.484 | 0.447 |
| `plot_512` | 16 of 40 (40%) | 28 | 30 | 0.571 | 0.524 |
| `plot_1024` | 14 of 40 (35%) | 27 | 32 | 0.528 | 0.507–0.509 |

> Measured on 2 Dec 2026 with Qwen3-Embedding-0.6B, local Elasticsearch 9.5.7, and the current
> `elastiflix-reloaded-20261203-024733` index. Each index copy has its own HNSW graph: when the primary and replica
> differ after rounding to three decimals, the lower–upper range is shown. Here 512 dimensions scores above 1024.
> 760 (query, movie) pairs in some top 10 across the 10 configurations have no judgment yet and count as not relevant,
> so Qwen3 may be somewhat under-measured. Even so, on this harness it is clearly below the previous model (see
> [eval/README.md](eval/README.md#-relevance-harness)).

Queries are sent to TEI with the instruction
`Instruct: Given a web search query, retrieve relevant passages that answer the query\nQuery:` before the text
(`\n` is a line break, and there is no space after `Query:`); plots are sent as they are, with no prefix. The app calls
TEI's `POST /embed` in batches of 32.

### 🔀 Hybrid · RRF

The app runs both searches in a single `_msearch` call: the full-text one and the vector one (`knn`), each with size
`k` and with the filters. It then **fuses them in Java** with RRF, by the **position** of each movie in each list, not
by its score, because BM25 and similarity scores are on different scales. It doesn't use Elasticsearch's `rrf`
retriever: that needs a paid license, and the local cluster has a `basic` license.

| Parameter | Value |
|---|---|
| `rank_constant` | 60 |
| Window of each list | equal to `k` |
| Ties | First the best position in either list; then the `id` |

Every result shows its BM25 score, its k-NN similarity, its position in each list, and the RRF score:
`Σ 1 / (60 + position)`. The fused list is cut at `k`.

### 📏 Which mode to use, according to the harness

nDCG@10 from the [relevance harness](eval/README.md#-relevance-harness): 40 queries with graded judgments, where 1
means the best movies ended up at the top.

| Configuration | Total | es · plot | en · plot | es · title | en · title |
|---|---|---|---|---|---|
| `knn_plot_1024` | **0.507–0.509** | **0.491** | 0.625 | **0.079–0.091** | 0.629–0.630 |
| `rrf_title_knn256` (default) | 0.305 | 0.254 | 0.265 | 0.015 | **0.867–0.868** |
| `rrf_plot_knn1024` | 0.482 | 0.345 | **0.686** | 0.034 | 0.726–0.728 |

Measured on 2 Dec 2026 by `RelevanceIT` and `CopySpreadIT` with Qwen3-Embedding-0.6B on the current
`elastiflix-reloaded-20261203-024733` index. The `bm25_*` and `knn_*` configurations are evaluated with `_rank_eval`,
and the `rrf_*` ones with the app's own two-search `_msearch` and `RrfFusion`.

- **512-dimensional vector search is the best overall:** `knn_plot_512` reaches 0.524, above `knn_plot_1024`
  (0.507–0.509). The latter finds the movie by its plot in both languages (0.491 in Spanish and 0.625 in English),
  but hardly ever a title in Spanish (0.079–0.091).
- **The default hybrid is useful for searching by title in English** (0.867–0.868), but stays at 0.305 overall.
  `rrf_plot_knn1024`, which mixes the plot, reaches 0.482 and is the best with English plot queries (0.686).
- **BM25 on the title is only useful for searching by title in English**; overall it stays at 0.116. `bm25_plot`
  stays at 0.303–0.304: plots are in English.
- **Limits of this measurement.** 760 (query, movie) pairs appearing in some top 10 across the 10 configurations still
  have no judgment (`target/eval/pending.jsonl`): if any of those movies is correct, the measurement counts it as not
  relevant. As historical context, the current minimums in `eval/thresholds.json` were set from the lowest copy of
  `elastiflix-reloaded-20261202-232935` and `elastiflix-reloaded-20261203-024733`, minus 0.05 and rounded down.

## 🎛️ Results, filters, and pagination

| | Full-text | Vector | Hybrid |
|---|---|---|---|
| **Score** | BM25 (no fixed scale) | `(1 + cosine) / 2`, between 0 and 1 | BM25 + k-NN + RRF |
| **Max results** | 10,000 (`index.max_result_window`) | `k` | `k` (cut after fusion) |
| **Filters in Elasticsearch** | `filter` context | `filter` of the `knn` retriever | in each of the two searches of the `_msearch` |
| **Filter counts** | `terms` aggregations | computed in the app | computed in the app |

- **Filters:** `adult`, `genres`, `release_date` (from–to), `spoken_languages`, `rating`. Different filters must all
  match; within one filter, one value is enough. They apply with **APPLY**. No movie in the `data/` catalog is adult
  content; the `adult` filter stays for catalogs a user loads.
- **Dynamic values:** each filter only shows the values present in the results, with their count.
- **No results:** the page suggests adjustments for the mode, or removing filters if they emptied the list.
- **Posters:** loaded from the TMDB image CDN using `poster_path`.
- **Detail:** opened from a result, it keeps the search in the URL to go back to it. A direct link without a search
  answers 400 (`EFX-SRCH-012`), and an `id` that doesn't exist, 404.

## 📥 Loading data

```mermaid
flowchart LR
  A["1 · Browser<br/>check"] --> B["2 · Upload<br/>to the server"]
  B --> C["3 · Validation<br/>against the mapping"]
  C -->|"any error"| X["⛔ Stops<br/>nothing is imported"]
  C -->|"append (default)"| W["4 · Write to the catalog<br/>through the alias · batches of 100"]
  W -->|"fails or is cancelled"| V["⏸️ What was written stays<br/>the page says how many"]
  C -->|"bulk"| D["4 · Import<br/>deletes orphans · temporary index<br/>with the file only"]
  D --> E["5 · Publish<br/>atomic alias swap<br/>and deletion of the previous index"]
  D -->|"fails"| Y["↩️ The temporary index is deleted<br/>catalog untouched"]
  E -->|"not confirmed and the alias<br/>can't be read"| Z["⚠️ EFX-IMP-006<br/>the temporary index is kept"]
```

A file is loaded in one of two modes, chosen on the «Load mode» card:

- **Append** (default, deletes nothing): movies are added to the current index through the alias, in batches of 100
  and without a temporary index. An `id` that already exists is replaced; before starting, the page says how many
  will be replaced. If a batch is rejected (`EFX-IMP-008`) or the load is cancelled (`EFX-IMP-009`), what was already
  written stays and the page says how many movies were added.
- **Bulk** (replaces the catalog): movies are written to a new temporary index that holds **only** the file's movies;
  on publishing, the alias moves to that index in a single operation and the previous index is deleted. Before
  importing, the load also deletes any `<alias>-<YYYYMMDD-HHMMSS>` index that is not the live one (leftovers of earlier
  loads); an index that has another alias is never deleted. The page
  warns how many movies the catalog being deleted has. If anything fails before publishing, the catalog is left as
  it was.
- **No catalog yet:** bulk and the single record create the index with the mapping and the alias; append stays
  blocked (`EFX-IMP-010`) until the catalog exists.

A catalog larger than 25 MB is loaded with one bulk (the first file) and several appends. That is how the full
catalog in [`data/`](data/README.md#english), split into 7 parts, is loaded.

| Form | Format |
|---|---|
| ✍️ Single record | A form with the mapping's fields (`id`, `title`, and `plot` required, `plot` at least 40 characters); checked with the same rules as a file and written **directly to the catalog** |
| 🧾 `.json` | An index export (an object with `documents` and, optionally, `mapping` and `document_count`), an array of movies, or NDJSON |
| 📊 `.csv` | UTF-8 with or without BOM, comma, semicolon, or tab separator, **header required**; lists, nested objects, and `enrichment` as JSON in the cell |

- **Required fields:** in both formats and both modes, `id`, `title`, and `plot` with a value (in `.csv`, as header
  columns); everything else is optional. «About» › «The catalog» covers it field by field, and the full mapping is in
  [`elasticsearch/elastiflix-reloaded-mapping.json`](elasticsearch/elastiflix-reloaded-mapping.json).
- **Before uploading:** only `.json` or `.csv`, no double extensions, at most **25 MB** (a fixed limit), UTF-8.
- **Against the mapping:** the whole file is checked, all or nothing. If something doesn't match, each error is shown
  (record, `id`, field, received value, what the mapping expects), and the report can be downloaded as CSV.
- **Zeros and lists:** a `0` in `budget`, `revenue`, `runtime`, `vote_average`, or `vote_count` is stored without a
  value (`EFX-ING-023`): in this catalog a zero means unknown. An empty optional text is also stored without a value
  (`EFX-ING-022`) and a gap in a list is skipped (`EFX-ING-021`). A repeated text in `genres`, `cast`,
  `production_companies`, `production_countries`, or `spoken_languages`, or a keyword with the same `id`, is skipped
  and the first occurrence is kept (`EFX-ING-024`).
- **Text:** on validation, a text, an item of a text list, a keyword or collection name, and an `enrichment`
  label are stripped, a hard space (U+00A0) becomes a normal space, repeated spaces become one (line breaks
  are kept), and the result is stored in NFC. If the
  value changes, the load warns (`EFX-ING-029`) and keeps the normalized text. If stripping leaves it empty,
  the empty-value rule applies and this warning is not added. `id` is left as it arrived: a space in it is part
  of the identifier.
- **Plot:** a `plot` that is a placeholder (for example `[No information found]` or `[No match found]`), that opens
  with an assistant refusal ("I don't have information", "Please provide"), or that is shorter than 40 characters
  rejects the file, or the single record (`EFX-ING-025`). Those refusals only count at the start: a character can
  say them inside the plot. Language-model leftovers (for example "I couldn't find", "find any information",
  "knowledge cutoff", "is a 2004 film, not 2005", "please provide more information", or "here's a summary"),
  markdown, and a ", not Name" clarification right after "directed by" or "produced by" are warnings and do not
  stop the load (`EFX-ING-026`). A quoted apology ("I'm sorry") is dialogue and is not warned. A plot repeated
  inside the same file is also a warning (`EFX-ING-027`). A themes essay (for example "main themes", "the main
  theme of", "at its core", "explores the theme of", "delves into the complexities", "one of the primary themes",
  or a "Themes:" heading) is also a warning (`EFX-ING-028`). "the complexities of their relationships" and "delves
  into the struggle" do not count: they are plot prose. They are warnings because an error would reject the whole
  file. The catalog in [`data/`](data/README.md#english) does not contain the phrases that reject a load, does not
  keep those essay phrases, and does not share plots.
- **Vectors:** `plot_256`, `plot_512`, and `plot_1024` are **always** generated from `plot` with TEI
  (Qwen3-Embedding-0.6B). If the file includes them, they are ignored with a warning; the form doesn't ask for them.
- **Provenance:** `enrichment` is optional (`null` or absent is fine too). When present, it is an object whose keys
  are the 21 the mapping declares under `enrichment` (for example `plot`, `budget`, or `poster_path`) and whose
  values are keyword texts with the source of that field. An unknown key rejects the
  file (`EFX-ING-007`); a value that is not text does too (`EFX-ING-012`); a blank text is dropped with warning
  `EFX-ING-022`. In CSV it is compact JSON in the `enrichment` column, the same as the other objects; an empty cell
  is null. The single-record form does not ask for it.
- **Single user:** the demo is meant for one person at a time; it has no concurrency controls.

## 🧼 Catalog provenance

The catalog in [`data/`](data/README.md#english) went through a quality round in November 2026. About 1,400 plots
were model-generated text, and about 3,700 opened with the movie's encyclopedia-style summary instead of the story.
None was rewritten: every change copied, with code, the text of a verifiable source.

| Origin of `plot` | `enrichment.plot` tag | Movies |
|---|---|---|
| Plot section of English Wikipedia (article found via `imdb_id` → Wikidata → enwiki) | `wikipedia_plot_2026-11-12` · `wikipedia_plot_2026-11-13` | 5,403 |
| TMDB overview | `tmdb_overview` | 1,065 |
| No verifiable source: the previous text stays | `unverified` | 429 |
| Other | `tmdb_metadata_summary` · `tmdb_overview_translated:zh-CN` | 2 |

- The article and revision of each Wikipedia plot are in
  [`data-quality/fuentes/plot-fuentes.tsv`](data-quality/fuentes/plot-fuentes.tsv) (see
  [Credits](#-credits-and-terms-of-use)).
- The round extended the load rules on the plot (`EFX-ING-025`, `026`, and `028`) and added text normalization
  (`EFX-ING-029`). The catalog in `data/` loads with no warnings, and `ShippedCatalogValidationTest` checks it on every
  `./mvnw verify`.
- What was fixed, how it was measured (M0 to M4), and what is still open is in
  [`data-quality/APRENDIZAJES.md`](data-quality/APRENDIZAJES.md) (in Spanish). The diagram
  [`docs/operacion-catalogo.mermaid`](docs/operacion-catalogo.mermaid) shows the cycle: changes in `data/`, staging,
  measurement, publication by alias, rollback, and cleanup.
- **Local catalog.** The catalog in `data/` is loaded into your cluster with the app itself: part `_01` in bulk and the
  rest in append (step 7). The vectors are generated during the load, with TEI.

## ⚙️ Configuration

Everything is configured in `.env` (or with environment variables, which take precedence). The app reads `.env` and
then `.env.local`, if it exists; whatever you put in `.env.local` wins. `.env.example` has the full list:

| Variable | Default | What it controls |
|---|---|---|
| `ELASTICSEARCH_URL` | — (required) | URL of the local cluster, for example `https://localhost:9200`. Without it, the app won't start (`EFX-CFG-001`) |
| `ELASTICSEARCH_API_KEY` | — (required) | The cluster's API key. Without it, the app won't start (`EFX-CFG-002`) |
| `ELASTICSEARCH_CA_CERT` | empty | Absolute path to the PEM of the cluster's CA. Empty means the system CAs. An invalid path or file stops the startup (`EFX-CFG-007`) |
| `ELASTIFLIX_INDEX_ALIAS` | `elastiflix-reloaded` | Catalog alias. Indexes are named `<alias>-<YYYYMMDD-HHMMSS>` |
| `ELASTIFLIX_TEI_URL` | `http://127.0.0.1:8085` | TEI base URL. An invalid URL stops the startup (`EFX-CFG-006`) |
| `ELASTIFLIX_TEI_QUERY_INSTRUCTION` | `Given a web search query, retrieve relevant passages that answer the query` | Task of each query's instruction: the app sends `Instruct: <task>\nQuery:<query>`. Plots get no prefix |
| `ELASTIFLIX_TEI_CONNECT_TIMEOUT` | `5s` | Maximum time to connect to TEI. An invalid value stops the startup (`EFX-CFG-006`) |
| `ELASTIFLIX_TEI_RESPONSE_TIMEOUT` | `30s` | Maximum time for each TEI response. An invalid value stops the startup (`EFX-CFG-006`) |
| `ELASTIFLIX_EMBEDDING_MODEL_LABEL` | `Qwen3-Embedding-0.6B` | Model name shown in the interface |
| `ELASTIFLIX_INGEST_BATCH_SIZE` | `100` | Movies per batch when loading a file |
| `ELASTIFLIX_POSTER_BASE_URL` | `https://image.tmdb.org/t/p/w342` | Prefix of the poster images |
| `SERVER_PORT` | `8080` | The app's port |

`GET /actuator/health` shows the catalog status (alias, current index, and count) and TEI's status (indicator `tei`).

## 🧪 Tests

| Command | What it runs | Needs |
|---|---|---|
| `./mvnw verify` | Unit and architecture (ArchUnit) tests, Checkstyle, and PMD | Nothing else |
| `./mvnw verify -Pit` | The above plus the integration tests and the smoke test | `.env` with the local cluster, and TEI running |
| `./mvnw verify -Pit -Dit.test=RelevanceIT` | Only the [relevance harness](eval/README.md#-relevance-harness): evaluates the 10 configurations against `eval/judgments.jsonl` (`_rank_eval` for full-text and vector; `_msearch` + `RrfFusion` for hybrids, plus the cross-check), with the minimums in `eval/thresholds.json` as the gate | `.env`, TEI running, and the reference catalog |
| `./mvnw verify -Pit -Dit.test=CopySpreadIT -Deval.copies=true` | Measures the 10 configurations separately on every index copy; writes `target/eval/copies.md`, `copies.json`, and `positions.md`. Run it after reloading the catalog; without `-Deval.copies=true` it is skipped | `.env`, TEI running, and the reference catalog; see [Measurement per copy](eval/README.md#measurement-per-copy) |
| `npm test` in `src/test/browser` | Tests of the pages' JavaScript with Playwright | The running app and Node.js; see [its README](src/test/browser/README.md) (in Spanish) |
| `npm run capturas` in `src/test/browser` | Regenerates the 22 screenshots in `docs/capturas/`; validates files without importing them and fills the single-record form without saving it | App with the reference catalog, TEI, and Node.js; see [Capturas](src/test/browser/README.md#capturas) (in Spanish) |

- `./mvnw verify` also loads the 14 parts of `data/` through the validator (`ShippedCatalogValidationTest`): they must
  pass with no errors and no warnings, so a new load rule that warns about `data/` breaks the build.
- Integration tests that **write** use their own `elastiflix-it-<random>` aliases and delete them when they finish;
  they never touch the catalog.
- Tests that **read** the catalog are designed for the 6,899-movie reference catalog used to measure precision.
  With another catalog, the ones that compare counts and positions are skipped and some may fail, because they look
  for specific movies (for example, `597`, Titanic).

## 🩺 Troubleshooting

| Symptom | Likely cause | What to do |
|---|---|---|
| Doesn't start, with `EFX-CFG-001` or `EFX-CFG-002` | `ELASTICSEARCH_URL` or `ELASTICSEARCH_API_KEY` is missing | Check `.env` and start from the repository root |
| Doesn't start, with `EFX-CFG-007` | `ELASTICSEARCH_CA_CERT` points to a file that doesn't exist or is not a valid PEM | Use the absolute path of the CA certificate, or leave it empty if the CA is a system one |
| Header «Disconnected · EFX-ES-001» | Wrong URL, API key, or CA, or Elasticsearch isn't responding | Check `ELASTICSEARCH_URL`, `ELASTICSEARCH_API_KEY`, and `ELASTICSEARCH_CA_CERT`, and repeat the `curl` call from step 4 |
| Header «Connected · the catalog doesn't exist yet» | The alias doesn't exist | Do the first load (step 7) |
| Append rejected with `EFX-IMP-010` | There is no catalog yet | Load in bulk mode first, or save a single record |
| Vector search or loads fail with `EFX-EMB-005` | TEI isn't running or isn't responding | Start the container (step 3) and check `http://127.0.0.1:8085/health` |
| TEI is slow to answer the first time | It is downloading and loading the model | Wait until `/health` answers `200`; follow the progress with `docker compose -f compose.tei.yml logs -f` |
| Doesn't start, with `EFX-CFG-006` | `ELASTIFLIX_TEI_URL` or one of the TEI timeouts is not valid | Fix the value in `.env` or `.env.local` |
| Load rejected with `EFX-IMP-004` | The catalog name is a concrete index, not an alias | Turn it into an alias (step 9) |
| `RelevanceIT` or `VectorSearchIT` fail after reloading the catalog | Reloading builds new HNSW graphs, with a different graph in each index copy; approximate metrics and positions can change | Run `./mvnw verify -Pit -Dit.test=CopySpreadIT -Deval.copies=true`; inspect `target/eval/copies.md`, `copies.json`, and `positions.md`, then recalibrate expectations from that evidence following [Measurement per copy](eval/README.md#measurement-per-copy). Do not lower minimums to hide a regression |
| `Port 8080 was already in use` | Another process uses the port | Use `SERVER_PORT=8090` |
| IntelliJ: `ClassNotFoundException` on startup | Incomplete incremental build after `./mvnw clean` | **Build › Rebuild Project** |
| Commands fail on Windows | `cmd` or PowerShell don't understand `./mvnw`, `set -a`, or `cp` | Use **Git Bash** |

Every app error has an `EFX-<AREA>-<NNN>` code and explains what happened, the likely cause, and what to do.

## 🏗️ Architecture

```mermaid
flowchart LR
  user(["👤 User"]) --> web["🌐 web<br/>Thymeleaf + Spring MVC"]
  web --> search["🔎 search<br/>BM25 · k-NN · RRF · facets"]
  web --> ingest["📥 ingest<br/>validation · import"]
  search --> core["⚙️ core<br/>ES client · catalog · embeddings"]
  ingest --> core
  core --> es[("🗄️ Local Elasticsearch<br/>alias elastiflix-reloaded")]
  core -->|"POST /embed"| tei["🧠 TEI in Docker<br/>Qwen3-Embedding-0.6B"]
```

It is a single Spring Boot application in a single Maven module. `core`, `search`, `ingest`, and `web` are packages
of `com.bigfito.elastiflix`; `ArchitectureTest` (ArchUnit) checks that each one only uses what it should, as the
arrows show. The full diagram, with the numbered search, detail, and load flows, is in
[`docs/arquitectura.mermaid`](docs/arquitectura.mermaid) (in Spanish).

- **Always read through the alias.** A bulk load publishes the new index with a single atomic `_aliases` call
  (`add` to the new one and `remove_index` of the previous one), so there is never a moment without a catalog.
- **Health:** the catalog indicator queries the alias and its count; the `tei` indicator queries TEI's health.
- **RRF in the app:** the hybrid mode gets both lists in one `_msearch` and fuses them in Java; it doesn't depend on a
  paid license.
- **Vectors kept out of responses:** searches exclude `plot_256`, `plot_512`, and `plot_1024` from `_source`.
- **Facets:** in Full-text they come from `terms` aggregations; in Vector and Hybrid they are computed in the app over
  the returned results.

## 📁 Repository layout

```
elastiflix-reloaded-local/
├── 📄 README.md · README.en.md
├── 📄 LICENSE                               MIT: the code only, not the movie data
├── 📦 pom.xml · mvnw · mvnw.cmd · .mvn/     Maven build (single module)
├── 🐳 compose.tei.yml                       TEI with Qwen3-Embedding-0.6B (GPU or CPU) on 127.0.0.1:8085
├── 🔑 .env.example                          variables for the local cluster and TEI (copy it as .env)
├── ☕ src/main/java/com/bigfito/elastiflix/
│   ├── ElastiflixApplication.java          entry point
│   ├── ⚙️  core/                            model · ES client · aliases and indexes · embeddings · errors
│   ├── 🔎 search/                          match / multi_match · knn · rrf · filters · facets
│   ├── 📥 ingest/                          validation · JSON/CSV readers · import
│   └── 🌐 web/                             controllers and 5 Thymeleaf pages in Spanish and English
├── 🖼️  src/main/resources/                  application.yml · templates · static files · ES/EN messages
├── 🧪 src/test/                            java/ (same packages) · resources/ · browser/ (Playwright tests and screenshots)
├── 🎯 eval/                                relevance queries, judgments, minimums, and measurement per copy
├── 🎞️  data/                               full 6,899-movie catalog in 7 parts (.json and .csv)
├── 🧼 data-quality/                       catalog quality round 4: source of each plot, changes, reports
├── 🗄️  elasticsearch/                       index mapping and sample movies (.json and .csv)
├── 🧹 config/                              Checkstyle and PMD rules
├── 📚 docs/                                code conventions · architecture · catalog operation · screenshots
└── 🎨 design/                              mockups and design tokens
```

The source code, its comments, and the logs are written in Spanish; identifiers are in English.

## 🧰 Stack

| | Component | Version |
|---|---|---|
| ☕ | Java (LTS) | 25 |
| 🍃 | Spring Boot | 4.2.0 |
| 📦 | Maven (Maven Wrapper) | 3.10.2 |
| 🖼️ | Thymeleaf | 3.1.7 |
| 🔍 | Elasticsearch Java client | 9.5.6 (managed by Spring Boot) |
| 🧩 | Jackson 3 (`Jackson3JsonpMapper`) | 3.1.8 |
| 🧠 | Qwen3-Embedding-0.6B, served by Text Embeddings Inference (TEI) | TEI 1.10.1 in Docker |
| 🧹 | Checkstyle · PMD · ArchUnit (`archunit-junit6`) | 14.5.0 · 7.30.0 · 1.5.1 |

No Spring Data Elasticsearch and no Lombok: the app uses the Elasticsearch Java client directly to control the `knn`
retriever, the hybrid `_msearch`, and the aliases. RRF is computed in Java, and TEI is called over HTTP.

## ✅ Code quality

`./mvnw verify` fails on the first violation:

| Tool | Checks |
|---|---|
| Checkstyle 14.5.0 | Method size and complexity, naming, Javadoc, empty `catch` blocks, `System.out`, field injection, literal secrets |
| PMD 7.30.0 | Cognitive complexity, god classes, generic exceptions, unused code |
| ArchUnit 1.5.1 | Dependencies between the `core`, `search`, `ingest`, and `web` packages; Spring MVC and Servlet only in `web`; the web layer doesn't use the Elasticsearch client |

The style and design rules (Java 25 used with restraint, SOLID, short methods, errors with `EFX-*` codes, SLF4J
logging, Javadoc) are in [`docs/convenciones-java.md`](docs/convenciones-java.md) (in Spanish).

**Security.** The demo has no authentication and no CSRF protection: this is intentional, since there is no session
to protect and one person uses it at a time. Secrets go only in `.env` or `.env.local`, on your machine; never in
the code, the YAML, the tests, or the logs.

## 📸 Screenshots

Full pages of the current app, connected to the local 6,899-movie catalog, in Spanish and English (1440 px window).
Regenerate them with `npm run capturas` in `src/test/browser`; see [its README](src/test/browser/README.md) (in Spanish).

| Page | Español | English |
|---|---|---|
| Home `GET /` | ![Home (ES)](docs/capturas/inicio.png) | ![Home](docs/capturas/inicio-en.png) |
| Results · Full-text | ![Results · Full-text (ES)](docs/capturas/resultados-fulltext.png) | ![Results · Full-text](docs/capturas/resultados-fulltext-en.png) |
| Results · Vector | ![Results · Vector (ES)](docs/capturas/resultados-vectorial.png) | ![Results · Vector](docs/capturas/resultados-vectorial-en.png) |
| Results · Hybrid | ![Results · Hybrid (ES)](docs/capturas/resultados-hibrida.png) | ![Results · Hybrid](docs/capturas/resultados-hibrida-en.png) |
| Movie detail `GET /pelicula/{id}` | ![Movie detail (ES)](docs/capturas/detalle.png) | ![Movie detail](docs/capturas/detalle-en.png) |
| Detail without a search (`EFX-SRCH-012`) | ![Detail without a search (ES)](docs/capturas/detalle-sin-busqueda.png) | ![Detail without a search](docs/capturas/detalle-sin-busqueda-en.png) |
| Load data · Single record | ![Load data · Single record (ES)](docs/capturas/cargar-registro.png) | ![Load data · Single record](docs/capturas/cargar-registro-en.png) |
| Load data · Valid CSV, ready to import | ![Load data · Valid CSV (ES)](docs/capturas/cargar-csv-valido.png) | ![Load data · Valid CSV](docs/capturas/cargar-csv-valido-en.png) |
| Load data · CSV that doesn't match the mapping | ![Load data · Invalid CSV (ES)](docs/capturas/cargar-csv-invalido.png) | ![Load data · Invalid CSV](docs/capturas/cargar-csv-invalido-en.png) |
| About `GET /acerca` | ![About (ES)](docs/capturas/acerca.png) | ![About](docs/capturas/acerca-en.png) |
| Unknown route | ![Unknown route (ES)](docs/capturas/no-encontrada.png) | ![Unknown route](docs/capturas/no-encontrada-en.png) |

## 📖 Documentation

| Document | Purpose |
|---|---|
| 🏗️ [`docs/arquitectura.mermaid`](docs/arquitectura.mermaid) | Architecture and the numbered search, detail, and load flows (in Spanish) |
| 🔁 [`docs/operacion-catalogo.mermaid`](docs/operacion-catalogo.mermaid) | Catalog operation: quality round, staging, measurement, publication by alias, and rollback (in Spanish) |
| 📐 [`docs/convenciones-java.md`](docs/convenciones-java.md) | How the code is written and what the build checks (in Spanish) |
| 🗄️ [`elasticsearch/elastiflix-reloaded-mapping.json`](elasticsearch/elastiflix-reloaded-mapping.json) | Index mapping: 34 fields, strict (`dynamic: strict`), `english` analyzer on `plot` and `overview` |
| 🎯 [`eval/README.md`](eval/README.md#-relevance-harness) | Relevance harness: queries, rating scale, metrics, and how to run it |
| 🎞️ [`data/README.md`](data/README.md#english) | The full catalog in 7 parts: how to load it and its format |
| 🧼 [`data-quality/APRENDIZAJES.md`](data-quality/APRENDIZAJES.md) | Catalog quality round 4 (November 2026): what was fixed, from which sources, and what is still open (in Spanish) |
| 📜 [`data-quality/fuentes/plot-fuentes.tsv`](data-quality/fuentes/plot-fuentes.tsv) | Wikipedia article and revision of each plot |
| 🎬 [`elasticsearch/fixtures/`](elasticsearch/fixtures/) | Four sample movies in `.json` and `.csv`, and a query vector |
| 🎨 [`design/README.md`](design/README.md) | Page mockups and design tokens (in Spanish) |
| 🧪 [`src/test/browser/README.md`](src/test/browser/README.md) | Browser tests (in Spanish) |
| 📸 [`docs/capturas/`](docs/capturas/) | Page screenshots |
| ⚖️ [`LICENSE`](LICENSE) | MIT license for the code. It does not cover the TMDB or Wikipedia data |

**Elasticsearch references:**
[match](https://www.elastic.co/docs/reference/query-languages/query-dsl/query-dsl-match-query) ·
[multi_match](https://www.elastic.co/docs/reference/query-languages/query-dsl/query-dsl-multi-match-query) ·
[kNN retriever](https://www.elastic.co/docs/reference/elasticsearch/rest-apis/retrievers/knn-retriever) ·
[_msearch](https://www.elastic.co/docs/api/doc/elasticsearch/operation/operation-msearch) ·
[RRF](https://www.elastic.co/docs/reference/elasticsearch/rest-apis/retrievers/rrf-retriever) ·
[dense_vector](https://www.elastic.co/docs/reference/elasticsearch/mapping-reference/dense-vector) ·
[alias](https://www.elastic.co/docs/manage-data/data-store/aliases)

## 🙏 Credits and terms of use

**Academic and demonstration purposes.** Elastiflix-Movies Java is an academic project that demonstrates full-text,
vector, and hybrid search techniques. It is not a commercial product: it is not sold, it shows no advertising, and in
no way does it intend to make a commercial profit from itself or from the information it uses.

**License.** The code is published under the [MIT License](LICENSE). MIT covers the code only, not the movie data,
which keeps the license of its sources (TMDB under its terms of use; Wikipedia under CC BY-SA 4.0).

**Information credits.** Credit for the movie information goes to:

- **[TMDB](https://www.themoviedb.org/)** (The Movie Database): movie data and posters.
  *This product uses the TMDB API but is not endorsed or certified by TMDB.* The attribution also appears in the footer of
  every page and in «About the demo» › «Credits and terms of use», which also carries the academic-purpose notice.
- **[English Wikipedia](https://en.wikipedia.org/)**: synopses of the movies whose `enrichment.plot` tag is
  `wikipedia_plot_YYYY-MM-DD`. They are excerpts of the plot section, at most 3,000 characters, with whitespace
  normalized; the article and revision of each one are in
  [`data-quality/fuentes/plot-fuentes.tsv`](data-quality/fuentes/plot-fuentes.tsv) (each revision opens at
  `https://en.wikipedia.org/w/index.php?oldid=<revid>`). The other synopses are the TMDB overview (`tmdb_overview`)
  or of unverified origin (`unverified`); see [Catalog provenance](#-catalog-provenance). Wikipedia content is
  published under the
  [Creative Commons Attribution-ShareAlike 4.0](https://creativecommons.org/licenses/by-sa/4.0/) license.

Names, trademarks, posters, and texts belong to their respective owners. This project is not affiliated with or
endorsed by TMDB or Wikipedia.

---

<div align="center">

Made with ☕ and 🍿

</div>
