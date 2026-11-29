# Államvizsga alkalmazás

Magyar nyelvű üzleti nyilvántartó és elemző alkalmazás: bevételek, költségek, termékek, éves célok, exportok és AI-alapú havi elemzés.

A felület a `Wesite` mappában található HTML/CSS/JavaScript alkalmazás. A `security` mappa Java 17 / Spring Boot 3.5 backendet tartalmaz PostgreSQL adatbázissal és saját JWT-hitelesítéssel.

## Telepítés

A telepítés részletes lépései és a szükséges környezeti változók: [Telepítési útmutató](docs/TELEPITES.md).

- Frontend: GitHub Pages, `.github/workflows/pages.yml`.
- Backend: Render Free, `render.yaml` és `security/Dockerfile`.
- Adatbázis: Supabase PostgreSQL, Session pooler kapcsolattal.
- AI: OpenRouter; alapértelmezett modell `openrouter/free`.
- Regisztrációs és jelszó-visszaállító levél: Brevo HTTPS API.

## Helyi indítás

1. Telepíts Java 17-et és PostgreSQL-t. Hozz létre egy `jwt_security` adatbázist.
2. A `security/.env.example` alapján állítsd be a környezeti változókat az IDE-ben. Az `.env` fájlokat a Spring Boot nem tölti be automatikusan. Alternatívaként a `security/application-local.properties` fájlban add meg ugyanazokat a változóneveket `KULCS=érték` formában; ez a fájl Gitből ki van zárva.
3. A `security` könyvtárban futtasd: `./mvnw spring-boot:run` (Windows: `.\mvnw.cmd spring-boot:run`).
4. A `Wesite` könyvtárat szolgáld ki HTTP-n, például `python -m http.server 5500 --directory Wesite` paranccsal a projekt gyökeréből. Nyisd meg: `http://localhost:5500/login.html`.

A `Wesite/config.js` helyi fejlesztéskor `http://localhost:8080` címet használ. A nyilvános build ezt automatikusan lecseréli a GitHub `API_BASE_URL` változójára. Más helyi frontendport használatakor a `FRONTEND_URL` és a `CORS_ALLOWED_ORIGINS` értékét is frissítsd.

Az OpenRouter és a Brevo kulcsa nélkül a backend elindulhat, de az AI, illetve a levélküldést igénylő műveletek érthető hibaüzenettel leállnak. A `JWT_SECRET` és az adatbázis beállítása kötelező. Helyi Ollamához állítsd `AI_PROVIDER=ollama` értékre a szolgáltatót; a modell ekkor `qwen3:8b`.

## Ellenőrzés

`security` könyvtárból: `./mvnw verify`. Az API-adapterek és JWT tesztjei külső szolgáltatások nélkül futnak, helyi HTTP-tesztszerverrel.

A PostgreSQL-integrációs tesztekhez külön, üres tesztadatbázist állíts be a `SPRING_DATASOURCE_*` változókkal, és add meg a `RUN_DATABASE_TESTS=true` értéket. Ne használd az éles adatbázist: a tesztek felhasználókat és üzleti adatokat hoznak létre. A GitHub Actions automatikusan külön PostgreSQL-konténerrel futtatja ezeket a teszteket is.

A frontend publikációs csomagja: `API_BASE_URL=https://sajat-backend.onrender.com node scripts/build-pages.mjs` (PowerShellben előbb `$env:API_BASE_URL='https://sajat-backend.onrender.com'`). A kimenet a Gitből kizárt `.deploy/pages` könyvtár.

## Licenc

A projekt licencét a [LICENSE](LICENSE) tartalmazza.
