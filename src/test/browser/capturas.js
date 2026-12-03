// Regenera las 22 capturas documentadas sin importar archivos ni guardar registros.
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const { chromium } = require('playwright');
const { BASE_URL } = require('./page');

const ROOT = path.resolve(__dirname, '../../..');
const OUTPUT = path.join(ROOT, 'docs', 'capturas');
const TEMP = path.join(ROOT, 'target', 'capturas-tmp');
const VALID_CSV = path.join(ROOT, 'data', 'elastiflix-reloaded_01.csv');
const INVALID_CSV = path.join(TEMP, 'peliculas-nuevas.csv');
const jobs = new Set();

function route(pathname, lang, parameters = {}) {
  const url = new URL(BASE_URL);
  url.pathname = pathname;
  url.searchParams.set('lang', lang);
  Object.entries(parameters).forEach(([key, value]) => url.searchParams.set(key, value));
  return url.toString();
}

async function ready(page) {
  await page.evaluate(() => document.fonts.ready);
  await page.waitForFunction(() => Array.from(document.images).every((image) => image.complete));
}

async function capture(page, name, url, lang, status = 200, navigate = true) {
  if (navigate) {
    const response = await page.goto(url, { waitUntil: 'load' });
    assert.equal(response.status(), status, `${name}: HTTP ${response.status()}`);
  }
  await ready(page);
  const body = await page.locator('body').innerText();
  assert.ok(body.includes(lang === 'es' ? 'Conectado · Elasticsearch' : 'Connected · Elasticsearch'), name);
  assert.doesNotMatch(body, /Serverless|jina-embeddings|ELASTICSEARCH_API_KEY|ApiKey|[A-Z]:\\Users\\/i, name);
  await page.screenshot({ path: path.join(OUTPUT, name + '.png'), fullPage: true });
  console.log(JSON.stringify({ capture: name, lang, status, url }));
}

async function cancel(page) {
  for (const job of jobs) {
    const response = await page.request.post(new URL(`/cargar/trabajos/${job}/cancelar`, BASE_URL).toString());
    assert.equal(response.status(), 200, `cancelar ${job}: HTTP ${response.status()}`);
    console.log(JSON.stringify({ cancelled: job, status: response.status() }));
    jobs.delete(job);
  }
}

async function validateCsv(page, lang, valid) {
  const file = valid ? VALID_CSV : INVALID_CSV;
  await page.goto(route('/cargar', lang));
  await page.click('#tab-csv');
  await page.setInputFiles('#archivo', file);
  await page.waitForFunction(() => !document.querySelector('#file-submit').disabled);
  const uploaded = page.waitForResponse((response) =>
    new URL(response.url()).pathname === '/cargar/archivo' && response.request().method() === 'POST');
  await page.click('#file-submit');
  const response = await uploaded;
  assert.equal(response.status(), 200);
  const job = (await response.json()).jobId;
  assert.ok(job, 'El servidor no devolvió jobId');
  jobs.add(job);
  if (valid) {
    await page.waitForFunction(() => !document.querySelector('#job-import').disabled, null, { timeout: 120000 });
  } else {
    await page.locator('#job-stopped').waitFor({ state: 'visible', timeout: 120000 });
  }
  await ready(page);
  const name = `cargar-csv-${valid ? 'valido' : 'invalido'}${lang === 'en' ? '-en' : ''}`;
  const body = await page.locator('body').innerText();
  assert.ok(body.includes(lang === 'es' ? 'Conectado · Elasticsearch' : 'Connected · Elasticsearch'), name);
  assert.doesNotMatch(body, /Serverless|jina-embeddings|ELASTICSEARCH_API_KEY|ApiKey|[A-Z]:\\Users\\/i, name);
  await page.screenshot({ path: path.join(OUTPUT, name + '.png'), fullPage: true });
  console.log(JSON.stringify({ capture: name, lang, status: 200, job, validated: true, imported: false }));
  await page.request.post(new URL(`/cargar/trabajos/${job}/cancelar`, BASE_URL).toString())
    .then((cancelled) => assert.equal(cancelled.status(), 200));
  jobs.delete(job);
  console.log(JSON.stringify({ cancelled: job, status: 200 }));
}

