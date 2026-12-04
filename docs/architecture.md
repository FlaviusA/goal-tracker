# Arhitectură

Aplicația folosește o arhitectură client-server pe trei straturi: interfața web (React), API-ul REST (Spring Boot) și baza de date (H2 în mod fișier, înlocuibilă cu PostgreSQL). Backend-ul este un monolit organizat pe pachete de domeniu, iar fiecare pachet are straturile controller, serviciu și repository.

## Diagramă

```mermaid
flowchart LR
    U[Utilizator în browser] --> FE["Frontend React<br/>(Vite, port 5173)"]
    FE -- "HTTP / JSON<br/>Authorization: Bearer JWT<br/>(proxy Vite /api → :8080)" --> SEC
    subgraph Backend["Backend Spring Boot (port 8080)"]
      SEC[Spring Security<br/>filtru JWT] --> C[Controllere REST]
      C --> V[Validare<br/>Bean Validation]
      C --> S[Servicii]
      S --> CALC[StatsCalculator<br/>logică pură]
      S --> R[Repository-uri<br/>Spring Data JPA]
      EH[GlobalExceptionHandler] -. erori JSON .-> C
    end
    R -- "JDBC / Hibernate" --> DB[("H2 fișier<br/>backend/data/goaltracker.mv.db")]
    FL[Flyway] -- migrări la pornire --> DB
```

## Componente implementate

### Frontend (`frontend/`)

| Componentă | Fișier | Rol |
|---|---|---|
| Client API | `src/api.js` | Toate apelurile HTTP: adaugă token-ul JWT, transformă răspunsurile de eroare în `ApiError` (cu `message` și `fieldErrors`) și declanșează delogarea la 401. |
| Context de autentificare | `src/auth.jsx` | Păstrează utilizatorul curent și token-ul (în `localStorage`). La pornire verifică token-ul cu `GET /api/me`. |
| Rutare | `src/App.jsx` | Rute publice (`/login`, `/register`) și rute protejate (dashboard, obiective, task-uri, statistici). |
| Pagini | `src/pages/*.jsx` | `Dashboard`, `Goals`, `GoalDetail`, `Tasks` (căutare și filtrare), `TaskDetail` (cronometru și sesiuni), `Stats` (grafice). |
| Componente comune | `src/components/` | Formulare pentru obiective și task-uri, tabel de task-uri, bară de progres, badge-uri, afișarea erorilor. |

### Backend (`backend/src/main/java/ro/uvt/goaltracker/`)

| Pachet | Clase principale | Rol |
|---|---|---|
| `security` | `SecurityConfig`, `JwtService`, `JsonSecurityErrorHandler` | Lanț de filtre stateless. Token-urile JWT sunt semnate HS256 și validate de OAuth2 Resource Server. Răspunsurile 401 și 403 sunt în format JSON. |
| `auth` | `AuthController`, `AuthService` | Înregistrare (BCrypt), autentificare și emiterea token-ului, `GET /api/me`. |
| `goal` | `GoalController`, `GoalService`, `GoalRepository` | CRUD obiective. Calculează progresul, numărul de task-uri și minutele lucrate la citire. |
| `task` | `TaskController`, `TaskService`, `TaskSpecifications`, `DashboardController` | CRUD task-uri, finalizare, căutare dinamică (JPA Specifications) și datele pentru dashboard. |
| `time` | `TimeEntryController`, `TimeEntryService` | Cronometru (start/stop), timp manual, listare și ștergere de sesiuni. |
| `stats` | `StatsController`, `StatsService`, `StatsCalculator` | Statistici lunare și anuale, export CSV. Calculul este într-o clasă pură, testată unitar. |
| `common` | `GlobalExceptionHandler`, `ApiError`, excepții | Transformă toate erorile în JSON uniform cu codul HTTP potrivit. |
| `seed` | `DemoDataSeeder` | Creează contul demonstrativ și datele de probă într-o bază de date goală. |

## Comunicarea între componente

