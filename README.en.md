<div align="center">

# 🎬 Elastiflix-Movies Java

*(repo: elastiflix-reloaded-local, the local variant of elastiflix-reloaded)*

**Search movies by keywords, by meaning, or by both, and compare how each mode responds.**

A web demo of **full-text (BM25)**, **vector (k-NN)**, and **hybrid (RRF)** search with a complete local **Docker
Compose** stack: 3-node **Elasticsearch 9.5.7**, **Kibana**, **Text Embeddings Inference (TEI)** with
**Qwen3-Embedding-0.6B**, and the app in Spanish and English.

![Java](https://img.shields.io/badge/Java-25_LTS-FFCDB2?style=for-the-badge&logo=openjdk&logoColor=2E2A3B&labelColor=FBF7F1)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.2.0-BDE8D7?style=for-the-badge&logo=springboot&logoColor=1E7A5C&labelColor=FBF7F1)
![Maven](https://img.shields.io/badge/Maven-3.10.2-FBE7A1?style=for-the-badge&logo=apachemaven&logoColor=A9502A&labelColor=FBF7F1)
![Elasticsearch](https://img.shields.io/badge/Elasticsearch-9.5.7_·_3_nodes-BFE0F6?style=for-the-badge&logo=elasticsearch&logoColor=1F6FA8&labelColor=FBF7F1)
![TEI](https://img.shields.io/badge/TEI_1.10.1-Qwen3--Embedding--0.6B-F6D6E8?style=for-the-badge&logo=huggingface&logoColor=A33A73&labelColor=FBF7F1)
![Docker Compose](https://img.shields.io/badge/Docker_Compose-unified-D6E6F9?style=for-the-badge&logo=docker&logoColor=1D63ED&labelColor=FBF7F1)
![Thymeleaf](https://img.shields.io/badge/Thymeleaf-3.1.7-CDBDF6?style=for-the-badge&logo=thymeleaf&logoColor=6A50C8&labelColor=FBF7F1)

[Español](README.md) · **English**

</div>

---

## 🗂️ Elastiflix family

**elastiflix-reloaded** is the current Elastiflix demo. This repository, **elastiflix-reloaded-local**, is its local
variant: it runs only on your machine, where a single `compose.yml` brings up the 3-node Elasticsearch 9.5.7 cluster,
Kibana, TEI with Qwen3, and the app itself.

- **[elastiflix-reloaded](https://github.com/bigfito/elastiflix-reloaded)**: the current demo (Java 25, Spring Boot,
  cloud-managed Elasticsearch; full-text, k-NN and hybrid RRF search, with built-in data loading).
- [elastiflix-java](https://github.com/bigfito/elastiflix-java): previous version, which compares six search modes
  (ELSER, E5, reranking).
- [elastiflix-loader-java](https://github.com/bigfito/elastiflix-loader-java): bulk loader for the
  `elastiflix-movies` index that `elastiflix-java` uses.
- Inspired by Elastic's original demo [elastic/Elastiflix](https://github.com/elastic/Elastiflix) (forked at
  [bigfito/elastiflix](https://github.com/bigfito/elastiflix)).

## 🎯 Goal

Elastiflix-Movies Java is an academic demo that puts the three ways of searching in Elasticsearch side by side:

- $\color{#1F6FA8}{\textsf{Full-text}}$ **(BM25):** finds the movies whose title or plot contains your words.
- $\color{#6A50C8}{\textsf{Vector}}$ **(k-NN):** finds the movies whose plot *means* something similar to what you
  describe, even if it shares no words with it.
- $\color{#A8336B}{\textsf{Hybrid}}$ **(RRF):** combines both lists into one.

Every result shows where its score comes from, so you can see why a movie ranks first in one mode and lower in
another. The app also lets you **load and validate** movies (one at a time or from `.json` and `.csv` files) and
generates the vector of each plot with Qwen3-Embedding-0.6B, served by TEI.

> [!NOTE]
> **A project for academic and demonstration purposes only.** It does not seek or intend any commercial profit. The
> movie information belongs to its sources, [TMDB](https://www.themoviedb.org/) and [Wikipedia](https://en.wikipedia.org/); see
> [Credits and terms of use](#-credits-and-terms-of-use).

## ⚡ In 30 seconds

For readers who already know Docker and Elasticsearch. You need Docker Compose 2.20 or later, ~14 GiB of free RAM,
and preferably an NVIDIA GPU (see [Requirements](#1-requirements)).

```bash
git clone https://github.com/bigfito/elastiflix-reloaded-local.git && cd elastiflix-reloaded-local
cp .env.example .env    # change the 2 passwords and the 3 Kibana keys; without a GPU: COMPOSE_PROFILES=cpu
docker compose -f compose.yml -f compose.bootstrap.yml up -d --wait    # first time only
docker compose ps       # es01–es03, kibana, tei (or tei-cpu), and app healthy
```

Open http://localhost:8080/?lang=en › **Load data** › **Import .json** › **bulk** mode ›
`elasticsearch/fixtures/movies-sample.json` and search. Later starts are `docker compose up -d --wait`. The full
step-by-step guide is in [Getting started](#-getting-started-end-to-end).

> [!TIP]
> A new term (HNSW, RRF, nDCG@10, bind mount…)? It is explained in the [Glossary](#-glossary).

## 📚 Contents

- [🗂️ Elastiflix family](#️-elastiflix-family)
- [🎯 Goal](#-goal)
- [⚡ In 30 seconds](#-in-30-seconds)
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
- [🧠 Glossary](#-glossary)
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

<details>
<summary>📸 See the «About the demo» page (full-page screenshot)</summary>

<img src="docs/capturas/acerca-en.png" alt="«About the demo» page: how each search mode works, data loading, the catalog fields, and the credits" width="720">

</details>

---

## 🚀 Getting started, end to end

When you finish these steps, the full stack will be running on your machine (3-node Elasticsearch, Kibana, TEI, and the
app at http://localhost:8080), you will have created your catalog, and you will have run a search in each mode.

### 1. Requirements

| You need | For |
|---|---|
| 🐳 **Docker** with **Compose 2.20 or later** and free RAM: **~14 GiB** with the `gpu` profile, **~16 GiB** with the `cpu` profile | Running the full stack: `3 × 3 GiB` for Elasticsearch + `2 GiB` for Kibana + TEI (`~1.7 GiB` on GPU, `~4 GiB` on CPU) + `1 GiB` for the app. Compose 2.20 is the minimum because `compose.yml` uses `depends_on.required`. On Linux or inside the Docker Desktop / WSL2 VM, `vm.max_map_count` must be `≥ 262144` (on native Linux: `sudo sysctl -w vm.max_map_count=262144`) |
| 🎮 **NVIDIA GPU** *(recommended)* | Running TEI with `Qwen3-Embedding-0.6B` (`COMPOSE_PROFILES=gpu`). Requires NVIDIA Container Toolkit and a driver with CUDA 12.2 or later. The `tei` service image, `89-1.10.1`, is built for Ada Lovelace GPUs (RTX 40xx, L4); for another GPU, change the tag in `compose.yml`: `86-1.10.1` (RTX 30xx, A10), `1.10.1` (A100), `turing-1.10.1` (RTX 20xx, T4; experimental), `hopper-1.10.1` (H100), or `120-1.10.1` (RTX 50xx; experimental). Without a compatible GPU, use the `cpu` variant (step 4), which works for searching and trying the sample catalog |
| 🐙 **Git** | Cloning the repository. On **Windows**, use **Git Bash** for every command in this guide (prepend `MSYS_NO_PATHCONV=1` to `docker` commands if passing `/…` container paths) |
| 🌐 **A browser** | Using the app (`http://localhost:8080`) and Kibana (`http://127.0.0.1:5602`) |
| ☕ **JDK 25** *(tests and development only)* | You **don't** need it to run the app (the `Dockerfile` builds it inside Docker); you do need it for `./mvnw verify`, `-Pit`, or running from an IDE. Maven is not needed: `./mvnw` is included |
| 🟢 **Node.js 22 or later** *(optional)* | For Playwright browser tests and screenshot regeneration |

### 2. Clone the repository and configure `.env`

```bash
git clone https://github.com/bigfito/elastiflix-reloaded-local.git
cd elastiflix-reloaded-local
cp .env.example .env
```

Open `.env` and **replace the five placeholders** in the «Clúster propio» (self-hosted cluster) section before the
first start. In `.env.example` they have these values (the file's comments and placeholders are in Spanish):

```dotenv
ELASTIC_PASSWORD=cambia-esta-contrasena
KIBANA_PASSWORD=cambia-esta-contrasena
KIBANA_SECURITY_ENCRYPTION_KEY=cambia-esta-clave-de-cifrado-de-kibana-01
KIBANA_SAVED_OBJECTS_ENCRYPTION_KEY=cambia-esta-clave-de-cifrado-de-kibana-02
KIBANA_REPORTING_ENCRYPTION_KEY=cambia-esta-clave-de-cifrado-de-kibana-03
```

- **Passwords:** **6 characters or more**, with no double quotes (`"`), colons (`:`), or backslashes (`\`), which
  `es-apikey` rejects, and no `$`, which Docker Compose reads as the start of a variable.
  `ELASTIC_PASSWORD` is persisted in `elasticsearch/data/` on the first start: do not change it in `.env` afterwards.
- **Kibana keys:** three distinct random strings of **32 characters or more** (for instance,
  `openssl rand -hex 32`).
- **App connection:** with the `compose.yml` cluster, leave `ELASTICSEARCH_URL`, `ELASTICSEARCH_API_KEY`, and
  `ELASTICSEARCH_CA_CERT` **commented out** at the top of `.env`. Never leave them uncommented and empty: an empty
  value shadows the one in `.cluster/elasticsearch.env` (see [Configuration](#️-configuration)). The only exception is
  pointing to another cluster (step 9), where an empty `ELASTICSEARCH_CA_CERT=` is intended.
- `.env`, `.env.local`, `.cluster/`, and the contents of `elasticsearch/data/` (except `.gitkeep`) are in `.gitignore`
  and `.dockerignore`: they are never committed or copied into the Docker image.

> [!IMPORTANT]
> Run every command **from the repository root**: both Docker Compose and the app read `.env` and
> `.cluster/elasticsearch.env` from that folder.

### 3. First start and stack check

> [!IMPORTANT]
> **Without a compatible NVIDIA GPU, do step 4 first** (set `COMPOSE_PROFILES=cpu` in `.env`) and come back here. If
> you start with the `gpu` profile and no compatible GPU, the `tei` service does not start and `--wait` fails.

The **first time** (once when `elasticsearch/data/` is empty), include `compose.bootstrap.yml` so the three nodes form
the initial cluster:

```bash
docker compose -f compose.yml -f compose.bootstrap.yml up -d --wait
```

This first `up` also **builds the `app` image**: the `Dockerfile` compiles the app with Maven inside Docker and
downloads its dependencies, so it takes a few minutes longer than later starts. Compose starts each service once the
services it depends on (`depends_on`) are ready:

```mermaid
flowchart LR
  setup["setup<br/>data folders · CA · certificates"] --> es["es01 → es02 → es03"]
  es -->|"es01 healthy"| apikey["es-apikey<br/>kibana_system · API key"]
  es -->|"all 3 healthy"| kibana["kibana"]
  apikey --> kibana
  apikey --> app["app"]
  tei["tei / tei-cpu<br/>no dependencies: starts in parallel"] -->|"healthy"| app
```

1. `setup` prepares the data subfolders under `elasticsearch/data/` (`es01`–`es03` and `kibana`, owned by `1000:0`),
   creates the private CA (`ca/ca.crt`) and the TLS certificates for `es01`–`es03` in `.cluster/certs/` (if missing),
   and exits (`Exited (0)`).
2. `es01`, `es02`, and `es03` start Elasticsearch 9.5.7 with a `basic` license, TLS, and their data mounted under
   `elasticsearch/data/es01`–`es03`; only `es01` publishes a host port (`127.0.0.1:9201`).
3. `es-apikey` waits for `es01` to be healthy, sets the `kibana_system` password, creates the `elastiflix-reloaded-app`
   API key with least privilege on `elastiflix-*`, writes `.cluster/elasticsearch.env`, and exits (`Exited (0)`).
4. `tei` (or `tei-cpu` with the `cpu` profile) depends on nothing: it starts in parallel from the beginning, downloads
   `Qwen/Qwen3-Embedding-0.6B` from Hugging Face into the `elastiflix-local_tei-models` volume (takes a few minutes the
   first time; if the volume already existed from another project, Compose prints an expected warning), and listens on
   `127.0.0.1:8085`.
5. `kibana` (`127.0.0.1:5602`, with its data in `elasticsearch/data/kibana`) and `app` (`127.0.0.1:8080`) become
   `healthy`, and `--wait` exits with `0`. While images or the model download, you can follow progress in another
   terminal with `docker compose logs -f`.

Check that every service is ready:

```bash
docker compose ps
```

`es01`–`es03`, `kibana`, `tei` (or `tei-cpu`), and `app` must show `healthy`. Verify the host endpoints too:

```bash
# Elasticsearch 9.5.7 using the CA and API key written to .cluster/elasticsearch.env
(set -a; . ./.cluster/elasticsearch.env; set +a; \
  curl -sS --ssl-no-revoke --cacert "$ELASTICSEARCH_CA_CERT" \
    -H "Authorization: ApiKey $ELASTICSEARCH_API_KEY" "$ELASTICSEARCH_URL")

# Kibana (200) and TEI (200)
curl -sS -o /dev/null -w '%{http_code}\n' http://127.0.0.1:5602/login
curl -sS -o /dev/null -w '%{http_code}\n' http://127.0.0.1:8085/health
```

The first `curl` returns the cluster name (`elastiflix-reloaded`) and version `9.5.7`; the other two print `200`. On
Windows (Git Bash), `--ssl-no-revoke` avoids Schannel error 60 when it cannot check revocation for a private CA (the CA
signature is still validated); on Linux or macOS, drop that flag if your `curl` does not recognize it. At
http://127.0.0.1:5602 you can sign in to Kibana as `elastic` with the `ELASTIC_PASSWORD` from your `.env`.

### 4. No-GPU variant (CPU)

If your machine has no compatible NVIDIA GPU (see [Requirements](#1-requirements)), do this step **before the first
start in step 3**. In `.env`, change this line:

```dotenv
COMPOSE_PROFILES=cpu
```

With that, every `docker compose` command in this guide uses the CPU variant with no other change. You can also pass
it on the command line, but then you must **repeat it in every** `docker compose` command (`up`, `ps`, `logs`,
`down`…), because a command without it reads the value from `.env` again:

```bash
# Only if you did not change it in .env: first start and later starts without a GPU
COMPOSE_PROFILES=cpu docker compose -f compose.yml -f compose.bootstrap.yml up -d --wait
COMPOSE_PROFILES=cpu docker compose up -d --wait
```

The `cpu` profile starts `tei-cpu` on the same `127.0.0.1:8085` port with network alias `tei` (so `app` still calls
`http://tei:80`), tuned with `--max-batch-tokens 2048` so warm-up finishes in ~30 s under ~4 GiB of RAM. Do not enable
`gpu` and `cpu` at once: they publish the same port. Run `docker compose down` before switching profiles.

> [!NOTE]
> **CPU scope.** `tei-cpu` works for searching in all three modes and for loading the 4-movie sample file in step 6,
> **not for loading the full 6,899-movie catalog**: on CPU a batch of 32 plots takes ~146 s, exceeding the app's 30 s
> TEI timeout (`ELASTIFLIX_TEI_RESPONSE_TIMEOUT`, error `EFX-EMB-005`).

### 5. Open the app

Open http://localhost:8080 in your browser. With a newly created cluster, the header reads **«Conectado · el catálogo
todavía no existe»** («Connected · the catalog doesn't exist yet» in English): the `app` container is already
authenticated against `https://es01:9200` with the CA and API key in `.cluster/`, and there are no movies yet.

### 6. Create the catalog with the first load

The catalog is the `elastiflix-reloaded` alias (configurable), which points to an
`elastiflix-reloaded-<YYYYMMDD-HHMMSS>` index. **The first load creates it**, with the repository's mapping. The
mapping is strict (`"dynamic": "strict"`): Elasticsearch rejects a document with a field it does not declare, and
the load validation already rejects that file before writing (`EFX-ING-007`).

1. Go to **Load data** (http://localhost:8080/cargar?lang=en) and open the **Import .json** tab.
2. The «Load mode» card already has **bulk** selected; append is disabled while there is no catalog.
3. Pick `elasticsearch/fixtures/movies-sample.json`: four real movies (Titanic, Inception, WALL·E, and The
   Equalizer 2).
4. Click **Validate file**. When validation finishes, click **Replace the catalog with 4 records**.
5. When step 5, «Publication», shows «done», reload the page: the footer shows the new index and **4 movies**.

<details>
<summary>📸 See what a validated file ready to import looks like (screenshot with a <code>.csv</code>)</summary>

<img src="docs/capturas/cargar-csv-valido-en.png" alt="Load data: a CSV file validated against the mapping, with the load mode and the import button" width="720">

</details>

To get the **full 6,899-movie catalog** (with a GPU), use the files in [`data/`](data/README.md#english): load
`elastiflix-reloaded_01.json` in **bulk** and then `_02` to `_07` in **append** (or the same ones in `.csv`). Each part
is 5 MB or less and also works on its own, in bulk, as a smaller catalog of about 985 movies; with a GPU all 7 parts
take about three minutes in total on Windows bind-mounted folders (~193 s measured). You can also create the catalog
by saving a movie in **Single record** (`id`, `title`, and `plot` are required). To load your own catalog, see
[Loading data](#-loading-data); «About the demo» › «The catalog» lists every field and whether it is required.

### 7. Search

On **Home**, with the 4-movie sample catalog, try:

<img src="docs/capturas/inicio-en.png" alt="Home page: search box, mode selector (full-text, vector, hybrid) with its settings, and query suggestions" width="720">

| Mode | Type | What to expect |
|---|---|---|
| $\color{#1F6FA8}{\textsf{Full-text}}$ | `titanic` | A keyword match on the title |
| $\color{#6A50C8}{\textsf{Vector}}$ | `a luxury liner hits an iceberg on its maiden voyage` | Titanic first on all three vector fields, even though no word matches the title |
| $\color{#A8336B}{\textsf{Hybrid}}$ | `dreams within dreams` | Inception first. No title in the sample contains those words, so the BM25 list is empty: every card shows BM25 «outside its top 100», and k-NN alone decides the order |

The hybrid case is instructive: it shows how RRF behaves when one of the two lists is empty. Each movie only adds
`1 / (60 + position in k-NN)`, so the fused list repeats the vector order. With a query that does match a title (for
example `titanic`), both lists contribute points.

Click a movie title to open its detail page, and switch to **ES** in the header to see the Spanish interface. With only
four movies, any vector search returns all four in some order: what matters is the order and the scores.

> [!NOTE]
> **With the full 6,899-movie catalog** the result changes. This measurement is for the Spanish version of the liner
> query (`un barco de lujo choca con un iceberg en su viaje inaugural`): it ranks *Titanic II* first, and *Titanic*
> lands at position 81–85 with `plot_256`, 47–48 with `plot_512`, and 38 with `plot_1024` (the range covers what was
> observed on the two index copies; evidence in
> [`VectorSearchIT`](src/test/java/com/bigfito/elastiflix/search/strategy/VectorSearchIT.java)). The **Home**
> suggestions show, next to each query, the measured position of its movie on each field. For example, «a romance
> aboard the ocean liner that sinks in the North Atlantic in 1912» ranks *Titanic* 2nd with `plot_256` and 1st with
> `plot_512` and `plot_1024`.

### 8. Daily use and running from an IDE

Cluster (`es01`–`es03`) and Kibana data live in **`elasticsearch/data/`** (gitignored except `.gitkeep`), while the TEI
model cache stays in the **`elastiflix-local_tei-models`** named volume.

- **Later starts** (without `compose.bootstrap.yml`, since the cluster is already formed in `elasticsearch/data/`):
  ```bash
  docker compose up -d --wait
  ```
- **Stop without deleting the catalog:**
  ```bash
  docker compose down
  ```
  **Do not pass `-v`.** Cluster and Kibana data live in `elasticsearch/data/` and `down -v` does not touch them, but
  it would try to remove the model volume (`elastiflix-local_tei-models`) and force a fresh download.
- **Backup:** with the stack stopped (`docker compose down`), simply copy `elasticsearch/data/` and `.cluster/` to a
  safe location.
- **Reset from scratch:** stop the stack, delete the four data subfolders (keeping `.gitkeep`), and run the first start
  again with `compose.bootstrap.yml`:
  ```bash
  docker compose down
  rm -rf elasticsearch/data/es01 elasticsearch/data/es02 elasticsearch/data/es03 elasticsearch/data/kibana
  docker compose -f compose.yml -f compose.bootstrap.yml up -d --wait
  ```
  If you keep `.cluster/`, `setup` reuses the existing CA and node certificates, and `es-apikey` detects that the old
  API key in `.cluster/elasticsearch.env` no longer authenticates against the fresh cluster and creates a new one
  automatically. If you also delete `.cluster/`, both the CA and the API key are regenerated.
- **On native Linux, if your user is not UID 1000:** the files under `elasticsearch/data/` belong to `1000:0` (the
  Elasticsearch and Kibana user inside the containers), and your user cannot read all of them or delete them. Back up
  with `sudo cp -a elasticsearch/data <destination>` (keeps owners and permissions) and reset with
  `sudo rm -rf elasticsearch/data/es01 elasticsearch/data/es02 elasticsearch/data/es03 elasticsearch/data/kibana`
  (leaving `.gitkeep` alone). Check your UID with `id -u`.
- **Performance on Windows:** on Docker Desktop (WSL2), keeping data in a Windows disk folder is slower on writes than
  a Docker volume: loading all 7 parts of the catalog with a GPU took **~193 s** on `elasticsearch/data/` versus
  **~141 s** on named volumes (~37% slower), and a subsequent start with the catalog loaded took **~77 s**. As an
  **optional** step (at your discretion), you can exclude the repository's `elasticsearch\data` folder from real-time
  antivirus scanning to lower I/O latency during indexing.
- **After restarting Docker or your machine:** no service restarts automatically (so the stack doesn't reserve ~14 GiB
  in the background or hide an OOM kill); run `docker compose up -d --wait` again.
- **Rebuild the app after editing code:** `docker compose up -d --build --wait app`.
- **Run the app from an IDE or Maven against the stack** (requires JDK 25): the `app` container already uses port
  `8080`. Stop it with `docker compose stop app`—or pick another port with `SERVER_PORT=8090 ./mvnw spring-boot:run`—and
  launch `com.bigfito.elastiflix.ElastiflixApplication` (or `./mvnw spring-boot:run`) with the repository root as the
  working directory. The app automatically reads `.cluster/elasticsearch.env` (`https://localhost:9201`, the API key,
  and `.cluster/certs/ca/ca.crt`) and reaches TEI at `http://127.0.0.1:8085`.

### 9. Optional: point to another cluster

If you already run another Elasticsearch 9.x and want the app to use that cluster instead of `compose.yml`, uncomment
these three variables in `.env` (or put them in `.env.local`, which takes precedence over `.env` and
`.cluster/elasticsearch.env`).

> [!IMPORTANT]
> This only affects the app running **outside Docker**: from an IDE or with `./mvnw` (step 8), and the `-Pit` tests.
> The `app` container never reads `.env` or `.env.local` and always uses the `compose.yml` cluster. Stop it with
> `docker compose stop app` so it neither holds port `8080` nor gets mixed up with the app that points to the other
> cluster.

```dotenv
ELASTICSEARCH_URL=https://<host>:<port>
ELASTICSEARCH_API_KEY=<encoded-value-of-the-api-key>
ELASTICSEARCH_CA_CERT=<absolute-path-to-the-ca-pem>
```

- **CA:** set the path to that cluster's CA PEM file. If its CA is already trusted by the JVM (for example, a public
  certificate), leave the line **uncommented and empty**, `ELASTICSEARCH_CA_CERT=`. Here the empty value is intended
  (the exception to the warning in step 2): it shadows the CA in `.cluster/elasticsearch.env`, which belongs to the
  `compose.yml` cluster and is not valid for another cluster. On Windows, wrap paths with spaces or backslashes in
  single quotes (`'E:\my certificates\ca.crt'`).
- **API key:** create it on that cluster with the least privileges the app uses, just like `docker/es-apikey.sh` does
  on the self-hosted cluster. For example, from **Kibana › Dev Tools**:

```
POST /_security/api_key
{
  "name": "elastiflix-reloaded-app",
  "role_descriptors": {
    "elastiflix-reloaded-app": {
      "cluster": ["monitor", "cancel_task"],
      "indices": [
        {
          "names": ["elastiflix-*"],
          "privileges": ["create_index", "delete_index", "read", "write", "view_index_metadata", "manage"]
        }
      ]
    }
  }
}
```

The response has several fields (`id`, `name`, `api_key`, `encoded`). Copy the **`encoded`** value into
`ELASTICSEARCH_API_KEY`: it is the one the app sends in the `Authorization: ApiKey …` header. You can also create it in
**Stack Management › API keys** with the same `role_descriptors`.

If that external cluster already had a **concrete index** named `elastiflix-reloaded` (not an alias), convert it before
loading data with this one-off command, which reindexes it to `elastiflix-reloaded-<YYYYMMDD-HHMMSS>` with the strict
mapping and swaps the concrete index for the alias in one atomic call:

```bash
./mvnw spring-boot:run "-Dspring-boot.run.arguments=--elastiflix.bootstrap.enabled=true --spring.main.web-application-type=none"
```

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
| `plot_256` | 11 of 40 (28%) | 24 | 29 | 0.484–0.485 | 0.447 |
| `plot_512` | 15–16 of 40 (38–40%) | 27–28 | 29–30 | 0.546–0.571 | 0.501–0.524 |
| `plot_1024` | 14 of 40 (35%) | 27 | 32 | 0.528 | 0.507 |

> Measured on 4 Dec 2026 with Qwen3-Embedding-0.6B on the 3-node `compose.yml` cluster (Elasticsearch 9.5.7) and the
> current `elastiflix-reloaded-20261204-202843` index. Each index copy (`es01` and `es02`) has its own HNSW graph: when
> they differ after rounding to three decimals—or across the four `RelevanceIT` runs for the counts—the lower–upper
> range is shown. Here 512 dimensions leads in MRR on both copies (`0.546–0.571` vs. `0.528` at 1024) and lands at
> `0.501–0.524` in nDCG vs. `0.507` at 1024. 763 (query, movie) pairs in some top 10 across the 10 configurations have
> no judgment yet and count as not relevant, so Qwen3 may be somewhat under-measured. Even so, on this harness it is
> clearly below the previous model (see
> [eval/README.md](eval/README.md#current-measurement--qwen3-embedding-06b)). It is not a controlled comparison: that
> measurement used another model, on another cluster, on another date.

Queries are sent to TEI with the instruction
`Instruct: Given a web search query, retrieve relevant passages that answer the query\nQuery:` before the text
(`\n` is a line break, and there is no space after `Query:`); plots are sent as they are, with no prefix. The app calls
TEI's `POST /embed` in batches of 32.

<details>
<summary>📸 See a vector results page</summary>

<img src="docs/capturas/resultados-vectorial-en.png" alt="Vector search results: each card shows the k-NN similarity, with the filters on one side" width="720">

</details>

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
`Σ 1 / (60 + position)`. The fused list is cut at `k`. If a movie is missing from one of the two lists, the card says
so with «outside its top `k`», and that list adds nothing to it.

<details>
<summary>📸 See a hybrid results page</summary>

<img src="docs/capturas/resultados-hibrida-en.png" alt="Hybrid search results: each card shows the BM25 score, the k-NN similarity, its position in each list, and the RRF score" width="720">

</details>

### 📏 Which mode to use, according to the harness

nDCG@10 from the [relevance harness](eval/README.md#-relevance-harness): 40 queries with graded judgments, where 1
means the best movies ended up at the top.

| Configuration | Total | es · plot | en · plot | es · title | en · title |
|---|---|---|---|---|---|
| `knn_plot_512` | **0.501–0.524** | **0.450–0.511** | 0.647 | 0.038 | 0.680 |
| `knn_plot_1024` | **0.507** | **0.491** | 0.625 | **0.079** | 0.629 |
| `rrf_title_knn256` (default) | 0.306 | 0.257 | 0.265 | 0.015 | 0.867 |
| `rrf_plot_knn1024` | 0.481–0.482 | 0.345 | **0.685–0.687** | 0.034 | 0.726 |
| `bm25_title` | 0.115–0.116 | 0.000 | 0.002 | 0.000 | **0.914–0.921** |

Bold marks the best value of each column among these rows. A range (`0.450–0.511`) is the difference between the two
index copies; when one row's range contains another row's best value, both are bold because the difference fits within
that variation. The full table, with all 10 configurations, is in
[eval/README.md](eval/README.md#current-measurement--qwen3-embedding-06b).

Measured on 4 Dec 2026 by `RelevanceIT` and `CopySpreadIT` with Qwen3-Embedding-0.6B on the current
`elastiflix-reloaded-20261204-202843` index on the Compose cluster. The `bm25_*` and `knn_*` configurations are
evaluated with `_rank_eval`, and the `rrf_*` ones with the app's own two-search `_msearch` and `RrfFusion`.

- **512 and 1024 dimensions lead overall:** `knn_plot_512` achieves the highest MRR on both copies (`0.546–0.571` vs.
  `0.528`) and `0.501–0.524` in nDCG; `knn_plot_1024` scores `0.507` on both copies, finds the movie by its plot in both
  languages (`0.491` in Spanish and `0.625` in English), reaches 32 hits in the top 10 (`29–30` at 512), and hardly ever
  resolves a Spanish title (`0.079`).
- **The default hybrid is useful for searching by title in English** (`0.867`), but stays at `0.306` overall.
  `rrf_plot_knn1024`, which mixes the plot, reaches `0.481–0.482` and is the best with English plot queries
  (`0.685–0.687`).
- **BM25 on the title is only useful for searching by title in English** (`0.914–0.921`); overall it stays at
  `0.115–0.116`. `bm25_plot` stays at `0.303`: plots are in English.
- **Limits of this measurement.** 763 (query, movie) pairs appearing in some top 10 across the 10 configurations still
  have no judgment (`target/eval/pending.jsonl`): if any of those movies is correct, the measurement counts it as not
  relevant. The minimums in `eval/thresholds.json` did not change when recalibrated on
  `elastiflix-reloaded-20261204-202843`: none of the candidates (worst copy minus 0.05, rounded down) fell below the
  current minimums.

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
  loads); an index that has another alias is never deleted. The page warns how many movies the catalog being deleted
  has. If anything fails before publishing, the catalog is left as it was.
- **No catalog yet:** bulk and the single record create the index with the mapping and the alias; append stays
  blocked (`EFX-IMP-010`) until the catalog exists.

A catalog larger than 25 MB is loaded with one bulk (the first file) and several appends. That is how the full
catalog in [`data/`](data/README.md#english), split into 7 parts, is loaded.

| Form | Format |
|---|---|
| ✍️ Single record | A form with the mapping's fields (`id`, `title`, and `plot` required, `plot` at least 40 characters); checked with the same rules as a file and written **directly to the catalog** |
| 🧾 `.json` | An index export (an object with `documents` and, optionally, `mapping` and `document_count`), an array of movies, or NDJSON |
| 📊 `.csv` | UTF-8 with or without BOM (the form's «Encoding» field shows that single option, «UTF-8, with or without BOM», and cannot be changed), comma, semicolon, or tab separator, **header required**; lists, nested objects, and `enrichment` as JSON in the cell |

- **Required fields:** in both formats and both modes, `id`, `title`, and `plot` with a value (in `.csv`, as header
  columns); everything else is optional. «About the demo» › «The catalog» covers it field by field, and the full
  mapping is in [`elasticsearch/elastiflix-reloaded-mapping.json`](elasticsearch/elastiflix-reloaded-mapping.json).
- **Before uploading:** only `.json` or `.csv`, no double extensions, at most **25 MB** (a fixed limit), UTF-8.
- **Against the mapping:** the whole file is checked, all or nothing. If something doesn't match, each error is shown
  (record, `id`, field, received value, what the mapping expects), and the report can be downloaded as CSV.
- **Zeros and lists:** a `0` in `budget`, `revenue`, `runtime`, `vote_average`, or `vote_count` is stored without a
  value (`EFX-ING-023`): in this catalog a zero means unknown. An empty optional text is also stored without a value
  (`EFX-ING-022`) and a gap in a list is skipped (`EFX-ING-021`). A repeated text in `genres`, `cast`,
  `production_companies`, `production_countries`, or `spoken_languages`, or a keyword with the same `id`, is skipped
  and the first occurrence is kept (`EFX-ING-024`).
- **Text:** on validation, a text, an item of a text list, a keyword or collection name, and an `enrichment`
  label are stripped, a hard space (U+00A0) becomes a normal space, repeated spaces become one (line breaks are
  kept), and the result is stored in NFC. If the value changes, the load warns (`EFX-ING-029`) and keeps the
  normalized text. If stripping leaves it empty, the empty-value rule applies and this warning is not added. `id` is
  left as it arrived: a space in it is part of the identifier.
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
  [`data-quality/APRENDIZAJES.md`](data-quality/APRENDIZAJES.md) (in Spanish).
  [`data-quality/`](data-quality/README.md) is a **historical record** of that round 4, done on the previous version
  of the demo (Elasticsearch Serverless with a Jina model): its M0–M4 figures are not comparable with the
  [current measurement](eval/README.md#current-measurement--qwen3-embedding-06b). The diagram
  [`docs/operacion-catalogo.mermaid`](docs/operacion-catalogo.mermaid) shows the cycle that round followed: changes in
  `data/`, staging, measurement, publication by alias, rollback, and cleanup.
- **Local catalog.** The catalog in `data/` is loaded into your cluster with the app itself: part `_01` in bulk and the
  rest in append (step 6). The vectors are generated during the load, with TEI.

## ⚙️ Configuration

Docker Compose reads `.env` (copied from `.env.example`). The `es-apikey` service generates
`.cluster/elasticsearch.env` with the self-hosted cluster's URL (`https://localhost:<ES_PORT>`), API key
(`elastiflix-reloaded-app`), and CA path (`.cluster/certs/ca/ca.crt`). It creates the API key **only once**: on every
later start it checks that the saved key still authenticates and, if so, keeps it and only rewrites the URL if you
changed `ES_PORT`. If the key no longer authenticates (for example, after a reset from scratch), it creates another
one. The app imports its property sources from lowest to highest precedence:

`.cluster/elasticsearch.env` < `.env` < `.env.local` < process environment variables

Inside the `app` container, `compose.yml` mounts `./.cluster` read-only (to read `ELASTICSEARCH_API_KEY`) and sets
`ELASTICSEARCH_URL=https://es01:9200`, `ELASTICSEARCH_CA_CERT=/app/.cluster/certs/ca/ca.crt`, and
`ELASTIFLIX_TEI_URL=http://tei:80` via process environment. The container **does not read `.env`**: the other
`ELASTIFLIX_*` variables take the `application.yml` defaults there. Outside Docker (`-Pit` tests or IDE runs), the app
reads `.cluster/elasticsearch.env` directly unless you uncomment `ELASTICSEARCH_URL` and `ELASTICSEARCH_API_KEY` in
`.env` or `.env.local` to point to another cluster (step 9). Never leave them uncommented and empty: an empty value in
`.env` shadows the one in `.cluster/elasticsearch.env`.

**Application variables**

| Variable | Default | What it controls |
|---|---|---|
| `ELASTICSEARCH_URL` | from `.cluster/elasticsearch.env` (required) | Elasticsearch URL (`https://es01:9200` inside `app`; `https://localhost:9201` from the host). Missing value stops startup (`EFX-CFG-001`) |
| `ELASTICSEARCH_API_KEY` | from `.cluster/elasticsearch.env` (required) | Elasticsearch API key. Missing value stops startup (`EFX-CFG-002`) |
| `ELASTICSEARCH_CA_CERT` | from `.cluster/elasticsearch.env` (`.cluster/certs/ca/ca.crt`); empty in `application.yml` | Path to the CA PEM file (`/app/.cluster/certs/ca/ca.crt` in the `app` container). Empty (uncommented with no value in `.env` or `.env.local`) uses the JVM's trusted CAs. Invalid file stops startup (`EFX-CFG-007`) |
| `ELASTIFLIX_INDEX_ALIAS` | `elastiflix-reloaded` | Catalog alias. Indexes are named `<alias>-<YYYYMMDD-HHMMSS>` |
| `ELASTIFLIX_TEI_URL` | `http://127.0.0.1:8085` (`http://tei:80` in `app`) | TEI base URL. An invalid URL stops startup (`EFX-CFG-006`) |
| `ELASTIFLIX_TEI_QUERY_INSTRUCTION` | `Given a web search query, retrieve relevant passages that answer the query` | Task of each query's instruction: the app sends `Instruct: <task>\nQuery:<query>`. Plots get no prefix |
| `ELASTIFLIX_TEI_CONNECT_TIMEOUT` | `5s` | Maximum time to connect to TEI. An invalid value stops startup (`EFX-CFG-006`) |
| `ELASTIFLIX_TEI_RESPONSE_TIMEOUT` | `30s` | Maximum time for each TEI response. An invalid value stops startup (`EFX-CFG-006`) |
| `ELASTIFLIX_EMBEDDING_MODEL_LABEL` | `Qwen3-Embedding-0.6B` | Model name shown in the interface |
| `ELASTIFLIX_INGEST_BATCH_SIZE` | `100` | Movies per batch when loading a file |
| `ELASTIFLIX_POSTER_BASE_URL` | `https://image.tmdb.org/t/p/w342` | Prefix of the poster images |
| `SERVER_PORT` | `8080` | HTTP port of the Java process when running outside the container |

**Docker Compose stack variables (`.env`)**

| Variable | Default in `.env.example` | What it controls |
|---|---|---|
| `COMPOSE_PROFILES` | `gpu` | TEI profile: `gpu` starts `tei` (NVIDIA); `cpu` starts `tei-cpu` (`--max-batch-tokens 2048`). Do not enable both at once |
| `ELASTIC_PASSWORD` | `cambia-esta-contrasena` *(change)* | Password of the `elastic` superuser; persisted in `elasticsearch/data/` on the first start (6 characters or more, no `"`, `:`, `\`, or `$`) |
| `KIBANA_PASSWORD` | `cambia-esta-contrasena` *(change)* | Password for `kibana_system` set by `es-apikey` on every start (6 characters or more, no `"`, `:`, `\`, or `$`) |
| `KIBANA_SECURITY_ENCRYPTION_KEY` | `cambia-esta-clave-de-cifrado-de-kibana-01` *(change)* | Kibana session encryption key (at least 32 characters) |
| `KIBANA_SAVED_OBJECTS_ENCRYPTION_KEY` | `cambia-esta-clave-de-cifrado-de-kibana-02` *(change)* | Kibana saved-objects encryption key (at least 32 characters) |
| `KIBANA_REPORTING_ENCRYPTION_KEY` | `cambia-esta-clave-de-cifrado-de-kibana-03` *(change)* | Kibana reporting encryption key (at least 32 characters) |
| `STACK_VERSION` | `9.5.7` | Elasticsearch and Kibana image tag |
| `CLUSTER_NAME` | `elastiflix-reloaded` | Elasticsearch cluster name |
| `LICENSE` | `basic` | Self-generated license type (`xpack.license.self_generated.type`) |
| `ES_PORT` | `9201` | `127.0.0.1` port published by `es01`; `es-apikey` writes it into the URL in `.cluster/elasticsearch.env` |
| `KIBANA_PORT` | `5602` | `127.0.0.1` port published by Kibana |
| `TEI_PORT` | `8085` | `127.0.0.1` port published by `tei` or `tei-cpu`. If you change it, also update `ELASTIFLIX_TEI_URL` in `.env` to run the app from the host |
| `APP_PORT` | `8080` | `127.0.0.1` port published by the `app` container |
| `ES_MEM_LIMIT` | `3221225472` | Memory limit per `es01`–`es03` node (3 GiB in bytes) |
| `KB_MEM_LIMIT` | `2147483648` | Kibana memory limit (2 GiB in bytes) |

`GET /actuator/health` shows the catalog status (component `elastiflixCatalog`: alias, current index, and count) and
TEI's status (component `teiEmbedding`); `GET /actuator/health/liveness` is the liveness probe used by Docker Compose
for the `app` container.

## 🧪 Tests

| Command | What it runs | Needs |
|---|---|---|
| `./mvnw verify` | Unit and architecture (ArchUnit) tests, Checkstyle, and PMD | JDK 25 (no Docker or `.env`) |
| `./mvnw verify -Pit` | The above plus the integration tests and the smoke test | JDK 25 and the `compose.yml` stack running (uses `.cluster/elasticsearch.env` and TEI on `127.0.0.1:8085`, or another cluster if uncommented in `.env`) |
| `./mvnw verify -Pit -Dit.test=RelevanceIT` | Only the [relevance harness](eval/README.md#-relevance-harness): evaluates the 10 configurations against `eval/judgments.jsonl` (`_rank_eval` for full-text and vector; `_msearch` + `RrfFusion` for hybrids, plus the cross-check), with the minimums in `eval/thresholds.json` as the gate | The running stack and the 6,899-movie reference catalog |
| `./mvnw verify -Pit -Dit.test=CopySpreadIT -Deval.copies=true` | Measures the 10 configurations separately on every index copy; writes `target/eval/copies.md`, `copies.json`, and `positions.md`. Run it after reloading the catalog; without `-Deval.copies=true` it is skipped | The running stack and the reference catalog; see [Measurement per copy](eval/README.md#measurement-per-copy) |
| `npm test` in `src/test/browser` | Tests of the pages' JavaScript with Playwright | A running app instance and Node.js 22+; see [its README](src/test/browser/README.md) (in Spanish) |
| `npm run capturas` in `src/test/browser` | Regenerates the 22 screenshots in `docs/capturas/`; validates files without importing them and fills the single-record form without saving it | Running stack with the reference catalog (`http://localhost:8080` by default) and Node.js 22+; see [Capturas](src/test/browser/README.md#capturas) (in Spanish) |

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
| On the first start, nodes fail to form a cluster (`master_not_discovered_exception` in `docker compose logs es01`) and `es-apikey` ends with «No se pudo asignar la contraseña de kibana_system (último HTTP 503)» (it could not set the `kibana_system` password; last HTTP 503) | `docker compose up` ran without `compose.bootstrap.yml` when `elasticsearch/data/` was empty | Run `docker compose down`, delete `es01`–`es03` and `kibana` inside `elasticsearch/data/` (keep `.gitkeep`) if half-initialized, and run `docker compose -f compose.yml -f compose.bootstrap.yml up -d --wait` once |
| `es-apikey` fails with `elastic no autentica: ELASTIC_PASSWORD no es la del primer arranque` | `ELASTIC_PASSWORD` in `.env` changed after `elasticsearch/data/` was initialized | Restore the original first-boot password in `.env` (or change it inside Elasticsearch before updating `.env`) |
| On native Linux, a node or Kibana fails to write to `/usr/share/elasticsearch/data` or `/usr/share/kibana/data` (`AccessDeniedException` / `EACCES`) | A container was started without running `setup` first, or files were copied into `elasticsearch/data/` as `root` without preserving owner `1000:0` | Run `docker compose up -d --wait` so `setup` sets `1000:0` on the folders; if inner files belong to `root`, fix ownership with `sudo chown -R 1000:0 elasticsearch/data/{es01,es02,es03,kibana}` |
| Deleting or moving subfolders under `elasticsearch/data/` fails (`Device or resource busy` or locked files on Windows) | The stack is still running and Elasticsearch or Kibana hold open locks (`node.lock`, segments) | Stop the containers first with `docker compose down`, then delete or back up the subfolders (keeping `elasticsearch/data/.gitkeep`) |
| Slower loading or indexing on Windows compared to Docker volumes | Bind-mounting Windows folders into WSL2 and real-time antivirus scanning penalize write-heavy workloads (~193 s vs. ~141 s when loading all 7 parts) | Expected for a disk-folder bind mount; optionally exclude the repository's `elasticsearch\data` folder from real-time antivirus scanning |
| `curl` in Git Bash fails with Schannel error 60 (`CRYPT_E_NO_REVOCATION_CHECK`) | Schannel tries to check revocation for the private CA `.cluster/certs/ca/ca.crt` | Pass `--ssl-no-revoke` to `curl` (step 3); the CA signature is still verified |
| Loading the full catalog on CPU fails with `EFX-EMB-005` | On `tei-cpu`, a batch of 32 plots takes ~146 s and exceeds `ELASTIFLIX_TEI_RESPONSE_TIMEOUT` (`30s`) | Use `tei-cpu` for searching and for `movies-sample.json`; use a GPU (`COMPOSE_PROFILES=gpu`) to load all 6,899 movies |
| A node or service exits with `Exited (137)` / `oom_kill` or fails on virtual memory | Docker lacks ~14 GiB of free RAM (~16 GiB with the `cpu` profile) or `vm.max_map_count < 262144` | Give Docker Desktop / WSL2 at least 16 GiB of RAM (more with the `cpu` profile), ensure `vm.max_map_count ≥ 262144`, stop other heavy clusters, and run `docker compose up -d --wait` |
| Binding `9201`, `5602`, `8085`, or `8080` fails (`port is already allocated` / `Port 8080 was already in use`) | Another process—or the `app` container when launching from an IDE—uses that port | Change `ES_PORT`, `KIBANA_PORT`, `TEI_PORT`, or `APP_PORT` in `.env` and re-run `docker compose up -d --wait`. `es-apikey` keeps the API key and rewrites the URL in `.cluster/elasticsearch.env` with the new `ES_PORT`; if you change `TEI_PORT`, also update `ELASTIFLIX_TEI_URL` in `.env` to run the app from the host. From an IDE, run `docker compose stop app` or use `SERVER_PORT=8090` |
| Compose warns `volume "elastiflix-local_tei-models" already exists but was created for project …` | The model volume uses a fixed name to share the Hugging Face cache | Nothing to do: this is expected and avoids re-downloading `Qwen3-Embedding-0.6B` |
| After restarting Docker or your computer, the stack is stopped | No service uses an automatic `restart` policy on purpose | Start it again with `docker compose up -d --wait` |
| Doesn't start, with `EFX-CFG-001` or `EFX-CFG-002` | `ELASTICSEARCH_URL` or `ELASTICSEARCH_API_KEY` was left uncommented and empty in `.env`, or `.cluster/elasticsearch.env` doesn't exist yet | Keep those lines commented in `.env` and start the stack (step 3), or fill them in when pointing to another cluster (step 9) |
| Doesn't start, with `EFX-CFG-007` | `ELASTICSEARCH_CA_CERT` points to a file that doesn't exist or is not a valid PEM | Leave it commented to use `.cluster/certs/ca/ca.crt`, or set a valid PEM path (empty, with another cluster, if its CA is already trusted by the JVM; step 9) |
| Header «Disconnected · EFX-ES-001» | The cluster is down, or the URL, API key, or CA in `.cluster/elasticsearch.env`, `.env`, or `.env.local` doesn't match it | Check `docker compose ps`, verify whether `.env` or `.env.local` overrides `.cluster/elasticsearch.env`, and repeat the `curl` check from step 3 |
| Header «Connected · the catalog doesn't exist yet» | The alias doesn't exist yet | Do the first load (step 6) |
| Append rejected with `EFX-IMP-010` | There is no catalog yet | Load in bulk mode first, or save a single record |
| Vector search or loads fail with `EFX-EMB-005` | TEI isn't running or is still downloading the model | Check `docker compose ps`, `http://127.0.0.1:8085/health`, and follow progress with `docker compose logs -f tei` (or `tei-cpu`) |
| Doesn't start, with `EFX-CFG-006` | `ELASTIFLIX_TEI_URL` or one of the TEI timeouts is not valid | Fix the value in `.env` or `.env.local` |
| Load rejected with `EFX-IMP-004` | On an external cluster, the catalog name is a concrete index, not an alias | Turn it into an alias with the migration command (step 9) |
| `RelevanceIT` or `VectorSearchIT` fail after reloading the catalog | Reloading builds new HNSW graphs, with a different graph in each index copy; approximate metrics and positions can change | Run `./mvnw verify -Pit -Dit.test=CopySpreadIT -Deval.copies=true`; inspect `target/eval/copies.md`, `copies.json`, and `positions.md`, then recalibrate expectations from that evidence following [Measurement per copy](eval/README.md#measurement-per-copy). Do not lower minimums to hide a regression |
| IntelliJ: `ClassNotFoundException` on startup | Incomplete incremental build after `./mvnw clean` | **Build › Rebuild Project** |
| Commands fail on Windows | `cmd` or PowerShell don't understand `./mvnw`, `set -a`, or `cp`, or Git Bash rewrites `/…` paths | Use **Git Bash** (and prepend `MSYS_NO_PATHCONV=1` to `docker` when passing `/…` container paths) |

Every app error has an `EFX-<AREA>-<NNN>` code and explains what happened, the likely cause, and what to do.

## 🏗️ Architecture

```mermaid
flowchart LR
  user(["👤 Browser"])
  subgraph compose["🐳 Docker Compose · compose.yml · internal network"]
    subgraph app["☕ app (container, port 8080)"]
      web["🌐 web<br/>Thymeleaf + Spring MVC"] --> search["🔎 search<br/>BM25 · k-NN · RRF · facets"]
      web --> ingest["📥 ingest<br/>validation · import"]
      search --> core["⚙️ core<br/>ES client · catalog · embeddings"]
      ingest --> core
      web --> core
    end
    es[("🗄️ es01–es03 · ES 9.5.7<br/>alias elastiflix-reloaded")]
    tei["🧠 tei / tei-cpu<br/>Qwen3-Embedding-0.6B"]
    kibana["📊 kibana"]
    core -->|"https://es01:9200"| es
    core -->|"POST http://tei:80/embed"| tei
    kibana -.->|"https://es01:9200"| es
  end
  user -->|"127.0.0.1:8080"| web
  user -.->|"127.0.0.1:5602"| kibana
  host(["💻 Your machine<br/>curl · IDE · -Pit tests"])
  host -.->|"127.0.0.1:9201"| es
  host -.->|"127.0.0.1:8085"| tei
```

Solid arrows inside the Compose network use service names (`es01:9200`, `tei:80`); dotted arrows from your machine use
the ports published on `127.0.0.1` (`9201`, `8085`, `5602`, and `8080`, configurable with `ES_PORT`, `TEI_PORT`,
`KIBANA_PORT`, and `APP_PORT`).

It is a single Spring Boot application in a single Maven module, packaged by the `Dockerfile` (built with JDK 25 and
run on a non-root JRE 25) inside the same `compose.yml` that starts `setup` (data folders and TLS certificates),
`es01`–`es03`, `es-apikey` (`.cluster/elasticsearch.env`), `kibana`, and `tei`/`tei-cpu`. `core`, `search`, `ingest`,
and `web` are packages of `com.bigfito.elastiflix`; `ArchitectureTest` (ArchUnit) forbids dependencies that go against
the arrows (for example, `core` using `search`, or `search` using `ingest`) and cycles between packages, and it also
keeps `web` from using the Elasticsearch client. The full diagram, with the Compose startup order and the numbered
search, detail, and load flows, is in [`docs/arquitectura.mermaid`](docs/arquitectura.mermaid) (in Spanish).

- **Always read through the alias.** A bulk load publishes the new index with a single atomic `_aliases` call
  (`add` to the new one and `remove_index` of the previous one), so there is never a moment without a catalog.
- **Health:** `/actuator/health` queries the alias and its count (`elastiflixCatalog`) plus TEI's health
  (`teiEmbedding`); `/actuator/health/liveness` feeds the `app` container's healthcheck.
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
├── 🐳 compose.yml · compose.bootstrap.yml   full stack (3-node ES, Kibana, GPU/CPU TEI, and app) and first-boot override
├── 🐳 Dockerfile · .dockerignore            multi-stage app build (JDK 25 → non-root JRE 25)
├── 🔧 docker/                               setup.sh (data folders, CA, and TLS certs) and es-apikey.sh (kibana_system and API key)
├── 🔐 .cluster/                             generated (gitignored): certs/ and elasticsearch.env
├── 🔑 .env.example                          template for app and Compose stack variables (copy it as .env)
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
├── 🧼 data-quality/                       historical record of quality round 4 (previous demo)
├── 🗄️  elasticsearch/                       index mapping, sample fixtures/, and data/ (local es01–es03 and kibana data, gitignored except .gitkeep)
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
| 🗄️ | Elasticsearch | 9.5.7 (3 nodes, `basic` license, TLS, in Docker Compose) |
| 📊 | Kibana | 9.5.7 (in Docker Compose) |
| 🔍 | Elasticsearch Java client | 9.5.6 (managed by Spring Boot) |
| 🧩 | Jackson 3 (`Jackson3JsonpMapper`) | 3.1.8 |
| 🧠 | Qwen3-Embedding-0.6B, served by Text Embeddings Inference (TEI) | TEI 1.10.1 in Docker Compose (`gpu` or `cpu`) |
| 🐳 | Docker Compose | Unified stack (`setup`, `es01`–`es03`, `es-apikey`, `kibana`, `tei`/`tei-cpu`, `app`) |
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
to protect and one person uses it at a time. Secrets and the security index go only in `.cluster/` (generated TLS keys
and API key), `elasticsearch/data/`, `.env`, or `.env.local`, on your machine; never in Git, the Docker image, the
code, the YAML, the tests, or the logs.

## 📸 Screenshots

Full pages of the current app, connected to the local 6,899-movie catalog, in Spanish and English (1440 px window).
Regenerate them with `npm run capturas` in `src/test/browser`; see [its README](src/test/browser/README.md) (in
Spanish).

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
| About the demo `GET /acerca` | ![About the demo (ES)](docs/capturas/acerca.png) | ![About the demo](docs/capturas/acerca-en.png) |
| Unknown route | ![Unknown route (ES)](docs/capturas/no-encontrada.png) | ![Unknown route](docs/capturas/no-encontrada-en.png) |

## 🧠 Glossary

| Term | What it means here |
|---|---|
| **Embedding (vector)** | A list of numbers that represents the meaning of a text. Texts with similar meaning end up close together. Here Qwen3-Embedding-0.6B generates it: 1024 numbers per plot or query |
| **Cosine similarity** | Measures the angle between two vectors: 1 if they point the same way, 0 if they are unrelated. The app shows it as `(1 + cosine) / 2`, between 0 and 1 |
| **BM25** | Elasticsearch's default lexical scoring algorithm: it rewards query terms that appear in the field and are rare in the catalog, and adjusts for field length |
| **k-NN vs. exact search** | k-NN (k nearest neighbors) returns the `k` closest vectors. Exact search compares against every document; approximate search, which this demo uses, walks a graph and is much faster, at the cost of possibly missing a neighbor |
| **HNSW** | *Hierarchical Navigable Small World*: the layered graph Elasticsearch builds for approximate search. Each index copy builds its own, so results can vary slightly between copies |
| **`num_candidates`** | How many candidates each shard examines in the graph before keeping the best `k`. More candidates: more precision and more latency |
| **Matryoshka truncation** | Keeping the first 256 or 512 numbers of the 1024 vector and renormalizing it. It works because the model was trained to pack the information at the start of the vector |
| **RRF** | *Reciprocal Rank Fusion*: fuses lists by position, not by score. Each list adds `1 / (60 + position)`; a movie missing from a list gets nothing from that list |
| **Alias vs. concrete index** | A concrete index stores the documents; an alias is a name that points to one or more indexes. The demo always reads through the `elastiflix-reloaded` alias, and a bulk load moves it to another index in a single operation |
| **Mapping and `dynamic: strict`** | The mapping declares every field and its type. With `dynamic: strict`, Elasticsearch rejects a document with an undeclared field instead of adding it |
| **Shard, primary, and replica («copy»)** | An index is split into shards; each shard has a primary copy and can have replicas on other nodes. This README calls each one a «copy»: the catalog has one primary and one replica on different nodes (in the current measurement, `es01` and `es02`) |
| **MRR@10** | *Mean Reciprocal Rank*: the average of `1 / position` of the first correct movie within the top 10 (0 if it does not appear). It measures how high the first good answer ranks |
| **nDCG@10** | *Normalized Discounted Cumulative Gain*: compares the top 10 with the ideal order according to graded judgments, penalizing good movies that rank low. 1 is the perfect order |
| **Docker Compose profile** | A label that enables optional services. Here `gpu` starts `tei` and `cpu` starts `tei-cpu`; you pick it with `COMPOSE_PROFILES` |
| **Bind mount vs. named volume** | A bind mount mounts a folder from your machine (`elasticsearch/data/`) inside the container; a named volume is managed by Docker (`elastiflix-local_tei-models`) |
| **Healthcheck vs. liveness** | The healthcheck is the command Docker runs to mark a container `healthy`. In `app` that command queries `/actuator/health/liveness`, which only says whether the Java process is alive, not whether Elasticsearch or TEI respond |
| **API key `encoded` value** | When you create an API key, Elasticsearch returns `id`, `api_key`, and `encoded` (the first two joined and Base64-encoded). The `Authorization: ApiKey <encoded>` header and `ELASTICSEARCH_API_KEY` use that value |

## 📖 Documentation

| Document | Purpose |
|---|---|
| 🏗️ [`docs/arquitectura.mermaid`](docs/arquitectura.mermaid) | Architecture and the numbered search, detail, and load flows (in Spanish) |
| 🔁 [`docs/operacion-catalogo.mermaid`](docs/operacion-catalogo.mermaid) | The cycle quality round 4 followed: staging, measurement, publication by alias, and rollback (in Spanish) |
| 📐 [`docs/convenciones-java.md`](docs/convenciones-java.md) | How the code is written and what the build checks (in Spanish) |
| 🗄️ [`elasticsearch/elastiflix-reloaded-mapping.json`](elasticsearch/elastiflix-reloaded-mapping.json) | Index mapping: 34 fields, strict (`dynamic: strict`), `english` analyzer on `plot` and `overview` |
| 🎯 [`eval/README.md`](eval/README.md#-relevance-harness) | Relevance harness: queries, rating scale, metrics, and how to run it |
| 🎞️ [`data/README.md`](data/README.md#english) | The full catalog in 7 parts: how to load it and its format |
| 🧼 [`data-quality/APRENDIZAJES.md`](data-quality/APRENDIZAJES.md) | Historical record of catalog quality round 4 (November 2026), done on the previous version of the demo (Elasticsearch Serverless with a Jina model): what was fixed, from which sources, and what is still open (in Spanish). Its M0–M4 figures are not comparable with the [current measurement](eval/README.md#current-measurement--qwen3-embedding-06b) |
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
  *This product uses the TMDB API but is not endorsed or certified by TMDB.* The attribution also appears in the
  footer of every page and in «About the demo» › «Credits and terms of use», which also carries the academic-purpose
  notice.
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