async function singleRecord(page, lang) {
  const values = {
    id: '990000999', title: lang === 'es' ? 'Película de demostración' : 'Demonstration movie',
    original_title: 'Demo movie', original_language: 'en',
    plot: 'A demonstration movie with a complete plot used only to show the form; it is never saved.',
    overview: 'A safe example for the current interface.', tagline: 'Documentation in action',
    genres: 'Drama, Adventure', keywords: 'demo, documentation', rating: 'PG',
    release_date: '2026-12-02', runtime: '100', status: 'Released', popularity: '10.5',
    vote_average: '8.0', vote_count: '100', user_score: '80', budget: '1000000', revenue: '2000000',
    cast: 'Alex Example, Sam Example', production_companies: 'Example Studio',
    production_countries: 'United States', spoken_languages: 'English, Español',
    poster_path: '/demo-poster.jpg', backdrop_path: '/demo-backdrop.jpg', homepage: 'https://example.com',
  };
  await page.goto(route('/cargar', lang));
  for (const [name, value] of Object.entries(values)) {
    const field = page.locator(`#panel-single [name="${name}"]`);
    if (await field.evaluate((element) => element.tagName === 'SELECT')) {
      await field.selectOption(value);
    } else {
      await field.fill(value);
    }
  }
  await capture(page, `cargar-registro${lang === 'en' ? '-en' : ''}`, page.url(), lang, 200, false);
}

async function main() {
  assert.ok(fs.existsSync(VALID_CSV), VALID_CSV);
  fs.mkdirSync(OUTPUT, { recursive: true });
  fs.mkdirSync(TEMP, { recursive: true });
  fs.writeFileSync(INVALID_CSV,
    'id,title,plot,release_date,rating,genres,director\n'
    + '990001001,Película de prueba,"Una sinopsis suficientemente larga para validar el formulario completo",2026-12-02,PG,Drama,Director desconocido\n'
    + '990001002,Segunda película,"Otra sinopsis de prueba con más de cuarenta caracteres para validar",2026-12-03,PG,Comedy,Otro director\n',
    'utf8');

  const browser = await chromium.launch();
  let page;
  try {
    page = await browser.newPage({ viewport: { width: 1440, height: 900 } });
    for (const lang of ['es', 'en']) {
      const suffix = lang === 'en' ? '-en' : '';
      await capture(page, 'inicio' + suffix, route('/', lang), lang);
      await capture(page, 'resultados-fulltext' + suffix, route('/buscar', lang, {
        q: 'dark knight', modo: 'fulltext', tipo: 'match', campo: 'title', operador: 'or',
        vector: 'plot_256', k: '100', candidatos: '200', pagina: '1', tamano: '25',
      }), lang);
      await capture(page, 'resultados-vectorial' + suffix, route('/buscar', lang, {
        q: lang === 'es' ? 'un barco de lujo choca con un iceberg en su viaje inaugural'
          : 'a luxury liner hits an iceberg on its maiden voyage',
        modo: 'vectorial', tipo: 'match', campo: 'title', operador: 'or', vector: 'plot_1024',
        k: '100', candidatos: '200', pagina: '1', tamano: '25',
      }), lang);
      const hybrid = {
        q: lang === 'es' ? 'titanic historia de amor en un barco que se hunde'
          : 'titanic love story on a sinking ship',
        modo: 'hibrida', tipo: 'match', campo: 'title', operador: 'or', vector: 'plot_256',
        k: '100', candidatos: '200', pagina: '1', tamano: '25',
      };
      await capture(page, 'resultados-hibrida' + suffix, route('/buscar', lang, hybrid), lang);
      await capture(page, 'detalle' + suffix, route('/pelicula/597', lang, hybrid), lang);
      await capture(page, 'detalle-sin-busqueda' + suffix, route('/pelicula/597', lang), lang, 400);
      await singleRecord(page, lang);
      await validateCsv(page, lang, true);
      await validateCsv(page, lang, false);
      await capture(page, 'acerca' + suffix, route('/acerca', lang), lang);
      await capture(page, 'no-encontrada' + suffix, route('/ruta-que-no-existe', lang), lang, 404);
    }
    await cancel(page);
  } finally {
    await cancel(page).catch(() => undefined);
    await browser.close();
  }
}

main().catch((error) => {
  console.error(error);
  process.exitCode = 1;
});