1. **Browser → Frontend:** aplicația React rulează în browser și este servită de Vite în dezvoltare.
2. **Frontend → Backend:** cereri HTTP cu corp JSON către `/api/...`. Vite face proxy către `http://localhost:8080`, deci nu sunt necesare setări CORS. Toate cererile, în afară de `/api/auth/**`, trimit header-ul `Authorization: Bearer <token>`.
3. **Securitate:** filtrul JWT validează semnătura și expirarea token-ului. Subiectul token-ului (`sub`) este id-ul utilizatorului, iar controllerele îl primesc prin `@AuthenticationPrincipal Jwt`.
4. **Controller → Serviciu:** controllerele validează intrarea (`@Valid`, `@Min`, `@Max` etc.) și apelează serviciile. Controllerele nu accesează direct baza de date.
5. **Serviciu → Repository → Bază de date:** serviciile verifică proprietarul resursei (`findByIdAndUserId`, `findOwned`) și lucrează în tranzacții (`@Transactional`). Repository-urile Spring Data JPA generează SQL prin Hibernate.
6. **Răspuns:** serviciile convertesc entitățile în DTO-uri (`record`) cu valorile calculate. Jackson le serializează în JSON.
7. **Erori:** excepțiile ajung la `GlobalExceptionHandler`, care întoarce `ApiError`:

```json
{
  "timestamp": "2026-12-04T13:48:35.18",
  "status": 400,
  "error": "Bad Request",
  "message": "Datele trimise nu sunt valide",
  "path": "/api/goals",
  "fieldErrors": { "title": "Titlul este obligatoriu" }
}
```

| Situație | Cod HTTP |
|---|---|
| Date invalide (validare, JSON greșit, enum sau dată invalidă, parametru lipsă) | 400 |
| Token lipsă, invalid sau expirat; parolă greșită | 401 |
| Resursă inexistentă sau a altui utilizator | 404 |
| Conflict de stare (email existent, cronometru deja pornit sau oprit, task finalizat) | 409 |
| Eroare neprevăzută (logată pe server, fără detalii interne în răspuns) | 500 |

## Exemplu de flux end-to-end: cronometru și finalizarea unui task

```mermaid
sequenceDiagram
    actor U as Utilizator
    participant FE as Frontend (TaskDetail)
    participant API as Backend
    participant DB as Bază de date
    U->>FE: apasă „Start”
    FE->>API: POST /api/tasks/7/timer/start (Bearer JWT)
    API->>DB: verifică proprietarul task-ului și cronometrele active
    API->>DB: INSERT time_entry (started_at, ended_at = NULL); task.status = IN_PROGRESS
    API-->>FE: 201 { running: true, startedAt }
    FE-->>U: cronometrul afișează timpul scurs
    U->>FE: apasă „Stop”
    FE->>API: POST /api/tasks/7/timer/stop
    API->>DB: UPDATE time_entry SET ended_at, duration_minutes
    API-->>FE: 200 { durationMinutes }
    U->>FE: apasă „Finalizează”
    FE->>API: PATCH /api/tasks/7/complete
    API->>DB: UPDATE task SET status = DONE, completed_at = now
    API-->>FE: 200 { status: DONE, actualMinutes }
    FE->>API: GET /api/goals/3
    API->>DB: COUNT task-uri / task-uri DONE, SUM minute
    API-->>FE: 200 { progress: 50 }
```

## Decizii

- **Monolit, nu microservicii:** proiect mic, echipă mică, rulare simplă.
- **H2 în mod fișier ca bază de date implicită:** aplicația pornește cu o singură comandă, fără Docker și fără un server de baze de date. Datele rămân pe disc. Scripturile Flyway sunt SQL standard (H2 rulează în modul de compatibilitate PostgreSQL), deci se poate trece la PostgreSQL prin profilul `postgres`.
- **Schema gestionată de Flyway, nu de Hibernate:** `ddl-auto=validate` verifică la pornire că entitățile corespund schemei.
- **Valori calculate la citire:** progresul, timpul real și întârzierea nu se stochează, ca să nu existe date duplicate care se pot desincroniza.
- **JWT stateless:** API-ul nu păstrează sesiuni pe server și este ușor de folosit din frontend.
- **404 pentru resursele altui utilizator:** nu dezvăluim existența datelor altor conturi.
- **Logica statisticilor separată de baza de date:** `StatsCalculator` primește liste simple și este testată unitar, fără Spring.
