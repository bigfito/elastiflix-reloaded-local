<div align="center">

# 🎬 Elastiflix-Movies Java

*(repo: elastiflix-reloaded-local, la variante local de elastiflix-reloaded)*

**Busca películas por palabras, por significado o combinando ambos, y compara cómo responde cada modo.**

Demo web de búsqueda **full-text (BM25)**, **vectorial (k-NN)** e **híbrida (RRF)** con un stack local completo en
**Docker Compose**: **Elasticsearch 9.5.7** de 3 nodos, **Kibana**, **Text Embeddings Inference (TEI)** con
**Qwen3-Embedding-0.6B** y la aplicación en español e inglés.

![Java](https://img.shields.io/badge/Java-25_LTS-FFCDB2?style=for-the-badge&logo=openjdk&logoColor=2E2A3B&labelColor=FBF7F1)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.2.0-BDE8D7?style=for-the-badge&logo=springboot&logoColor=1E7A5C&labelColor=FBF7F1)
![Maven](https://img.shields.io/badge/Maven-3.10.2-FBE7A1?style=for-the-badge&logo=apachemaven&logoColor=A9502A&labelColor=FBF7F1)
![Elasticsearch](https://img.shields.io/badge/Elasticsearch-9.5.7_·_3_nodos-BFE0F6?style=for-the-badge&logo=elasticsearch&logoColor=1F6FA8&labelColor=FBF7F1)
![TEI](https://img.shields.io/badge/TEI_1.10.1-Qwen3--Embedding--0.6B-F6D6E8?style=for-the-badge&logo=huggingface&logoColor=A33A73&labelColor=FBF7F1)
![Docker Compose](https://img.shields.io/badge/Docker_Compose-unificado-D6E6F9?style=for-the-badge&logo=docker&logoColor=1D63ED&labelColor=FBF7F1)
![Thymeleaf](https://img.shields.io/badge/Thymeleaf-3.1.7-CDBDF6?style=for-the-badge&logo=thymeleaf&logoColor=6A50C8&labelColor=FBF7F1)

**Español** · [English](README.en.md)

</div>

---

## 🗂️ Familia Elastiflix

**elastiflix-reloaded** es la demo vigente de Elastiflix. Este repositorio, **elastiflix-reloaded-local**, es su
variante local: corre solo en tu máquina, donde un solo `compose.yml` levanta el clúster de Elasticsearch 9.5.7 de
3 nodos, Kibana, TEI con Qwen3 y la propia aplicación.

- **[elastiflix-reloaded](https://github.com/bigfito/elastiflix-reloaded)**: la demo vigente (Java 25, Spring Boot,
  Elasticsearch gestionado en la nube; búsqueda full-text, k-NN e híbrida con RRF, y carga de datos incluida).
- [elastiflix-java](https://github.com/bigfito/elastiflix-java): versión anterior, que compara seis modos de búsqueda
  (ELSER, E5, reranking).
- [elastiflix-loader-java](https://github.com/bigfito/elastiflix-loader-java): cargador masivo del índice
  `elastiflix-movies` que usa `elastiflix-java`.
- Inspirada en la demo original de Elastic, [elastic/Elastiflix](https://github.com/elastic/Elastiflix) (fork en
  [bigfito/elastiflix](https://github.com/bigfito/elastiflix)).

## 🎯 Objetivo

Elastiflix-Movies Java es una demo académica que pone lado a lado las tres formas de buscar en Elasticsearch:

- $\color{#1F6FA8}{\textsf{Full-text}}$ **(BM25):** encuentra las películas cuyo título o sinopsis contiene tus
  palabras.
- $\color{#6A50C8}{\textsf{Vectorial}}$ **(k-NN):** encuentra las películas cuya sinopsis *significa* algo parecido a
  lo que describes, aunque no comparta ninguna palabra.
- $\color{#A8336B}{\textsf{Híbrida}}$ **(RRF):** combina las dos listas en una sola.

Cada resultado muestra de dónde sale su puntuación, así que puedes ver por qué una película aparece primero en un
modo y más abajo en otro. La aplicación también deja **cargar y validar** películas (una por una o desde archivos
`.json` y `.csv`) y genera los vectores de cada sinopsis con Qwen3-Embedding-0.6B, servido por TEI.

> [!NOTE]
> **Proyecto con fines exclusivamente académicos y demostrativos.** No persigue ni pretende obtener ningún lucro
> comercial. La información de las películas pertenece a sus fuentes, [TMDB](https://www.themoviedb.org/) y
> [Wikipedia](https://en.wikipedia.org/); ver [Créditos y aviso de uso](#-créditos-y-aviso-de-uso).

## ⚡ En 30 segundos

Para quien ya conoce Docker y Elasticsearch. Necesitas Docker Compose 2.20 o más, ~14 GiB de RAM libres y, de
preferencia, una GPU NVIDIA (ver [Requisitos](#1-requisitos)).

```bash
git clone https://github.com/bigfito/elastiflix-reloaded-local.git && cd elastiflix-reloaded-local
cp .env.example .env    # cambia las 2 contraseñas y las 3 claves de Kibana; sin GPU: COMPOSE_PROFILES=cpu
docker compose -f compose.yml -f compose.bootstrap.yml up -d --wait    # solo la primera vez
docker compose ps       # es01–es03, kibana, tei (o tei-cpu) y app en healthy
```

Abre http://localhost:8080 › **Cargar datos** › **Importar .json** › modo **bulk** ›
`elasticsearch/fixtures/movies-sample.json` y busca. Los arranques siguientes son `docker compose up -d --wait`. La
guía completa, paso a paso, está en [Guía de inicio](#-guía-de-inicio-de-principio-a-fin).

> [!TIP]
> ¿Un término nuevo (HNSW, RRF, nDCG@10, bind mount…)? Está explicado en el [Glosario](#-glosario).

## 📚 Contenido

- [🗂️ Familia Elastiflix](#️-familia-elastiflix)
- [🎯 Objetivo](#-objetivo)
- [⚡ En 30 segundos](#-en-30-segundos)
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
- [🧠 Glosario](#-glosario)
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
| ℹ️ | **Acerca de la demo** `GET /acerca` | Cómo funciona cada modo, los resultados y filtros, cómo se cargan y validan los datos, la precisión medida, todos los campos del catálogo y los créditos |

Toda la interfaz está en **español e inglés**: selector «ES · EN» en el encabezado, parámetro `?lang=en` y cookie
`elastiflix-lang`. El pie muestra el índice vigente y cuántas películas tiene.

<details>
<summary>📸 Ver la página «Acerca de la demo» (captura de página completa)</summary>

<img src="docs/capturas/acerca.png" alt="Página «Acerca de la demo»: cómo funciona cada modo de búsqueda, la carga de datos, los campos del catálogo y los créditos" width="720">

</details>

---

## 🚀 Guía de inicio, de principio a fin

Al terminar estos pasos tendrás el stack completo corriendo en tu máquina (Elasticsearch de 3 nodos, Kibana, TEI y la
aplicación en http://localhost:8080), habrás creado tu catálogo y habrás probado una búsqueda en cada modo.

### 1. Requisitos

| Necesitas | Para qué |
|---|---|
| 🐳 **Docker** con **Compose 2.20 o más** y RAM libre: **~14 GiB** con el perfil `gpu`, **~16 GiB** con el perfil `cpu` | Levantar el stack completo: `3 × 3 GiB` de Elasticsearch + `2 GiB` de Kibana + TEI (`~1.7 GiB` en GPU, `~4 GiB` en CPU) + `1 GiB` de la aplicación. Compose 2.20 es el mínimo porque `compose.yml` usa `depends_on.required`. En Linux o en la VM de Docker Desktop / WSL2 hace falta `vm.max_map_count ≥ 262144` (en Linux nativo: `sudo sysctl -w vm.max_map_count=262144`) |
| 🎮 **GPU NVIDIA** *(recomendada)* | Ejecutar TEI con `Qwen3-Embedding-0.6B` (`COMPOSE_PROFILES=gpu`). Requiere NVIDIA Container Toolkit y un controlador con CUDA 12.2 o más. La imagen del servicio `tei`, `89-1.10.1`, está compilada para GPU Ada Lovelace (RTX 40xx, L4); con otra GPU cambia la etiqueta en `compose.yml`: `86-1.10.1` (RTX 30xx, A10), `1.10.1` (A100), `turing-1.10.1` (RTX 20xx, T4; experimental), `hopper-1.10.1` (H100) o `120-1.10.1` (RTX 50xx; experimental). Sin una GPU compatible usa la variante `cpu` (paso 4), que sirve para buscar y probar el catálogo de muestra |
| 🐙 **Git** | Clonar el repositorio. En **Windows**, usa **Git Bash** para todos los comandos de esta guía (si pasas rutas internas `/…` a `docker`, antepón `MSYS_NO_PATHCONV=1`) |
| 🌐 **Un navegador** | Usar la aplicación (`http://localhost:8080`) y Kibana (`http://127.0.0.1:5602`) |
| ☕ **JDK 25** *(solo para pruebas y desarrollo)* | **No** hace falta para correr la aplicación (el `Dockerfile` la compila dentro de Docker); sí para `./mvnw verify`, `-Pit` o ejecutar desde el IDE. Maven no hace falta: viene `./mvnw` |
| 🟢 **Node.js 22 o más** *(opcional)* | Para las pruebas de navegador y la regeneración de capturas con Playwright |

### 2. Clona el repositorio y configura `.env`

```bash
git clone https://github.com/bigfito/elastiflix-reloaded-local.git
cd elastiflix-reloaded-local
cp .env.example .env
```

Abre `.env` y **cambia los cinco marcadores** de la sección «Clúster propio» antes del primer arranque. En
`.env.example` traen estos valores:

```dotenv
ELASTIC_PASSWORD=cambia-esta-contrasena
KIBANA_PASSWORD=cambia-esta-contrasena
KIBANA_SECURITY_ENCRYPTION_KEY=cambia-esta-clave-de-cifrado-de-kibana-01
KIBANA_SAVED_OBJECTS_ENCRYPTION_KEY=cambia-esta-clave-de-cifrado-de-kibana-02
KIBANA_REPORTING_ENCRYPTION_KEY=cambia-esta-clave-de-cifrado-de-kibana-03
```

- **Contraseñas:** de **6 caracteres o más**, sin comillas dobles (`"`), dos puntos (`:`) ni barras invertidas (`\`),
  que `es-apikey` rechaza, y sin `$`, que Docker Compose interpreta como el inicio de una variable.
  `ELASTIC_PASSWORD` queda fijada en `elasticsearch/data/` durante el primer arranque: no la cambies después en `.env`.
- **Claves de Kibana:** tres cadenas distintas de **32 caracteres o más** (por ejemplo, generadas con
  `openssl rand -hex 32`).
- **Conexión de la aplicación:** con el clúster de `compose.yml`, deja **comentadas** `ELASTICSEARCH_URL`,
  `ELASTICSEARCH_API_KEY` y `ELASTICSEARCH_CA_CERT` al inicio de `.env`. No las dejes descomentadas y vacías: un
  valor vacío taparía el de `.cluster/elasticsearch.env` (ver [Configuración](#️-configuración)). La única excepción
  es apuntar a otro clúster (paso 9), donde `ELASTICSEARCH_CA_CERT=` vacía sí es intencional.
- `.env`, `.env.local`, `.cluster/` y el contenido de `elasticsearch/data/` (salvo `.gitkeep`) están en `.gitignore`
  y en `.dockerignore`: nunca se suben a Git ni entran en la imagen de Docker.

> [!IMPORTANT]
> Ejecuta todos los comandos **desde la raíz del repositorio**: tanto Docker Compose como la aplicación leen `.env` y
> `.cluster/elasticsearch.env` desde esa carpeta.

### 3. Primer arranque y comprobación del stack

> [!IMPORTANT]
> **Sin GPU NVIDIA compatible, haz primero el paso 4** (poner `COMPOSE_PROFILES=cpu` en `.env`) y vuelve aquí. Si
> arrancas con el perfil `gpu` sin una GPU compatible, el servicio `tei` no arranca y `--wait` falla.

La **primera vez** (una sola vez cuando `elasticsearch/data/` está vacía), incluye `compose.bootstrap.yml` para que los
tres nodos formen el clúster inicial:

```bash
docker compose -f compose.yml -f compose.bootstrap.yml up -d --wait
```

Este primer `up` también **construye la imagen de `app`**: el `Dockerfile` compila la aplicación con Maven dentro de
Docker y descarga sus dependencias, así que tarda unos minutos más que los arranques siguientes. Compose arranca cada
servicio cuando terminan aquellos de los que depende (`depends_on`):

```mermaid
flowchart LR
  setup["setup<br/>carpetas de datos · CA · certificados"] --> es["es01 → es02 → es03"]
  es -->|"es01 healthy"| apikey["es-apikey<br/>kibana_system · API key"]
  es -->|"los 3 healthy"| kibana["kibana"]
  apikey --> kibana
  apikey --> app["app"]
  tei["tei / tei-cpu<br/>sin dependencias: arranca en paralelo"] -->|"healthy"| app
```

1. `setup` prepara las subcarpetas de datos en `elasticsearch/data/` (`es01`–`es03` y `kibana`, dueño `1000:0`),
   genera en `.cluster/certs/` la CA privada (`ca/ca.crt`) y los certificados TLS de `es01`–`es03` (si no existen) y
   termina (`Exited (0)`).
2. `es01`, `es02` y `es03` arrancan Elasticsearch 9.5.7 con licencia `basic`, TLS y sus datos montados en
   `elasticsearch/data/es01`–`es03`; solo `es01` publica puerto en tu máquina (`127.0.0.1:9201`).
3. `es-apikey` espera a que `es01` esté sano, asigna la contraseña de `kibana_system`, crea la API key
   `elastiflix-reloaded-app` con privilegios mínimos sobre `elastiflix-*`, escribe `.cluster/elasticsearch.env` y
   termina (`Exited (0)`).
4. `tei` (o `tei-cpu` con el perfil `cpu`) no depende de nadie: arranca en paralelo desde el principio, descarga
   `Qwen/Qwen3-Embedding-0.6B` de Hugging Face en el volumen `elastiflix-local_tei-models` (tarda unos minutos la
   primera vez; si el volumen ya existía de otro proyecto, Compose muestra un aviso esperado) y escucha en
   `127.0.0.1:8085`.
5. `kibana` (`127.0.0.1:5602`, con sus datos en `elasticsearch/data/kibana`) y `app` (`127.0.0.1:8080`) quedan
   `healthy` y `--wait` termina con código `0`. Mientras descarga imágenes o el modelo puedes ver el avance en otra
   terminal con `docker compose logs -f`.

Comprueba que todos los servicios están listos:

```bash
docker compose ps
```

`es01`–`es03`, `kibana`, `tei` (o `tei-cpu`) y `app` deben figurar como `healthy`. Verifica también los endpoints desde
tu máquina:

```bash
# Elasticsearch 9.5.7 con la CA y la API key generadas en .cluster/elasticsearch.env
(set -a; . ./.cluster/elasticsearch.env; set +a; \
  curl -sS --ssl-no-revoke --cacert "$ELASTICSEARCH_CA_CERT" \
    -H "Authorization: ApiKey $ELASTICSEARCH_API_KEY" "$ELASTICSEARCH_URL")

# Kibana (200) y TEI (200)
curl -sS -o /dev/null -w '%{http_code}\n' http://127.0.0.1:5602/login
curl -sS -o /dev/null -w '%{http_code}\n' http://127.0.0.1:8085/health
```

El primer `curl` devuelve el nombre del clúster (`elastiflix-reloaded`) y la versión `9.5.7`; los otros dos imprimen
`200`. En Windows (Git Bash), `--ssl-no-revoke` evita el error 60 de Schannel cuando no puede consultar la revocación de
una CA privada (la firma de la CA se sigue validando); si tu `curl` en Linux o macOS no reconoce esa opción, quítala. En
http://127.0.0.1:5602 puedes entrar a Kibana con el usuario `elastic` y la `ELASTIC_PASSWORD` de tu `.env`.

### 4. Variante sin GPU (CPU)

Si tu máquina no tiene una GPU NVIDIA compatible (ver [Requisitos](#1-requisitos)), haz este paso **antes del primer
arranque del paso 3**. En `.env`, cambia esta línea:

```dotenv
COMPOSE_PROFILES=cpu
```

Con eso, todas las órdenes `docker compose` de esta guía usan la variante CPU sin cambiar nada más. También puedes
pasarlo en la línea de órdenes, pero entonces tienes que **repetirlo en cada orden** `docker compose` (`up`, `ps`,
`logs`, `down`…), porque una orden sin él vuelve a leer el valor de `.env`:

```bash
# Solo si no lo cambiaste en .env: primer arranque y arranques siguientes sin GPU
COMPOSE_PROFILES=cpu docker compose -f compose.yml -f compose.bootstrap.yml up -d --wait
COMPOSE_PROFILES=cpu docker compose up -d --wait
```

El perfil `cpu` arranca `tei-cpu` en el mismo puerto `127.0.0.1:8085` y con el alias de red `tei` (la app sigue
llamando a `http://tei:80`), ajustado con `--max-batch-tokens 2048` para arrancar en ~30 s sin pasar de ~4 GiB de RAM.
No actives `gpu` y `cpu` a la vez: comparten puerto. Si cambias de perfil, haz `docker compose down` antes de levantar
el otro.

> [!NOTE]
> **Alcance en CPU.** `tei-cpu` sirve para buscar en los tres modos y para cargar el archivo de muestra de 4 películas
> del paso 6, pero **no para cargar el catálogo completo de 6 899 películas**: en CPU un lote de 32 sinopsis tarda
> ~146 s y la aplicación corta la espera de TEI a los 30 s (`ELASTIFLIX_TEI_RESPONSE_TIMEOUT`, error `EFX-EMB-005`).

### 5. Abre la aplicación

Abre http://localhost:8080 en el navegador. Con el clúster recién creado, el encabezado muestra **«Conectado · el
catálogo todavía no existe»**: la aplicación del contenedor `app` ya autentica contra `https://es01:9200` con la CA y la
API key de `.cluster/`, y solo falta cargar películas.

### 6. Crea el catálogo con la primera carga

El catálogo es el alias `elastiflix-reloaded` (configurable), que apunta a un índice
`elastiflix-reloaded-<AAAAMMDD-HHMMSS>`. **La primera carga lo crea**, con el mapping del repositorio. El mapping es
estricto (`"dynamic": "strict"`): Elasticsearch rechaza un documento con un campo que no declara, y la validación de
la carga ya rechaza ese archivo antes de escribir (`EFX-ING-007`).

1. Ve a **Cargar datos** (http://localhost:8080/cargar) y abre la pestaña **Importar .json**.
2. La tarjeta «Modo de carga» ya trae **bulk** marcado; append está deshabilitado mientras no haya catálogo.
3. Elige `elasticsearch/fixtures/movies-sample.json`: cuatro películas reales (Titanic, Inception, WALL·E y The
   Equalizer 2).
4. Pulsa **Validar archivo**. Cuando la validación termine, pulsa **Reemplazar el catálogo con 4 registros**.
5. Cuando el paso 5, «Publicación», quede en «completado», recarga la página: el pie muestra el índice nuevo y
   **4 películas**.

<details>
<summary>📸 Ver cómo se ve un archivo validado y listo para importar (captura con un <code>.csv</code>)</summary>

<img src="docs/capturas/cargar-csv-valido.png" alt="Cargar datos: un archivo CSV validado contra el mapping, con el modo de carga y el botón para importar" width="720">

</details>

Para tener el **catálogo completo de 6 899 películas** (con GPU), usa los archivos de [`data/`](data/README.md): carga
`elastiflix-reloaded_01.json` en **bulk** y después `_02` a `_07` en **append** (o los mismos en `.csv`). Cada parte
pesa 5 MB o menos y también sirve sola, en bulk, como un catálogo más chico de unas 985 películas; con GPU las 7 partes
tardan unos tres minutos en total sobre carpetas de Windows (~193 s medidos). También puedes crear el catálogo
guardando una película en **Registro individual** (`id`, `title` y `plot` son obligatorios). Para cargar tu propio
catálogo, revisa [Carga de datos](#-carga-de-datos); «Acerca de la demo» › «El catálogo» lista cada campo y si es
obligatorio.

### 7. Busca

En **Inicio**, con el catálogo de muestra de 4 películas, prueba:

<img src="docs/capturas/inicio.png" alt="Página de inicio: cuadro de búsqueda, selector de modo (full-text, vectorial, híbrida) con sus ajustes y sugerencias de consulta" width="720">

| Modo | Escribe | Qué esperar |
|---|---|---|
| $\color{#1F6FA8}{\textsf{Full-text}}$ | `titanic` | Coincidencia por palabra en el título |
| $\color{#6A50C8}{\textsf{Vectorial}}$ | `un barco de lujo choca con un iceberg en su viaje inaugural` | Titanic primero en los tres campos vectoriales, aunque ninguna palabra coincida con el título |
| $\color{#A8336B}{\textsf{Híbrida}}$ | `sueños dentro de sueños` | Inception primero. Ningún título de la muestra contiene esas palabras, así que la lista BM25 queda vacía: cada tarjeta muestra BM25 «fuera de su top 100» y el orden lo decide solo k-NN |

El caso híbrido es instructivo: muestra cómo se comporta RRF cuando una de las dos listas está vacía. Cada película
suma solo `1 / (60 + posición en k-NN)`, así que la lista fusionada repite el orden de la vectorial. Con una consulta
que sí coincida con algún título (por ejemplo `titanic`), las dos listas aportan puntos.

Pulsa el título de una película para abrir su detalle, y cambia a **EN** en el encabezado para ver la interfaz en
inglés. Con solo cuatro películas, cualquier búsqueda vectorial devuelve las cuatro en algún orden: el interés está en
el orden y en las puntuaciones.

> [!NOTE]
> **Con el catálogo completo de 6 899 películas** el resultado cambia. La consulta del barco coloca primero a
> *Titanic II*, y *Titanic* queda en el puesto 81–85 con `plot_256`, 47–48 con `plot_512` y 38 con `plot_1024` (el
> rango cubre lo observado en las dos copias del índice; evidencia en
> [`VectorSearchIT`](src/test/java/com/bigfito/elastiflix/search/strategy/VectorSearchIT.java)). Las sugerencias de
> **Inicio** muestran, junto a cada consulta, la posición medida de su película en cada campo. Por ejemplo, «un
> romance a bordo del transatlántico que se hunde en el Atlántico Norte en 1912» coloca a *Titanic* en el puesto 9
> con `plot_256`, 4 con `plot_512` y 3 con `plot_1024`.

### 8. Uso diario y ejecución desde el IDE

Los datos del clúster (`es01`–`es03`) y de Kibana viven en **`elasticsearch/data/`** (excluido de Git salvo `.gitkeep`),
mientras que el modelo de TEI permanece en el volumen con nombre **`elastiflix-local_tei-models`**.

- **Arranques siguientes** (ya sin `compose.bootstrap.yml`, porque el clúster quedó formado en `elasticsearch/data/`):
  ```bash
  docker compose up -d --wait
  ```
- **Detener sin borrar el catálogo:**
  ```bash
  docker compose down
  ```
  **No pases `-v`.** Los datos del clúster y de Kibana viven en `elasticsearch/data/` y `down -v` no los toca, pero
  sí intentaría eliminar el volumen del modelo (`elastiflix-local_tei-models`) y obligaría a descargarlo de nuevo.
- **Respaldo:** con el stack detenido (`docker compose down`), basta con copiar `elasticsearch/data/` y `.cluster/` a
  otro lugar seguro.
- **Reinicio desde cero:** detén el stack y borra las cuatro subcarpetas de datos (conservando `.gitkeep`), luego
  vuelve a lanzar el primer arranque con `compose.bootstrap.yml`:
  ```bash
  docker compose down
  rm -rf elasticsearch/data/es01 elasticsearch/data/es02 elasticsearch/data/es03 elasticsearch/data/kibana
  docker compose -f compose.yml -f compose.bootstrap.yml up -d --wait
  ```
  Si conservas `.cluster/`, `setup` reutiliza la CA y los certificados existentes, y `es-apikey` detecta que la API key
  anterior de `.cluster/elasticsearch.env` ya no autentica en el clúster nuevo y crea una nueva automáticamente. Si
  también borras `.cluster/`, se regeneran tanto la CA como la API key.
- **En Linux nativo, si tu usuario no tiene el UID 1000:** los archivos de `elasticsearch/data/` pertenecen a
  `1000:0` (el usuario de Elasticsearch y Kibana dentro de los contenedores) y tu usuario no puede leerlos todos ni
  borrarlos. Respalda con `sudo cp -a elasticsearch/data <destino>` (conserva dueños y permisos) y reinicia con
  `sudo rm -rf elasticsearch/data/es01 elasticsearch/data/es02 elasticsearch/data/es03 elasticsearch/data/kibana`
  (sin tocar `.gitkeep`). Consulta tu UID con `id -u`.
- **Rendimiento en Windows:** en Docker Desktop (WSL2), guardar los datos en una carpeta del disco de Windows es más
  lento en escritura que un volumen de Docker: cargar completo el catálogo de 7 partes con GPU tardó **~193 s** sobre
  `elasticsearch/data/` frente a **~141 s** en volúmenes (~37 % más), y un arranque posterior con el catálogo cargado
  tomó **~77 s**. Como ajuste **opcional** (bajo tu decisión), puedes excluir la carpeta `elasticsearch\data` del
  repositorio del análisis en tiempo real del antivirus para reducir la latencia de E/S al indexar.
- **Después de reiniciar Docker o tu máquina:** ningún servicio tiene reinicio automático (así el stack no reserva
  ~14 GiB en segundo plano ni oculta una caída por memoria); vuelve a lanzar `docker compose up -d --wait`.
- **Reconstruir la app tras editar código:** `docker compose up -d --build --wait app`.
- **Correr la app desde el IDE o Maven contra el stack** (requiere JDK 25): el contenedor `app` ya ocupa el puerto
  `8080`. Detenlo con `docker compose stop app` —o elige otro puerto con `SERVER_PORT=8090 ./mvnw spring-boot:run`— y
  ejecuta `com.bigfito.elastiflix.ElastiflixApplication` (o `./mvnw spring-boot:run`) con la raíz del repositorio como
  directorio de trabajo. La aplicación leerá automáticamente `.cluster/elasticsearch.env` (`https://localhost:9201`, la
  API key y `.cluster/certs/ca/ca.crt`) y usará TEI en `http://127.0.0.1:8085`.

### 9. Opcional: apuntar a otro clúster

Si ya administras otro Elasticsearch 9.x y quieres apuntar la aplicación a ese clúster en lugar del de `compose.yml`,
descomenta estas tres variables en `.env` (o escríbelas en `.env.local`, que tiene prioridad sobre `.env` y sobre
`.cluster/elasticsearch.env`).

> [!IMPORTANT]
> Esto solo afecta a la aplicación que corre **fuera de Docker**: desde el IDE o con `./mvnw` (paso 8) y las pruebas
> `-Pit`. El contenedor `app` nunca lee `.env` ni `.env.local` y siempre usa el clúster de `compose.yml`. Detenlo con
> `docker compose stop app` para que no ocupe el puerto `8080` ni se confunda con la aplicación que apunta al otro
> clúster.

```dotenv
ELASTICSEARCH_URL=https://<host>:<puerto>
ELASTICSEARCH_API_KEY=<valor-encoded-de-la-api-key>
ELASTICSEARCH_CA_CERT=<ruta-absoluta-al-pem-de-la-ca>
```

- **CA:** pon la ruta del PEM de la CA de ese clúster. Si su CA ya es de confianza de la JVM (por ejemplo, un
  certificado público), deja la línea **descomentada y vacía**, `ELASTICSEARCH_CA_CERT=`. Aquí el vacío es
  intencional (la excepción al aviso del paso 2): tapa la CA de `.cluster/elasticsearch.env`, que es la del clúster de
  `compose.yml` y no sirve para otro clúster. En Windows, pon las rutas con espacios o barras invertidas entre
  comillas simples (`'E:\mis certificados\ca.crt'`).
- **API key:** créala en ese clúster con los privilegios mínimos que usa la aplicación, igual que hace
  `docker/es-apikey.sh` con el clúster propio. Por ejemplo, desde **Kibana › Dev Tools**:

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

La respuesta trae varios campos (`id`, `name`, `api_key`, `encoded`). Copia el valor de **`encoded`** en
`ELASTICSEARCH_API_KEY`: es el que la aplicación envía en la cabecera `Authorization: ApiKey …`. También puedes crearla
en **Stack Management › API keys** con el mismo `role_descriptors`.

Si ese clúster externo ya tenía un **índice concreto** llamado `elastiflix-reloaded` (no un alias), conviértelo antes de
cargar con este comando de una sola ejecución, que lo reindexa a `elastiflix-reloaded-<AAAAMMDD-HHMMSS>` con el mapping
estricto y sustituye el índice concreto por el alias en una operación atómica:

```bash
./mvnw spring-boot:run "-Dspring-boot.run.arguments=--elastiflix.bootstrap.enabled=true --spring.main.web-application-type=none"
```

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
| `plot_256` | 11 de 40 (28 %) | 24 | 29 | 0.484–0.485 | 0.447 |
| `plot_512` | 15–16 de 40 (38–40 %) | 27–28 | 29–30 | 0.546–0.571 | 0.501–0.524 |
| `plot_1024` | 14 de 40 (35 %) | 27 | 32 | 0.528 | 0.507 |

> Medición del 4 dic 2026 con Qwen3-Embedding-0.6B en el clúster de 3 nodos de `compose.yml` (Elasticsearch 9.5.7) y
> el índice vigente `elastiflix-reloaded-20261204-202843`. Cada copia del índice (`es01` y `es02`) tiene su propio
> grafo HNSW: cuando difieren al redondear a tres decimales —o entre las cuatro corridas de `RelevanceIT` en los
> conteos—, se muestra el rango menor–mayor. Aquí 512 dimensiones encabeza el MRR en ambas copias (`0.546–0.571` frente
> a `0.528` en 1024) y queda en `0.501–0.524` de nDCG frente a `0.507` en 1024. 763 pares (consulta, película) de algún
> top 10 de las 10 configuraciones todavía no tienen juicio y cuentan como no relevantes, así que Qwen3 puede estar algo
> submedido. Aun así, en este harness queda claramente por debajo del modelo anterior (ver
> [eval/README.md](eval/README.md#medición-actual--qwen3-embedding-06b)). No es una comparación controlada: aquella
> medición usó otro modelo, en otro clúster y en otra fecha.

Las consultas se envían a TEI con la instrucción
`Instruct: Given a web search query, retrieve relevant passages that answer the query\nQuery:` delante del texto
(`\n` es un salto de línea y no hay espacio después de `Query:`); las sinopsis van tal cual, sin prefijo. La
aplicación llama a `POST /embed` de TEI en lotes de 32.

<details>
<summary>📸 Ver una página de resultados vectoriales</summary>

<img src="docs/capturas/resultados-vectorial.png" alt="Resultados de una búsqueda vectorial: cada tarjeta muestra la similitud k-NN, con los filtros a un lado" width="720">

</details>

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
RRF: `Σ 1 / (60 + posición)`. La lista fusionada se corta en `k`. Si una película no aparece en una de las dos listas,
la tarjeta lo indica con «fuera de su top `k`» y esa lista no le suma nada.

<details>
<summary>📸 Ver una página de resultados híbridos</summary>

<img src="docs/capturas/resultados-hibrida.png" alt="Resultados de una búsqueda híbrida: cada tarjeta muestra la puntuación BM25, la similitud k-NN, su posición en cada lista y la puntuación RRF" width="720">

</details>

### 📏 Qué modo conviene, según el harness

nDCG@10 del [harness de relevancia](eval/README.md): 40 consultas con juicios graduados, donde 1 significa que las
mejores películas quedaron arriba.

| Configuración | Total | es · trama | en · trama | es · título | en · título |
|---|---|---|---|---|---|
| `knn_plot_512` | **0.501–0.524** | **0.450–0.511** | 0.647 | 0.038 | 0.680 |
| `knn_plot_1024` | **0.507** | **0.491** | 0.625 | **0.079** | 0.629 |
| `rrf_title_knn256` (por defecto) | 0.306 | 0.257 | 0.265 | 0.015 | 0.867 |
| `rrf_plot_knn1024` | 0.481–0.482 | 0.345 | **0.685–0.687** | 0.034 | 0.726 |
| `bm25_title` | 0.115–0.116 | 0.000 | 0.002 | 0.000 | **0.914–0.921** |

En negrita, el mejor valor de cada columna entre estas filas. Un rango (`0.450–0.511`) es la diferencia entre las dos
copias del índice; cuando el rango de una fila contiene el mejor valor de otra, las dos van en negrita porque la
diferencia cabe en esa variación. La tabla completa, con las 10 configuraciones, está en
[eval/README.md](eval/README.md#medición-actual--qwen3-embedding-06b).

Medición del 4 dic 2026 con `RelevanceIT` y `CopySpreadIT`, con Qwen3-Embedding-0.6B sobre el índice vigente
`elastiflix-reloaded-20261204-202843` en el clúster del compose. Las configuraciones `bm25_*` y `knn_*` se evalúan con
`_rank_eval`, y las `rrf_*` con el mismo `_msearch` de dos búsquedas y la fusión `RrfFusion` de la aplicación.

- **512 y 1024 dimensiones encabezan el total:** `knn_plot_512` logra el mejor MRR en ambas copias (`0.546–0.571`
  frente a `0.528`) y entre `0.501` y `0.524` de nDCG; `knn_plot_1024` marca `0.507` en las dos copias, encuentra la
  película por su trama en ambos idiomas (`0.491` en español y `0.625` en inglés), llega a 32 aciertos en el top 10
  (`29–30` en 512), pero casi nunca resuelve un título en español (`0.079`).
- **La híbrida por defecto sirve para buscar por título en inglés** (`0.867`), pero queda en `0.306` en total.
  `rrf_plot_knn1024`, que mezcla la sinopsis, llega a `0.481–0.482` y es la mejor con tramas en inglés (`0.685–0.687`).
- **BM25 sobre el título solo sirve para buscar por título en inglés** (`0.914–0.921`); en total queda en
  `0.115–0.116`. `bm25_plot` queda en `0.303`: las sinopsis están en inglés.
- **Límites de esta medición.** 763 pares (consulta, película) que aparecen en algún top 10 de las 10 configuraciones
  aún no tienen juicio (`target/eval/pending.jsonl`): si alguna de esas películas es correcta, la medición la cuenta
  como no relevante. Los mínimos de `eval/thresholds.json` no cambiaron al recalibrar con
  `elastiflix-reloaded-20261204-202843`: ningún candidato (peor copia menos 0.05, redondeado hacia abajo) quedó por
  debajo de los mínimos vigentes.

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
  archivo; al publicar, el alias pasa a ese índice en una sola operación y el índice anterior se borra. Antes de
  importar, la carga también borra los índices `<alias>-<AAAAMMDD-HHMMSS>` que no son el vigente (restos de cargas
  anteriores); un índice que tiene otro alias nunca se borra. La página avisa cuántas películas tiene el catálogo que
  se borra. Si algo falla antes de publicar, el catálogo queda como estaba.
- **Sin catálogo:** bulk y el registro individual crean el índice con el mapping y el alias; append queda bloqueado
  (`EFX-IMP-010`) hasta que el catálogo exista.

Un catálogo de más de 25 MB se carga con un bulk (el primer archivo) y varios append. Así se carga el catálogo
completo que trae [`data/`](data/README.md), repartido en 7 partes.

| Forma | Formato |
|---|---|
| ✍️ Registro individual | Formulario con los campos del mapping (`id`, `title` y `plot` obligatorios, `plot` de al menos 40 caracteres); se revisa con las mismas reglas que un archivo y se escribe **directamente en el catálogo** |
| 🧾 `.json` | Exportación del índice (objeto con `documents` y, opcionalmente, `mapping` y `document_count`), arreglo de películas o NDJSON |
| 📊 `.csv` | UTF-8 con o sin BOM (el campo «Codificación» del formulario muestra esa única opción, «UTF-8, con o sin BOM», y no se puede cambiar), separador coma, punto y coma o tabulador, **encabezado obligatorio**; listas, objetos anidados y `enrichment` como JSON en la celda |

- **Campos obligatorios:** en los dos formatos y en los dos modos, `id`, `title` y `plot` con valor (en `.csv`, como
  columnas del encabezado); el resto es opcional. «Acerca de la demo» › «El catálogo» lo dice campo por campo, y el
  mapping completo está en
  [`elasticsearch/elastiflix-reloaded-mapping.json`](elasticsearch/elastiflix-reloaded-mapping.json).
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
  repetidos quedan en uno (los saltos de línea no se tocan) y el resultado se guarda en NFC. Si el valor cambia, se
  avisa (`EFX-ING-029`) y se conserva el texto ya normalizado. Si al recortar queda vacío, sigue la regla de vacíos y
  esta advertencia no se suma. El `id` no se toca: un espacio en él forma parte del identificador.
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
  [`data-quality/APRENDIZAJES.md`](data-quality/APRENDIZAJES.md). [`data-quality/`](data-quality/README.md) es un
  **registro histórico** de esa ronda 4, hecha sobre la versión anterior de la demo (Elasticsearch Serverless con un
  modelo de Jina): sus cifras M0–M4 no se comparan con la
  [medición actual](eval/README.md#medición-actual--qwen3-embedding-06b). El diagrama
  [`docs/operacion-catalogo.mermaid`](docs/operacion-catalogo.mermaid) muestra el ciclo que siguió esa ronda: cambios
  en `data/`, staging, medición, publicación por alias, vuelta atrás y limpieza.
- **Catálogo local.** El catálogo de `data/` se carga en tu clúster con la propia aplicación: la parte `_01` en bulk y
  las demás en append (paso 6). Los vectores se generan al cargar, con TEI.

## ⚙️ Configuración

Docker Compose lee `.env` (copiado desde `.env.example`). El servicio `es-apikey` genera `.cluster/elasticsearch.env`
con la URL (`https://localhost:<ES_PORT>`), la API key (`elastiflix-reloaded-app`) y la ruta de la CA
(`.cluster/certs/ca/ca.crt`) del clúster propio. Crea la API key **una sola vez**: en cada arranque siguiente comprueba
que la key guardada siga autenticando y, si es así, la conserva y solo reescribe la URL si cambiaste `ES_PORT`. Si la
key ya no autentica (por ejemplo, tras un reinicio desde cero), crea otra. La aplicación importa sus fuentes de menor a
mayor prioridad:

`.cluster/elasticsearch.env` < `.env` < `.env.local` < variables de entorno del proceso

Dentro del contenedor `app`, `compose.yml` monta `./.cluster` en solo lectura (para tomar `ELASTICSEARCH_API_KEY`) y
fija por entorno de proceso `ELASTICSEARCH_URL=https://es01:9200`,
`ELASTICSEARCH_CA_CERT=/app/.cluster/certs/ca/ca.crt` y `ELASTIFLIX_TEI_URL=http://tei:80`. El contenedor **no lee
`.env`**: las demás variables `ELASTIFLIX_*` toman ahí los valores por defecto de `application.yml`. Fuera de Docker
(pruebas `-Pit` o ejecución desde el IDE), la aplicación usa directamente `.cluster/elasticsearch.env` salvo que
descomentes `ELASTICSEARCH_URL` y `ELASTICSEARCH_API_KEY` en `.env` o `.env.local` para apuntar a otro clúster (paso
9). Nunca las dejes descomentadas y vacías: un valor vacío en `.env` tapa el de `.cluster/elasticsearch.env`.

**Variables de la aplicación**

| Variable | Por defecto | Qué controla |
|---|---|---|
| `ELASTICSEARCH_URL` | de `.cluster/elasticsearch.env` (obligatoria) | URL de Elasticsearch (`https://es01:9200` en el contenedor `app`; `https://localhost:9201` desde el host). Sin valor falla con `EFX-CFG-001` |
| `ELASTICSEARCH_API_KEY` | de `.cluster/elasticsearch.env` (obligatoria) | API key de Elasticsearch. Sin valor falla con `EFX-CFG-002` |
| `ELASTICSEARCH_CA_CERT` | de `.cluster/elasticsearch.env` (`.cluster/certs/ca/ca.crt`); vacía en `application.yml` | Ruta al PEM de la CA (`/app/.cluster/certs/ca/ca.crt` en el contenedor `app`). Vacía (descomentada sin valor en `.env` o `.env.local`), usa las CA de confianza de la JVM. Inválida: `EFX-CFG-007` |
| `ELASTIFLIX_INDEX_ALIAS` | `elastiflix-reloaded` | Alias del catálogo. Los índices se llaman `<alias>-<AAAAMMDD-HHMMSS>` |
| `ELASTIFLIX_TEI_URL` | `http://127.0.0.1:8085` (`http://tei:80` en `app`) | URL base de TEI. Una URL inválida detiene el arranque (`EFX-CFG-006`) |
| `ELASTIFLIX_TEI_QUERY_INSTRUCTION` | `Given a web search query, retrieve relevant passages that answer the query` | Tarea de la instrucción de cada consulta: se envía `Instruct: <tarea>\nQuery:<consulta>`. Las sinopsis van sin prefijo |
| `ELASTIFLIX_TEI_CONNECT_TIMEOUT` | `5s` | Tiempo máximo para conectar con TEI. Un valor inválido detiene el arranque (`EFX-CFG-006`) |
| `ELASTIFLIX_TEI_RESPONSE_TIMEOUT` | `30s` | Tiempo máximo de cada respuesta de TEI. Un valor inválido detiene el arranque (`EFX-CFG-006`) |
| `ELASTIFLIX_EMBEDDING_MODEL_LABEL` | `Qwen3-Embedding-0.6B` | Nombre del modelo que muestra la interfaz |
| `ELASTIFLIX_INGEST_BATCH_SIZE` | `100` | Películas por lote al cargar un archivo |
| `ELASTIFLIX_POSTER_BASE_URL` | `https://image.tmdb.org/t/p/w342` | Prefijo de las imágenes de los pósters |
| `SERVER_PORT` | `8080` | Puerto HTTP del proceso Java cuando corre fuera del contenedor |

**Variables del stack de Docker Compose (`.env`)**

| Variable | Por defecto en `.env.example` | Qué controla |
|---|---|---|
| `COMPOSE_PROFILES` | `gpu` | Perfil de TEI: `gpu` levanta `tei` (NVIDIA); `cpu` levanta `tei-cpu` (`--max-batch-tokens 2048`). No actives los dos a la vez |
| `ELASTIC_PASSWORD` | `cambia-esta-contrasena` *(cambiar)* | Contraseña del superusuario `elastic`; se graba en `elasticsearch/data/` en el primer arranque (6 caracteres o más, sin `"`, `:`, `\` ni `$`) |
| `KIBANA_PASSWORD` | `cambia-esta-contrasena` *(cambiar)* | Contraseña de `kibana_system` que `es-apikey` asigna en cada arranque (6 caracteres o más, sin `"`, `:`, `\` ni `$`) |
| `KIBANA_SECURITY_ENCRYPTION_KEY` | `cambia-esta-clave-de-cifrado-de-kibana-01` *(cambiar)* | Clave de cifrado de sesiones de Kibana (mínimo 32 caracteres) |
| `KIBANA_SAVED_OBJECTS_ENCRYPTION_KEY` | `cambia-esta-clave-de-cifrado-de-kibana-02` *(cambiar)* | Clave de cifrado de objetos guardados de Kibana (mínimo 32 caracteres) |
| `KIBANA_REPORTING_ENCRYPTION_KEY` | `cambia-esta-clave-de-cifrado-de-kibana-03` *(cambiar)* | Clave de cifrado de informes de Kibana (mínimo 32 caracteres) |
| `STACK_VERSION` | `9.5.7` | Versión de las imágenes de Elasticsearch y Kibana |
| `CLUSTER_NAME` | `elastiflix-reloaded` | Nombre del clúster de Elasticsearch |
| `LICENSE` | `basic` | Tipo de licencia autogenerada (`xpack.license.self_generated.type`) |
| `ES_PORT` | `9201` | Puerto de `127.0.0.1` publicado por `es01`; `es-apikey` lo escribe en la URL de `.cluster/elasticsearch.env` |
| `KIBANA_PORT` | `5602` | Puerto de `127.0.0.1` publicado por Kibana |
| `TEI_PORT` | `8085` | Puerto de `127.0.0.1` publicado por `tei` o `tei-cpu`. Si lo cambias, actualiza también `ELASTIFLIX_TEI_URL` en `.env` para correr la app desde el host |
| `APP_PORT` | `8080` | Puerto de `127.0.0.1` publicado por el contenedor `app` |
| `ES_MEM_LIMIT` | `3221225472` | Límite de memoria de cada nodo `es01`–`es03` (3 GiB en bytes) |
| `KB_MEM_LIMIT` | `2147483648` | Límite de memoria de Kibana (2 GiB en bytes) |

`GET /actuator/health` muestra el estado del catálogo (componente `elastiflixCatalog`: alias, índice vigente y conteo)
y el de TEI (componente `teiEmbedding`); `GET /actuator/health/liveness` es la sonda que usa Docker Compose para el
contenedor `app`.

## 🧪 Pruebas

| Comando | Qué corre | Necesita |
|---|---|---|
| `./mvnw verify` | Pruebas unitarias, de arquitectura (ArchUnit), Checkstyle y PMD | JDK 25 (ni Docker ni `.env`) |
| `./mvnw verify -Pit` | Lo anterior más las pruebas de integración y el smoke test | JDK 25 y el stack de `compose.yml` en marcha (usa `.cluster/elasticsearch.env` y TEI en `127.0.0.1:8085`, o otro clúster si lo descomentaste en `.env`) |
| `./mvnw verify -Pit -Dit.test=RelevanceIT` | Solo el [harness de relevancia](eval/README.md): evalúa las 10 configuraciones contra `eval/judgments.jsonl` (`_rank_eval` en full-text y vectorial; `_msearch` + `RrfFusion` en las híbridas, más la prueba cruzada), con los mínimos de `eval/thresholds.json` como gate | El stack en marcha y el catálogo de referencia de 6 899 películas |
| `./mvnw verify -Pit -Dit.test=CopySpreadIT -Deval.copies=true` | Mide las 10 configuraciones por separado en cada copia del índice; escribe `target/eval/copies.md`, `copies.json` y `positions.md`. Se ejecuta después de recargar el catálogo y se omite sin `-Deval.copies=true` | El stack en marcha y el catálogo de referencia; ver [Medición por copia](eval/README.md#medición-por-copia) |
| `npm test` en `src/test/browser` | Pruebas del JavaScript de las páginas con Playwright | Una instancia de la aplicación y Node.js 22+; ver [su README](src/test/browser/README.md) |
| `npm run capturas` en `src/test/browser` | Regenera las 22 capturas de `docs/capturas/`; valida archivos sin importarlos y llena el registro sin guardarlo | Stack en marcha con el catálogo de referencia (`http://localhost:8080` por defecto) y Node.js 22+; ver [Capturas](src/test/browser/README.md#capturas) |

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
| En el primer arranque los nodos no forman clúster (`master_not_discovered_exception` en `docker compose logs es01`) y `es-apikey` termina con «No se pudo asignar la contraseña de kibana_system (último HTTP 503)» | Se lanzó `docker compose up` sin `compose.bootstrap.yml` con `elasticsearch/data/` vacía | Haz `docker compose down`, borra `es01`–`es03` y `kibana` dentro de `elasticsearch/data/` (conserva `.gitkeep`) si quedaron a medias y ejecuta una vez `docker compose -f compose.yml -f compose.bootstrap.yml up -d --wait` |
| `es-apikey` falla con `elastic no autentica: ELASTIC_PASSWORD no es la del primer arranque` | `ELASTIC_PASSWORD` cambió en `.env` después de inicializar `elasticsearch/data/` | Vuelve a poner en `.env` la contraseña original del primer arranque (o cámbiala primero dentro de Elasticsearch antes de actualizar `.env`) |
| En Linux nativo un nodo o Kibana falla al escribir en `/usr/share/elasticsearch/data` o `/usr/share/kibana/data` (`AccessDeniedException` / `EACCES`) | Se arrancó un contenedor sin ejecutar antes `setup`, o se copiaron archivos a `elasticsearch/data/` como `root` sin preservar el dueño `1000:0` | Lanza `docker compose up -d --wait` para que `setup` ajuste las carpetas a `1000:0`; si copiaste archivos internos como `root`, corrige el dueño con `sudo chown -R 1000:0 elasticsearch/data/{es01,es02,es03,kibana}` |
| No deja borrar o mover subcarpetas de `elasticsearch/data/` (`Device or resource busy` o archivos bloqueados en Windows) | El stack sigue en marcha y Elasticsearch o Kibana mantienen bloqueos abiertos (`node.lock`, segmentos) | Detén primero los contenedores con `docker compose down` y repite el borrado o respaldo (conservando `elasticsearch/data/.gitkeep`) |
| Carga o indexación más lenta en Windows que sobre volúmenes de Docker | El montaje `bind` de carpetas de Windows hacia WSL2 y el análisis en tiempo real del antivirus penalizan la escritura intensiva (~193 s frente a ~141 s al cargar las 7 partes) | Es el costo esperado del montaje en carpeta; opcionalmente puedes excluir la carpeta `elasticsearch\data` del repositorio del análisis en tiempo real del antivirus |
| `curl` en Git Bash falla con error 60 de Schannel (`CRYPT_E_NO_REVOCATION_CHECK`) | Schannel intenta consultar la revocación de la CA privada `.cluster/certs/ca/ca.crt` | Añade `--ssl-no-revoke` al comando `curl` (paso 3); la firma de la CA se sigue comprobando |
| Cargar el catálogo completo en CPU falla con `EFX-EMB-005` | En `tei-cpu` un lote de 32 sinopsis tarda ~146 s y supera `ELASTIFLIX_TEI_RESPONSE_TIMEOUT` (`30s`) | Usa `tei-cpu` para buscar y para `movies-sample.json`; para cargar las 6 899 películas usa GPU (`COMPOSE_PROFILES=gpu`) |
| Un nodo o servicio termina con `Exited (137)` / `oom_kill` o no arranca por memoria virtual | Docker no dispone de ~14 GiB libres (~16 GiB con el perfil `cpu`) o `vm.max_map_count < 262144` | Asigna al menos 16 GiB de RAM a Docker Desktop / WSL2 (más con el perfil `cpu`), comprueba `vm.max_map_count ≥ 262144`, detén otros clústeres pesados y vuelve a correr `docker compose up -d --wait` |
| Fallo al publicar `9201`, `5602`, `8085` u `8080` (`port is already allocated` / `Port 8080 was already in use`) | Otro proceso —o el contenedor `app` al lanzar desde el IDE— ocupa ese puerto | Cambia `ES_PORT`, `KIBANA_PORT`, `TEI_PORT` o `APP_PORT` en `.env` y repite `docker compose up -d --wait`. `es-apikey` conserva la API key y reescribe la URL de `.cluster/elasticsearch.env` con el nuevo `ES_PORT`; si cambias `TEI_PORT`, actualiza también `ELASTIFLIX_TEI_URL` en `.env` para correr la app desde el host. Desde el IDE, haz `docker compose stop app` o usa `SERVER_PORT=8090` |
| Compose avisa `volume "elastiflix-local_tei-models" already exists but was created for project …` | El volumen del modelo tiene nombre fijo para compartir el caché de Hugging Face | No hay que hacer nada: es esperado y evita descargar `Qwen3-Embedding-0.6B` de nuevo |
| Tras reiniciar Docker o el equipo el stack aparece apagado | Ningún servicio usa `restart` automático a propósito | Vuelve a levantar con `docker compose up -d --wait` |
| No arranca con `EFX-CFG-001` o `EFX-CFG-002` | `ELASTICSEARCH_URL` o `ELASTICSEARCH_API_KEY` quedó descomentada y vacía en `.env`, o aún no existe `.cluster/elasticsearch.env` | Deja comentadas esas líneas en `.env` y levanta el stack (paso 3), o complétalas si apuntas a otro clúster (paso 9) |
| No arranca con `EFX-CFG-007` | `ELASTICSEARCH_CA_CERT` apunta a un archivo que no existe o que no es un PEM válido | Déjala comentada para usar `.cluster/certs/ca/ca.crt`, o indica una ruta PEM válida (vacía, con otro clúster, si su CA ya es de confianza de la JVM; paso 9) |
| Encabezado «Sin conexión · EFX-ES-001» | El clúster está abajo, o la URL, la API key o la CA de `.cluster/elasticsearch.env`, `.env` o `.env.local` no coinciden con él | Revisa `docker compose ps`, comprueba si `.env` o `.env.local` pisan `.cluster/elasticsearch.env` y repite el `curl` del paso 3 |
| Encabezado «Conectado · el catálogo todavía no existe» | El alias no existe todavía | Haz la primera carga (paso 6) |
| Append rechazado con `EFX-IMP-010` | Todavía no hay catálogo | Carga primero en modo bulk o guarda un registro individual |
| La búsqueda vectorial o la carga fallan con `EFX-EMB-005` | TEI no está en marcha o sigue descargando el modelo | Revisa `docker compose ps`, `http://127.0.0.1:8085/health` y el avance con `docker compose logs -f tei` (o `tei-cpu`) |
| No arranca con `EFX-CFG-006` | `ELASTIFLIX_TEI_URL` o uno de los tiempos de espera de TEI no son válidos | Corrige el valor en `.env` o en `.env.local` |
| Carga rechazada con `EFX-IMP-004` | En un clúster externo el nombre del catálogo es un índice concreto, no un alias | Conviértelo en alias con el comando de migración (paso 9) |
| `RelevanceIT` o `VectorSearchIT` fallan después de recargar el catálogo | La recarga construye grafos HNSW nuevos y cada copia del índice tiene el suyo; las métricas y posiciones aproximadas pueden cambiar | Ejecuta `./mvnw verify -Pit -Dit.test=CopySpreadIT -Deval.copies=true`; revisa `target/eval/copies.md`, `copies.json` y `positions.md`, y recalibra las expectativas con esa evidencia siguiendo [Medición por copia](eval/README.md#medición-por-copia). No bajes mínimos para ocultar una regresión |
| IntelliJ: `ClassNotFoundException` al arrancar | Compilación incremental incompleta tras un `./mvnw clean` | **Build › Rebuild Project** |
| Comandos que fallan en Windows | `cmd` o PowerShell no entienden `./mvnw`, `set -a` ni `cp`, o Git Bash convierte rutas `/…` | Usa **Git Bash** (y antepón `MSYS_NO_PATHCONV=1` a `docker` si pasas rutas internas `/…`) |

Cada error de la aplicación tiene un código `EFX-<ÁREA>-<NNN>` y explica qué pasó, la causa probable y qué hacer.

## 🏗️ Arquitectura

```mermaid
flowchart LR
  user(["👤 Navegador"])
  subgraph compose["🐳 Docker Compose · compose.yml · red interna"]
    subgraph app["☕ app (contenedor, puerto 8080)"]
      web["🌐 web<br/>Thymeleaf + Spring MVC"] --> search["🔎 search<br/>BM25 · k-NN · RRF · facetas"]
      web --> ingest["📥 ingest<br/>validación · importación"]
      search --> core["⚙️ core<br/>cliente ES · catálogo · embeddings"]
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
  host(["💻 Tu máquina<br/>curl · IDE · pruebas -Pit"])
  host -.->|"127.0.0.1:9201"| es
  host -.->|"127.0.0.1:8085"| tei
```

Las flechas continuas dentro de la red de Compose usan los nombres de servicio (`es01:9200`, `tei:80`); las
punteadas desde tu máquina usan los puertos publicados en `127.0.0.1` (`9201`, `8085`, `5602` y `8080`, configurables
con `ES_PORT`, `TEI_PORT`, `KIBANA_PORT` y `APP_PORT`).

Es una sola aplicación Spring Boot en un solo módulo de Maven, empaquetada por el `Dockerfile` (compilación con JDK 25
y ejecución en JRE 25 sin root) dentro del mismo `compose.yml` que levanta `setup` (carpetas de datos y certificados
TLS), `es01`–`es03`, `es-apikey` (`.cluster/elasticsearch.env`), `kibana` y `tei`/`tei-cpu`. `core`, `search`,
`ingest` y `web` son paquetes de `com.bigfito.elastiflix`; `ArchitectureTest` (ArchUnit) prohíbe las dependencias en
sentido contrario a las flechas (por ejemplo, que `core` use `search` o que `search` use `ingest`) y los ciclos entre
paquetes, y además impide que `web` use el cliente de Elasticsearch. El diagrama completo, con el orden de arranque
del compose y los flujos numerados de búsqueda, detalle y carga, está en
[`docs/arquitectura.mermaid`](docs/arquitectura.mermaid).

- **Lectura siempre por el alias.** Una carga bulk publica el índice nuevo con una sola llamada atómica a
  `_aliases` (`add` al nuevo y `remove_index` del anterior), así que nunca hay un momento sin catálogo.
- **Salud:** `/actuator/health` consulta el alias y su conteo (`elastiflixCatalog`) más la salud de TEI
  (`teiEmbedding`); `/actuator/health/liveness` alimenta el healthcheck del contenedor `app`.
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
├── 🐳 compose.yml · compose.bootstrap.yml   stack completo (ES 3 nodos, Kibana, TEI GPU/CPU y app) y primer arranque
├── 🐳 Dockerfile · .dockerignore            build multi-etapa de la app (JDK 25 → JRE 25 sin root)
├── 🔧 docker/                               setup.sh (carpetas de datos, CA y certificados TLS) y es-apikey.sh (kibana_system y API key)
├── 🔐 .cluster/                             generada (fuera de Git): certs/ y elasticsearch.env
├── 🔑 .env.example                          plantilla de variables de la app y del stack de Compose (cópiala como .env)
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
├── 🧼 data-quality/                       registro histórico de la ronda 4 de calidad (demo anterior)
├── 🗄️  elasticsearch/                       mapping del índice, fixtures/ de ejemplo y data/ (datos locales de es01–es03 y kibana, fuera de Git salvo .gitkeep)
├── 🧹 config/                              reglas de Checkstyle y PMD
├── 📚 docs/                                convenciones de código · arquitectura · operación del catálogo · capturas
└── 🎨 design/                              mockups y tokens de diseño
```

El código fuente, sus comentarios y los logs están en español; los identificadores, en inglés.

## 🧰 Stack

| | Componente | Versión |
|---|---|---|
| ☕ | Java (LTS) | 25 |
| 🍃 | Spring Boot | 4.2.0 |
| 📦 | Maven (Maven Wrapper) | 3.10.2 |
| 🖼️ | Thymeleaf | 3.1.7 |
| 🗄️ | Elasticsearch | 9.5.7 (3 nodos, licencia `basic`, TLS, en Docker Compose) |
| 📊 | Kibana | 9.5.7 (en Docker Compose) |
| 🔍 | Cliente Java de Elasticsearch | 9.5.6 (gestionado por Spring Boot) |
| 🧩 | Jackson 3 (`Jackson3JsonpMapper`) | 3.1.8 |
| 🧠 | Qwen3-Embedding-0.6B, servido por Text Embeddings Inference (TEI) | TEI 1.10.1 en Docker Compose (`gpu` o `cpu`) |
| 🐳 | Docker Compose | Stack unificado (`setup`, `es01`–`es03`, `es-apikey`, `kibana`, `tei`/`tei-cpu`, `app`) |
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
la usa una persona a la vez. Los secretos y el índice de seguridad van solo en `.cluster/` (llaves TLS y API key
generadas), `elasticsearch/data/`, `.env` o `.env.local`, en tu máquina; nunca en Git, la imagen de Docker, el código,
el YAML, las pruebas ni los logs.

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
| Acerca de la demo `GET /acerca` | ![Acerca de la demo](docs/capturas/acerca.png) | ![Acerca de la demo (EN)](docs/capturas/acerca-en.png) |
| Ruta desconocida | ![Ruta desconocida](docs/capturas/no-encontrada.png) | ![Ruta desconocida (EN)](docs/capturas/no-encontrada-en.png) |

## 🧠 Glosario

| Término | Qué significa aquí |
|---|---|
| **Embedding (vector)** | Lista de números que representa el significado de un texto. Textos con significado parecido quedan cerca. Aquí lo genera Qwen3-Embedding-0.6B: 1024 números por sinopsis o consulta |
| **Similitud coseno** | Mide el ángulo entre dos vectores: 1 si apuntan igual, 0 si no tienen relación. La aplicación la muestra como `(1 + coseno) / 2`, entre 0 y 1 |
| **BM25** | Algoritmo de puntuación léxica por defecto de Elasticsearch: premia los términos de la consulta que aparecen en el campo y son raros en el catálogo, y ajusta por la longitud del campo |
| **k-NN frente a búsqueda exacta** | k-NN (k vecinos más cercanos) devuelve los `k` vectores más próximos. La búsqueda exacta compara contra todos los documentos; la aproximada, que usa esta demo, recorre un grafo y es mucho más rápida, a cambio de poder saltarse algún vecino |
| **HNSW** | *Hierarchical Navigable Small World*: el grafo por capas que Elasticsearch construye para la búsqueda aproximada. Cada copia del índice construye el suyo, por eso los resultados pueden variar un poco entre copias |
| **`num_candidates`** | Cuántos candidatos revisa cada shard en el grafo antes de quedarse con los `k` mejores. Más candidatos: más precisión y más latencia |
| **Truncado Matryoshka** | Quedarse con los primeros 256 o 512 números del vector de 1024 y renormalizarlo. Funciona porque el modelo se entrenó para concentrar la información al principio del vector |
| **RRF** | *Reciprocal Rank Fusion*: fusiona listas por posición, no por puntuación. Cada lista suma `1 / (60 + posición)`; una película ausente de una lista no suma nada de esa lista |
| **Alias frente a índice concreto** | Un índice concreto guarda los documentos; un alias es un nombre que apunta a uno o más índices. La demo siempre lee por el alias `elastiflix-reloaded` y una carga bulk lo cambia de índice en una sola operación |
| **Mapping y `dynamic: strict`** | El mapping declara cada campo y su tipo. Con `dynamic: strict`, Elasticsearch rechaza un documento con un campo no declarado en lugar de agregarlo |
| **Shard, primaria y réplica («copia»)** | Un índice se divide en shards; cada shard tiene una copia primaria y puede tener réplicas en otros nodos. Este README llama «copia» a cada una: el catálogo tiene una primaria y una réplica en nodos distintos (en la medición actual, `es01` y `es02`) |
| **MRR@10** | *Mean Reciprocal Rank*: promedio de `1 / posición` de la primera película correcta dentro del top 10 (0 si no aparece). Mide qué tan arriba sale la primera respuesta buena |
| **nDCG@10** | *Normalized Discounted Cumulative Gain*: compara el top 10 con el orden ideal según juicios graduados, castigando las películas buenas que quedan abajo. 1 es el orden perfecto |
| **Perfil de Docker Compose** | Etiqueta que activa servicios opcionales. Aquí `gpu` levanta `tei` y `cpu` levanta `tei-cpu`; se elige con `COMPOSE_PROFILES` |
| **Bind mount frente a volumen con nombre** | Un bind mount monta una carpeta de tu máquina (`elasticsearch/data/`) dentro del contenedor; un volumen con nombre lo gestiona Docker (`elastiflix-local_tei-models`) |
| **Healthcheck frente a liveness** | El healthcheck es la orden que Docker ejecuta para marcar un contenedor como `healthy`. En `app` esa orden consulta `/actuator/health/liveness`, que solo dice si el proceso Java está vivo, no si Elasticsearch o TEI responden |
| **Valor `encoded` de una API key** | Al crear una API key, Elasticsearch devuelve `id`, `api_key` y `encoded` (los dos primeros unidos y en Base64). La cabecera `Authorization: ApiKey <encoded>` y `ELASTICSEARCH_API_KEY` usan ese valor |

## 📖 Documentación

| Documento | Para qué |
|---|---|
| 🏗️ [`docs/arquitectura.mermaid`](docs/arquitectura.mermaid) | Arquitectura y flujos numerados de búsqueda, detalle y carga |
| 🔁 [`docs/operacion-catalogo.mermaid`](docs/operacion-catalogo.mermaid) | Ciclo que siguió la ronda 4 de calidad: staging, medición, publicación por alias y vuelta atrás |
| 📐 [`docs/convenciones-java.md`](docs/convenciones-java.md) | Cómo está escrito el código y qué verifica el build |
| 🗄️ [`elasticsearch/elastiflix-reloaded-mapping.json`](elasticsearch/elastiflix-reloaded-mapping.json) | Mapping del índice: 34 campos, estricto (`dynamic: strict`), analizador `english` en `plot` y `overview` |
| 🎯 [`eval/README.md`](eval/README.md) | Harness de relevancia: consultas, escala de juicios, métricas y cómo correrlo |
| 🎞️ [`data/README.md`](data/README.md) | Catálogo completo en 7 partes: cómo cargarlo y su formato |
| 🧼 [`data-quality/APRENDIZAJES.md`](data-quality/APRENDIZAJES.md) | Registro histórico de la ronda 4 de calidad del catálogo (noviembre de 2026), hecha sobre la versión anterior de la demo (Elasticsearch Serverless con un modelo de Jina): qué se corrigió, con qué fuentes y qué quedó abierto. Sus cifras M0–M4 no se comparan con la [medición actual](eval/README.md#medición-actual--qwen3-embedding-06b) |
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
  cada página y en «Acerca de la demo» › «Créditos y aviso de uso», que también trae el aviso de fines académicos.
- **[Wikipedia en inglés](https://en.wikipedia.org/)**: sinopsis de las películas cuya etiqueta `enrichment.plot` es
  `wikipedia_plot_AAAA-MM-DD`. Son extractos de la sección de trama, de 3 000 caracteres como máximo y con los
  espacios normalizados; el artículo y la revisión de cada una están en
  [`data-quality/fuentes/plot-fuentes.tsv`](data-quality/fuentes/plot-fuentes.tsv) (cada revisión se abre en
  `https://en.wikipedia.org/w/index.php?oldid=<revid>`). Las demás sinopsis son el overview de TMDB
  (`tmdb_overview`) o de origen sin verificar (`unverified`); ver
  [Procedencia del catálogo](#-procedencia-del-catálogo). El contenido de Wikipedia se publica bajo la licencia
  [Creative Commons Atribución-CompartirIgual 4.0](https://creativecommons.org/licenses/by-sa/4.0/deed.es).

Los nombres, marcas, pósters y textos pertenecen a sus respectivos titulares. Este proyecto no está afiliado ni
avalado por TMDB ni por Wikipedia.

---

<div align="center">

Hecho con ☕ y 🍿

</div>
