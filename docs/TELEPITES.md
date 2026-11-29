# Telepítés GitHub Pages, Render és Supabase szolgáltatásokra

A tervezett új repó `BekeRoland/Allamvizsga-demo`. A várható frontendcím `https://bekeroland.github.io/Allamvizsga-demo`; ez csak a Pages sikeres telepítése után válik elérhetővé. Más repónév esetén a beállításokban a tényleges címet használd.

## 1. Korábbi titkok cseréje és tiszta repó

A korábbi Git-előzményekben adatbázis- és Gmail-jelszó, valamint JWT-aláíró kulcs szerepelt. A forrásból eltávolított értékeket ne használd újra: vond vissza a régi Gmail-alkalmazásjelszót, cseréld az érintett adatbázis-jelszót, és generálj új JWT-kulcsot. A régi Git-előzményeket ne töltsd fel az új nyilvános repóba.

A `node scripts/prepare-repository.mjs` ellenőrzött fájllistából új forrásmásolatot készít a `.deploy/github-upload` könyvtárba, `.git` előzmények, IDE-fájlok, buildkimenetek, helyi titkok és kísérleti frontend nélkül. A meglévő munkakönyvtárat nem törli és nem írja át. Ebből a másolatból készüljön az új repó első commitja. A script újrafuttatáskor nem ír felül létező célkönyvtárat.

## 2. Supabase adatbázis

Hozz létre egy ingyenes projektet, lehetőleg a Renderhez közeli európai régióban. Állíts be új, erős adatbázis-jelszót. A Connect ablakban válaszd a **Session pooler** módot, és másold ki a tényleges hostot és felhasználónevet. Az adatbázis neve jellemzően `postgres`, a port `5432`.

```text
SPRING_DATASOURCE_URL=jdbc:postgresql://A_TENYLEGES_POOLER_HOST:5432/postgres?sslmode=require&currentSchema=app
SPRING_DATASOURCE_USERNAME=postgres.A_PROJEKT_AZONOSITOJA
SPRING_DATASOURCE_PASSWORD=az-uj-adatbazis-jelszo
```

Ez adatbázis-jelszó, nem Supabase anon/publishable/service-role API-kulcs. A jelszó külön változóba kerül, ezért ne írd bele a JDBC URL-be. Az SSL `require` titkosít; teljes tanúsítvány-ellenőrzéshez a Supabase CA-tanúsítványával `verify-full` mód állítható be.

Az alkalmazás saját Spring Security hitelesítést használ és JDBC-n keresztül éri el az adatbázist. Az `app` sémát a backend indítása előtt hozd létre; a `currentSchema=app` paraméter ebbe irányítja a Hibernate tábláit. A demó Supabase-projektjében ez már elkészült, és a jogosultságokat ellenőriztük. Másik projekt előkészítéséhez:

```sql
create schema if not exists app authorization postgres;
revoke all on schema app from public, anon, authenticated, service_role;
alter default privileges for role postgres in schema app revoke all on tables from public, anon, authenticated, service_role;
alter default privileges for role postgres in schema app revoke all on sequences from public, anon, authenticated, service_role;
alter default privileges for role postgres in schema app revoke all on functions from public, anon, authenticated, service_role;
```

