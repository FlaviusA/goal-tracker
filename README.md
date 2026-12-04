# Goal Tracker

Aplicație web pentru urmărirea obiectivelor și a task-urilor: utilizatorul își definește obiective, le descompune în task-uri cu timp estimat, își măsoară timpul real cu un cronometru, vede progresul și primește statistici lunare și anuale.

**Stadiu:** prototip funcțional. Frontend React, backend Spring Boot (REST API) și bază de date cu persistență pe disc. Toate fluxurile principale funcționează cap-coadă.

## Problema abordată

Obiectivele personale și academice se pierd ușor între liste de task-uri, calendare și notițe. Lipsesc două lucruri: o legătură clară între un obiectiv și task-urile lui și o imagine despre cât timp s-a lucrat efectiv și cât s-a finalizat. Goal Tracker rezolvă asta într-un singur loc.

## Utilizatori vizați

- Studenți care își urmăresc proiectele, examenele și deprinderile.
- Persoane care lucrează independent și vor să-și monitorizeze productivitatea.

## Echipa și responsabilități

| Membru | Rol principal | Responsabilități |
|---|---|---|
| Flavius A. | Backend și bază de date | API REST (Spring Boot), autentificare JWT, modelul de date, endpoint-urile pentru obiective, task-uri și statistici, teste pe serviciul de statistici |
| Raul Chiciudean | Frontend | Interfața React: login, dashboard, pagini de obiective și task-uri, cronometru, conectarea la API |

## Funcționalități implementate

| Funcționalitate | Cerință | Stare |
|---|---|---|
| Înregistrare, autentificare și delogare (JWT, parole BCrypt) | FR-01, FR-02, NFR-01 | + |
| CRUD obiective (titlu, descriere, termen, status) | FR-03 | + |
| CRUD task-uri (titlu, prioritate, durată estimată, termen, status) | FR-04, FR-05 | + |
| Cronometru pe task (start / stop), sesiuni de lucru salvate | FR-06 | + |
| Adăugare manuală de timp, ștergere sesiuni | FR-07 | + |
| Progresul obiectivului calculat automat (task-uri finalizate / total) | FR-08 | + |
| Dashboard: obiective active, task-uri de azi, în lucru, întârziate | FR-09, FR-15 | + |
| Statistici lunare (pe zile) și anuale (pe luni) cu grafice | FR-10, FR-11 | + |
| Căutare și filtrare task-uri (status, prioritate, obiectiv, perioadă, întârziate, text) | FR-12 | + |
| Export CSV al statisticilor anuale | FR-14 | + |
| Izolarea datelor: fiecare utilizator vede doar datele proprii | NFR-02 | + |
| Validarea intrărilor și erori JSON uniforme cu coduri HTTP corecte | NFR-05 | + |
| Teste automate (23 de teste: unitare și de integrare) | NFR-07 | + |
| Interfață responsivă (desktop și telefon) | NFR-04 | + |
| Gruparea obiectivelor pe categorii | FR-13 |  neimplementat inca |

## Tehnologii utilizate

| Strat | Tehnologie |
|---|---|
| Frontend | React 19, Vite 7, React Router 7, Chart.js 4 (react-chartjs-2) |
| Backend | Java 21, Spring Boot 4 (Web MVC, Data JPA, Validation, Security, OAuth2 Resource Server pentru JWT) |
| Persistență | H2 Database în mod fișier (implicit, fără instalare); PostgreSQL opțional (profilul `postgres`) |
| Migrări schemă | Flyway |
| Teste | JUnit 5, Spring Boot Test, MockMvc, AssertJ |
| Build | Maven Wrapper (`mvnw`), npm |
| Versionare | Git + GitHub (branch-uri `feature/*` integrate în `main`) |

## Instalare și rulare

Aplicația nu necesită Docker sau un server de baze de date. Baza de date H2 rulează în interiorul backend-ului și salvează datele în fișierul `backend/data/goaltracker.mv.db`.

### Cerințe preliminare

- **Java 21** sau mai nou (`java -version`)
- **Node.js 20.19+** și npm (`node -v`)
- Maven **nu** trebuie instalat: proiectul include Maven Wrapper (`mvnw`).

### 1. Pornirea backend-ului (port 8080)

```bash
cd backend
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
```

La prima pornire:
- Flyway creează tabelele;
- se creează contul demonstrativ **demo@goaltracker.ro / demo1234**, cu obiective, task-uri și sesiuni de lucru din ultimele luni.

### 2. Pornirea frontend-ului (port 5173), intr-un al doilea terminal

```bash
cd frontend
npm install                     # doar prima dată
npm run dev
```

Apoi deschide **http://localhost:5173** și autentifica-te cu contul demo sau creează un cont nou. Vite redirecționează cererile `/api` către backend.

### Rularea testelor

```bash
cd backend
./mvnw test                     # Windows: mvnw.cmd test
```

Testele folosesc o bază H2 separată, în memorie, și nu modifică datele aplicației.

### Inspectarea bazei de date (consola H2)

Cu backend-ul pornit, deschide http://localhost:8080/h2-console și conectează-te cu:

| Câmp | Valoare |
|---|---|
| JDBC URL | `jdbc:h2:file:./data/goaltracker` |
| User Name | `sa` |
| Password | _(gol)_ |

### Resetarea datelor

Oprește backend-ul și șterge folderul `backend/data/`. La următoarea pornire baza de date se recreează cu datele demonstrative.

### Opțional: PostgreSQL

Dacă există un server PostgreSQL instalat local, cu baza de date `goaltracker` creată:

```bash
cd backend
DB_URL=jdbc:postgresql://localhost:5432/goaltracker DB_USER=... DB_PASSWORD=... \
  ./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres
```

### Configurare

| Proprietate / variabilă | Implicit | Rol |
|---|---|---|
| `APP_JWT_SECRET` | cheie de dezvoltare | Cheia de semnare a token-urilor JWT (minim 32 de caractere) |
| `app.jwt.expiration-hours` | `24` | Valabilitatea token-ului |
| `app.seed.enabled` | `true` | Crearea datelor demonstrative într-o bază de date goală |

## Structura repository-ului

```
backend/                     API REST Spring Boot
  src/main/java/ro/uvt/goaltracker/
    auth/  security/  user/  goal/  task/  time/  stats/  seed/  common/
  src/main/resources/
    application.properties   configurare (H2 fișier)
    db/migration/            scripturi Flyway
  src/test/                  teste unitare și de integrare
frontend/                    aplicația React (Vite)
  src/pages/  src/components/  src/api.js
docs/                        documentația proiectului
```

## Documentație

- [Cerințe funcționale și nefuncționale](docs/requirements.md)
- [Scenarii de utilizare](docs/use-cases.md)
- [Wireframe-uri și fluxuri de navigare](docs/wireframes/README.md)
- [Arhitectura aplicației și comunicarea dintre componente](docs/architecture.md)
- [Modelul de date, persistența și endpoint-urile API](docs/data-model.md)
- [Testare: scenarii, date de probă, rezultate și limitări](docs/testing.md)
- [Plan de implementare](docs/implementation-plan.md)
