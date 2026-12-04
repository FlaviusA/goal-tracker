# Testare

Acest document descrie scenariile de testare inițiale, datele de probă folosite, rezultatele obținute și erorile sau limitările identificate.

Testarea s-a făcut pe trei niveluri:

1. **Teste unitare automate**, pentru logica de calcul (statistici, durata sesiunilor).
2. **Teste de integrare automate** ale API-ului. Cererile HTTP trec prin tot lanțul: securitate, controller, serviciu, repository și bază de date H2.
3. **Testare end-to-end în browser** a interfeței, cu frontend-ul și backend-ul pornite și baza de date în mod fișier. Pașii au fost automatizați cu Playwright (Chrome headless) și verificați prin capturi de ecran.

## Rulare

```bash
cd backend
./mvnw test
```

Testele automate folosesc o bază de date H2 în memorie (`src/test/resources/application.properties`), creată de aceleași migrări Flyway ca în aplicație. Datele demonstrative sunt dezactivate. Fiecare test își creează propriul utilizator, cu email unic, deci testele sunt independente între ele.

## Date de probă

### Contul demonstrativ

La prima pornire, cu baza de date goală, `DemoDataSeeder` creează contul **demo@goaltracker.ro / demo1234**. Datele sunt relative la data curentă, ca dashboard-ul și statisticile să arate mereu activitate recentă:

| Obiectiv | Task-uri | Detalii |
|---|---|---|
| Licență | 6 (4 finalizate) | „Scrie capitolul 2” este în lucru, are termen azi și 2 sesiuni (70 + 50 min) |
| Engleză B2 | 5 (3 finalizate) | „Eseu Writing Part 1” are termenul acum 2 zile, deci este **întârziat** |
| Alergare 10 km | 3 (2 finalizate) | |

Task-urile finalizate sunt distribuite în ultimele 4 luni, cu sesiuni de lucru în zilele dinaintea finalizării, așa că graficele lunare și anuale au date.

### Date folosite în testele automate

- Utilizatori: `user-<UUID>@test.ro`, parola `parola123`.
- Obiectiv „Licență”, cu termen `2027-06-30`; task-urile „Scrie capitolul 1” (HIGH, 240 min) și „Bibliografie” (60 min).
- Valori invalide: titlu gol sau de 201 caractere, dată `31-12-2026`, JSON malformat, `estimatedMinutes: 0`, `priority: "URGENT"`, `minutes: 2000`, `startedAt` în anul 2999, `month=13`, id non-numeric.
- Pentru calculul statisticilor: 5 task-uri finalizate și 5 sesiuni, inclusiv cazuri la limită (ultima secundă din noiembrie, prima secundă din decembrie, alt an, task fără estimare).

## Scenarii și rezultate: teste automate

**Rezultat la ultima rulare (04.12.2026): 23 de teste, 0 eșecuri, 0 erori, `BUILD SUCCESS` (aproximativ 4,5 s).**

### Teste unitare: `StatsCalculatorTest` (6)

| # | Scenariu | Rezultat așteptat | Rezultat |
|---|---|---|---|
| U1 | Statistici pentru noiembrie 2026 | 3 task-uri, 195 min lucrate, 180 min estimate (estimarea lipsă = 0), 225 min reale; datele din decembrie și din 2025 sunt ignorate | ✅ |
| U2 | Defalcare pe zile | 30 de zile; pe 3 noiembrie: 2 task-uri și 95 min | ✅ |
| U3 | Lună fără activitate (februarie) | toate valorile 0, 28 de zile | ✅ |
| U4 | Statistici anuale 2026 | 12 luni; noiembrie: 3 task-uri, decembrie: 1; totaluri 4 / 295 / 270 / 325 | ✅ |
| U5 | Totalul anual este egal cu suma lunilor | egalitate | ✅ |
| U6 | Liste goale | valori 0, fără excepții | ✅ |

### Teste unitare: `TimeEntryTest` (3)