Az `app` sémát ne add a Data API exposed schemas listájához. A Supabase API-szerepkörei nem használhatják ezt a sémát; a backend adatbázis-felhasználója létrehozhatja és kezelheti a táblákat. A **Data API** ezenfelül kikapcsolható, mert az alkalmazás nem használja. Ne add a Supabase kulcsait a frontendhez. [Supabase API-védelem](https://supabase.com/docs/guides/api/securing-your-api)

Üres adatbázisban a Hibernate `update` beállítása létrehozza a táblákat. A helyi adatok nem kerülnek át automatikusan: előbb csak tesztadatokkal ellenőrizd a rendszert. Meglévő adatok átvitele külön export/import és mentés után történjen. Az AI-eredmény szövege a felhőben PostgreSQL TEXT; egy esetleges régi OID-alapú AI-tábla nem migrálható pusztán a konfiguráció átírásával.

Az ingyenes Supabase projekt egy hét inaktivitás után szünetelhet; bemutató előtt ellenőrizd az állapotát.

## 3. OpenRouter

Hozz létre API-kulcsot az OpenRouter fiókodban. A Render titkos környezeti változója legyen `OPENROUTER_API_KEY`. A modell alapértelmezése `OPENROUTER_MODEL=openrouter/free`; később kipróbált, JSON-választ támogató `:free` modellre cserélhető.

Az AI-kérés a backendről indul. A havi összesítések és termékadatok a kiválasztott AI-szolgáltatóhoz kerülnek, ezért a nyilvános demóban használj kitalált üzleti adatokat. A szolgáltató kulcsát soha ne tedd GitHub-változóba a frontend build számára.

A 429-es kvóta/kapacitáshibára a rendszer hibaüzenetet ad; nem ismétli automatikusan a drága kérést. Változatlan adatoknál a mentett elemzést újrahasznosítja. Az alapértelmezett ingyenes modell nem jelent garantált rendelkezésre állást vagy magyar nyelvi minőséget: valós kulccsal külön próba szükséges.

## 4. Brevo levélküldés saját domain nélkül

Hozz létre ingyenes Brevo-fiókot, ellenőrizd a feladó email-címét, és aktiváld a tranzakciós levélküldést, ha a fiók ezt kéri. A feladónak a saját, ellenőrzött címedet használd. A Brevo az ingyenes levelezőhöz tartozó feladói címet a kézbesítéshez `brevosend.com` domainre írhatja át; a kézbesíthetőséget tényleges levéllel ellenőrizni kell.

```text
BREVO_API_KEY=az-api-kulcs
MAIL_FROM=az-ellenorzott-felado-cimed
MAIL_FROM_NAME=Allamvizsga
```

API-kulcs szükséges, nem SMTP-kulcs. A backend HTTPS-en küldi a leveleket, így a Render Free SMTP-porttiltása nem akadályozza. Saját domain hiányában a Brevo fiók tényleges küldési jogosultsága és ellenőrzött feladója a következő ellenőrzési pont; sikertelen küldésnél a regisztráció visszagörgeti az adatbázis-módosításokat.

## 5. Render backend

A GitHub-forrás feltöltése után a Renderben válaszd a **New → Blueprint** lehetőséget és az új repót. A gyökérben lévő `render.yaml` egyetlen Free Docker webszolgáltatást ír le; nem hoz létre fizetős adatbázist.

Add meg az adatbázis-, OpenRouter- és Brevo-változókat, valamint:

| Változó | Érték |
| --- | --- |
| `JWT_SECRET` | A Blueprint automatikusan generálja a Renderen |
| `FRONTEND_URL` | `https://bekeroland.github.io/Allamvizsga-demo` |
| `CORS_ALLOWED_ORIGINS` | `https://bekeroland.github.io` |

A `FRONTEND_URL` tartalmazza a repó útvonalát, a CORS-origin nem. A Blueprint ezeket is beállítja; más repónév vagy egyéni domain esetén módosítsd őket. A Render által generált JWT-kulcsot ne commitold és ne küldd el chatben.

A backend a Render által megadott `PORT` értékét használja. A `/health` az alkalmazás elindulását jelzi; nem ellenőrzi az AI, email vagy az adatbázis aktuális elérhetőségét. Az első indítás után ellenőrizd a Render naplóját és a `https://TENYLEGES_BACKEND.onrender.com/health` címet. Free csomagon inaktivitás után hidegindítás történhet; a vizsga előtt nyisd meg a demót.

## 6. GitHub Pages

A repóban:

1. **Settings → Pages → Source: GitHub Actions**.
2. **Settings → Secrets and variables → Actions → Variables** alatt hozz létre `API_BASE_URL` nevű repository változót, a tényleges HTTPS-backendcím értékével, pl. `https://sajat-backend.onrender.com`. Ez nyilvános cím, nem titok.
3. Az **Actions → Deploy frontend to GitHub Pages → Run workflow** paranccsal indítsd a publikálást.

A workflow kizárólag a szükséges frontendfájlokat másolja a Pages-csomagba. Az első push során a Pages-job hibát jelezhet, amíg az `API_BASE_URL` és a Pages-forrás nincs beállítva; ezután kézzel újrafuttatható. A backend ellenőrzése külön workflow.

## 7. Éles próba

- Az új URL-en megjelenik a bejelentkezési felület, és nincs localhost-kérés a böngészőben.
- Regisztráció után pontosan egy megerősítő levél érkezik, helyes Pages-linkkel.
- A megerősítő link megnyitása után működik a belépés.
- Rögzíthető bevétel és költség, és újratöltés után is megmaradnak.
- Az AI-frissítés magyar, feldolgozható választ ad; a változatlan adatok újbóli elemzése a mentett eredményt adja.
- Működik az elfelejtett jelszó és a jelszócsere; a régi jelszóval már nem lehet belépni.
- A profilkép, termékek és exportok is működnek a nyilvános URL-ről.

## Hivatalos források

- [Supabase PostgreSQL csatlakozás](https://supabase.com/docs/guides/database/connecting-to-postgres)
- [Supabase díjcsomagok](https://supabase.com/pricing)
- [Render Free korlátok](https://render.com/docs/free)
- [GitHub Pages publikálás](https://docs.github.com/en/pages/getting-started-with-github-pages/configuring-a-publishing-source-for-your-github-pages-site)
- [OpenRouter ingyenes modellek](https://openrouter.ai/collections/free-models/)
- [Brevo HTTPS levélküldés](https://developers.brevo.com/docs/send-a-transactional-email)
- [Brevo feladói domain kezelése](https://help.brevo.com/hc/en-us/articles/16045394674066-Troubleshooting-Domain-authentication)