| # | Scenariu | Rezultat așteptat | Rezultat |
|---|---|---|---|
| U7 | Oprire după 24 min 31 s | 25 min (rotunjire) | ✅ |
| U8 | Oprire după 5 s | 1 min (minimum) | ✅ |
| U9 | Sesiune manuală de 45 min | `endedAt = startedAt + 45 min`, `manual = true` | ✅ |

### Teste de integrare: `ApiIntegrationTest` (14)

| # | Scenariu | Rezultat așteptat | Rezultat |
|---|---|---|---|
| I1 | Înregistrare, login, `GET /api/me` | 201 cu token; 200; emailul corect | ✅ |
| I2 | Înregistrare cu email existent (scris cu majuscule) | 409 „Există deja un cont cu acest email” | ✅ |
| I3 | Înregistrare cu email invalid și parolă scurtă | 400 cu `fieldErrors.email` și `fieldErrors.password` | ✅ |
| I4 | Login cu parolă greșită | 401, mesaj generic „Email sau parolă incorectă” | ✅ |
| I5 | Endpoint protejat fără token sau cu token fals | 401 JSON | ✅ |
| I6 | **Flux complet:** obiectiv → 2 task-uri → start cronometru → al doilea start (409) → stop → al doilea stop (409) → 45 min manual → finalizare → progres 50% → statistici lunare și anuale | toate codurile și valorile corecte: timp real 46 min, `tasksCompleted = 1`, estimat 240 | ✅ |
| I7 | Finalizarea unui task cu cronometrul pornit | cronometrul se oprește, sesiunea se salvează | ✅ |
| I8 | Al doilea cronometru pe alt task | 409 cu numele task-ului activ | ✅ |
| I9 | Redeschiderea unui task finalizat | status TODO, `completedAt = null` | ✅ |
| I10 | Editare obiectiv, apoi ștergere | 200 cu datele noi; 204; obiectivul și task-ul lui întorc 404 (cascadă) | ✅ |
| I11 | Filtrare task-uri: întârziate, interval de termen, status, text (fără diferență între litere mari și mici), interval invers | rezultatele corecte; 400 pentru `from > to` | ✅ |
| I12 | **Izolare:** utilizatorul B încearcă să citească, modifice, șteargă sau pornească cronometrul pe datele lui A | listele lui B sunt goale; 404 la fiecare acces; A își vede în continuare datele | ✅ |
| I13 | Validare: toate valorile invalide de mai sus | 400 la fiecare, cu `fieldErrors` acolo unde e cazul | ✅ |
| I14 | Export CSV | 200, conținutul începe cu antetul CSV | ✅ |

## Scenarii și rezultate: testare end-to-end în browser

Mediu: backend (`./mvnw spring-boot:run`, H2 în mod fișier) și frontend (`npm run dev`), Chrome headless 1280×900, apoi 390×844 pentru telefon.

| # | Scenariu (caz de utilizare) | Pași | Rezultat obținut | Stare |
|---|---|---|---|---|
| E1 | Login greșit (UC-04) | email demo, parola „gresit” | mesajul „Email sau parolă incorectă” | ✅ |
| E2 | Login corect, dashboard (UC-04, FR-09) | demo / demo1234 | obiectivele active cu progres, task-urile de azi, în lucru și întârziate (1, marcat cu roșu) | ✅ |
| E3 | Obiectiv cu titlu gol (UC-01, flux alternativ) | „+ Obiectiv” → „Creează obiectivul” | eroarea „Titlul este obligatoriu” sub câmp, nimic salvat | ✅ |
| E4 | Creare obiectiv și task-uri (UC-01) | „Proiect IP”, termen 20.01.2027; task-uri „Implementare backend” (240 min) și „Documentație” (90 min) | pagina obiectivului cu progres 0%, apoi 2 task-uri în tabel | ✅ |
| E5 | Cronometru (UC-02) | Start → așteptare → Stop | cronometrul crește în timp real (00:00:02 → 00:00:03); task-ul trece în „În lucru”; apare sesiunea „cronometru” | ✅ |
| E6 | Timp manual invalid și valid (UC-02, flux alternativ) | 5000 min, apoi 45 min | eroarea „O sesiune poate avea maxim 1440 de minute (24h)”; apoi sesiunea „manual” de 45 min | ✅ |
| E7 | Finalizare task (UC-02) | „Finalizează” | status „Finalizat”, real 46m (19% din estimare), data finalizării | ✅ |
| E8 | Progresul obiectivului (FR-08) | înapoi la obiectiv | progres 50% (1 din 2 task-uri) | ✅ |
| E9 | **Persistență** | reîncărcarea paginii; apoi oprirea și repornirea backend-ului | datele rămân (50%, 8 obiective înainte și după repornire); datele demo nu se recreează | ✅ |
| E10 | Filtrare (FR-12) | pagina Task-uri → „Doar întârziate” | 1 rezultat | ✅ |
| E11 | Statistici lunare și anuale (UC-03) | Statistici → Lunar → Anual | indicatorii, graficul (bare = task-uri, linie = minute) și tabelul pe luni; valorile corespund API-ului | ✅ |
| E12 | Design responsiv (NFR-04) | lățime 390 px | fără scroll orizontal (`scrollWidth = 390`) | ✅ |
| E13 | Cont nou și izolare (UC-04, NFR-02) | delogare → înregistrare cont nou | dashboard gol: „Nu ai obiective active” | ✅ |
| E14 | Consola H2 | conectare la `jdbc:h2:file:./data/goaltracker` și `SELECT` pe `users` și `goal` | se văd utilizatorii și obiectivele create din interfață | ✅ |

Testele manuale cu `curl` au confirmat și răspunsurile de eroare ale API-ului: 401 fără token, 400 pentru `month=13`, `status=FOO`, JSON greșit și interval de date inversat, 404 pentru `GET /api/goals/999`.

## Erori găsite și corectate în timpul testării

| Eroare | Cauză | Corectare |
|---|---|---|
| Pagina de statistici se bloca (ecran alb) la trecerea de la „Lunar” la „Anual” | Componenta afișa datele lunii (fără câmpul `months`) cu modul deja schimbat pe „Anual”, înainte să sosească răspunsul nou | Rezultatul se salvează împreună cu modul pentru care a fost cerut și se afișează doar dacă modurile coincid; cererile vechi sunt ignorate |
| Cronometrul afișa cu 1–2 secunde mai puțin imediat după Start | Afișajul se actualiza doar la următorul „tic” al intervalului de 1 s | Afișajul se resetează imediat când pornește cronometrul și se actualizează la 250 ms |

## Limitări cunoscute

- **Categorii de obiective (FR-13)** nu sunt implementate.
- **Fus orar:** datele calendaristice și orele se salvează ca `TIMESTAMP` fără fus orar, în ora locală a serverului. Frontend-ul și backend-ul trebuie să fie în același fus orar (cazul rulării locale).
- **Rotunjirea timpului:** sesiunile se salvează în minute; o sesiune de câteva secunde contează 1 minut.
- **Un singur cronometru activ per utilizator** (decizie de design, ca timpul să nu se numere dublu).
- **Token-ul JWT** se păstrează în `localStorage` și nu există refresh token. După 24 de ore utilizatorul trebuie să se autentifice din nou, iar delogarea nu invalidează token-ul pe server.
- **Fără limitarea încercărilor de login** (rate limiting) și fără resetarea parolei.
- **Fără paginare** la listele de obiective și task-uri (suficient pentru volumul unui utilizator individual).
- **H2 în mod fișier** permite un singur proces backend pe același fișier și nu este destinat producției. Pentru producție se folosește profilul `postgres`. Profilul PostgreSQL nu a fost testat în mediul de dezvoltare (fără server PostgreSQL instalat); migrarea folosește SQL standard compatibil.
- **Consola H2** este activă în configurația de dezvoltare și trebuie dezactivată într-un mediu public.
- **Testele de interfață** au fost rulate cu un script Playwright local și nu sunt incluse în repository ca suită automată. Testele automate din repository acoperă backend-ul.
