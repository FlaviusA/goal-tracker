# Model de date și persistență

## Diagrama entităților

```mermaid
erDiagram
    USERS ||--o{ GOAL : "deține"
    GOAL ||--o{ TASK : "conține"
    TASK ||--o{ TIME_ENTRY : "are"
    USERS ||--o{ TIME_ENTRY : "înregistrează"

    USERS {
        bigint id PK
        varchar email UK "unic, salvat cu litere mici"
        varchar password_hash "BCrypt"
        timestamp created_at
    }
    GOAL {
        bigint id PK
        bigint user_id FK
        varchar title "obligatoriu, max 200"
        varchar description "max 2000"
        date due_date
        varchar status "ACTIVE | COMPLETED | ARCHIVED"
        timestamp created_at
    }
    TASK {
        bigint id PK
        bigint goal_id FK
        varchar title "obligatoriu, max 200"
        varchar priority "LOW | MEDIUM | HIGH"
        int estimated_minutes "1..100000, opțional"
        date due_date
        varchar status "TODO | IN_PROGRESS | DONE"
        timestamp completed_at "setat doar când status = DONE"
        timestamp created_at
    }
    TIME_ENTRY {
        bigint id PK
        bigint task_id FK
        bigint user_id FK
        timestamp started_at
        timestamp ended_at "NULL = cronometru pornit"
        int duration_minutes "NULL cât timp rulează"
        boolean manual
    }
```

## Entități

| Tabel | Entitate JPA | Descriere |
|---|---|---|
| `users` | `User` | Contul utilizatorului. Tabelul se numește `users` pentru că `user` este cuvânt rezervat în SQL. |
| `goal` | `Goal` | Un obiectiv al utilizatorului. |
| `task` | `Task` | Un task al unui obiectiv. Metoda `changeStatus` păstrează `completed_at` sincronizat cu statusul. |
| `time_entry` | `TimeEntry` | O sesiune de lucru, pornită cu cronometrul sau introdusă manual. |

## Reguli de integritate

- Chei străine cu `ON DELETE CASCADE`: ștergerea unui obiectiv șterge task-urile lui, iar ștergerea unui task șterge sesiunile lui.
- `users.email` are constrângere `UNIQUE`. Emailul se normalizează (trim, litere mici) înainte de salvare.
- Un utilizator poate avea **un singur cronometru activ** (o singură sesiune cu `ended_at IS NULL`). Regula este verificată în `TimeEntryService.start`.
- La oprirea cronometrului, durata se rotunjește la minute, cu minimum 1 minut.
- Finalizarea unui task care are cronometrul pornit oprește automat cronometrul.
- Redeschiderea unui task (status diferit de `DONE`) șterge `completed_at`.
- Indexuri: `goal(user_id)`, `task(goal_id)`, `task(completed_at)`, `time_entry(task_id)`, `time_entry(user_id, started_at)`. Ultimele trei sunt folosite de statistici.

## Valori calculate (nu se stochează)

| Valoare | Formulă | Unde se calculează |
|---|---|---|
| Progres obiectiv | `round(task-uri DONE / total task-uri × 100)`, 0 dacă nu are task-uri | `GoalService` (interogare `GROUP BY goal_id`) |
| Minute lucrate pe obiectiv | `SUM(duration_minutes)` al sesiunilor încheiate | `TimeEntryRepository.sumMinutesByGoalIds` |
| Timp real task | `SUM(duration_minutes)` al sesiunilor încheiate ale task-ului | `TaskService.toResponses` |
| Task întârziat | `due_date < azi` și `status ≠ DONE` | `Task.isOverdue`, `TaskSpecifications.overdue` |
| Obiectiv cu termen depășit | `due_date < azi` și `status = ACTIVE` | `GoalService` |
| Statistici lunare / anuale | vezi mai jos | `StatsService` + `StatsCalculator` |

**Statisticile** pentru o perioadă `[început, sfârșit)`:
- `tasksCompleted`: task-uri cu `completed_at` în perioadă;
- `totalMinutesWorked`: suma sesiunilor încheiate care au **început** în perioadă;
- `totalMinutesEstimated`: suma estimărilor task-urilor finalizate în perioadă;
- `totalMinutesActual`: timpul real total al task-urilor finalizate în perioadă;
- defalcare pe zile (`days`, la statisticile lunare) sau pe luni (`months`, la cele anuale).

## Mecanismul de persistență

| Element | Implementare |
|---|---|
| Bază de date implicită | **H2 2.x în mod fișier**: `jdbc:h2:file:./data/goaltracker;MODE=PostgreSQL`. Datele se salveaza in `backend/data/goaltracker.mv.db` și raman dupa repornire. Folderul este ignorat de Git. |
| Bază de date alternativă | PostgreSQL, prin profilul `postgres` (`application-postgres.properties`, variabilele `DB_URL`, `DB_USER`, `DB_PASSWORD`). |
| Acces la date | Spring Data JPA (Hibernate 7): repository-uri, interogări JPQL cu proiecții în `record`-uri și JPA Specifications pentru filtrarea dinamică. |
| Creare și versionare schemă | **Flyway**: `src/main/resources/db/migration/V1__init_schema.sql` rulează automat la prima pornire. Versiunea aplicată se ține în tabelul `flyway_schema_history`. Modificările viitoare se fac prin scripturi noi (`V2__...sql`). |
| Validarea schemei | `spring.jpa.hibernate.ddl-auto=validate`: aplicația nu pornește dacă entitățile nu corespund tabelelor. |
| Tranzacții | `@Transactional` pe metodele serviciilor. O operație (de exemplu finalizarea task-ului împreună cu oprirea cronometrului) se salvează complet sau deloc. |
| Date demonstrative | `DemoDataSeeder` rulează doar dacă tabelul `users` este gol. Se dezactivează cu `app.seed.enabled=false`. |
| Testare | Testele folosesc `jdbc:h2:mem:...`, o bază separată, în memorie, creată tot de Flyway. |
| Inspectare | Consola H2: `http://localhost:8080/h2-console` (vezi README). |

## Endpoint-uri REST

Toate răspunsurile sunt JSON. Toate endpoint-urile, în afară de `/api/auth/**`, cer header-ul `Authorization: Bearer <token>`. Răspunsul 401 apare la token lipsă sau invalid, iar 404 apare la resursele altui utilizator.

### Autentificare

| Metodă | Cale | Corp / parametri | Răspuns |
|---|---|---|---|
| POST | `/api/auth/register` | `{ email, password }`: email valid, parolă de 8–72 caractere | 201 `{ token, userId, email }`; 409 dacă emailul există |
| POST | `/api/auth/login` | `{ email, password }` | 200 `{ token, userId, email }`; 401 „Email sau parolă incorectă” |
| GET | `/api/me` | | 200 `{ userId, email }` |

### Dashboard

| Metodă | Cale | Răspuns |
|---|---|---|
| GET | `/api/dashboard` | `{ activeGoals, todayTasks, overdueTasks, inProgressTasks }` |

### Obiective

| Metodă | Cale | Corp / parametri | Răspuns |
|---|---|---|---|
| GET | `/api/goals?status=ACTIVE` | `status` opțional | 200 listă `GoalResponse` |
| POST | `/api/goals` | `{ title*, description, dueDate, status }` | 201 `GoalResponse` |
| GET | `/api/goals/{id}` | | 200 / 404 |
| PUT | `/api/goals/{id}` | ca la POST | 200 / 400 / 404 |
| DELETE | `/api/goals/{id}` | | 204 (task-urile și sesiunile se șterg în cascadă) |

`GoalResponse`: `id, title, description, dueDate, status, createdAt, taskCount, doneCount, progress, minutesWorked, overdue`.

### Task-uri

| Metodă | Cale | Corp / parametri | Răspuns |
|---|---|---|---|
| GET | `/api/goals/{goalId}/tasks` | | 200 listă `TaskResponse` |
| POST | `/api/goals/{goalId}/tasks` | `{ title*, priority, estimatedMinutes, dueDate, status }` | 201 |
| GET | `/api/tasks` | `status, priority, goalId, from, to` (termen, `YYYY-MM-DD`), `overdue=true`, `q` (text în titlu) | 200; 400 dacă `from > to` |
| GET | `/api/tasks/{id}` | | 200 / 404 |
| PUT | `/api/tasks/{id}` | ca la POST; schimbarea statusului actualizează `completedAt` | 200 |
| PATCH | `/api/tasks/{id}/complete` | | 200 (oprește cronometrul dacă rulează) |
| DELETE | `/api/tasks/{id}` | | 204 |

`TaskResponse`: `id, goalId, goalTitle, title, priority, estimatedMinutes, dueDate, status, completedAt, createdAt, actualMinutes, timerStartedAt, overdue`.

### Timp

| Metodă | Cale | Corp | Răspuns |
|---|---|---|---|
| POST | `/api/tasks/{id}/timer/start` | | 201; 409 dacă task-ul e finalizat sau un cronometru rulează deja |
| POST | `/api/tasks/{id}/timer/stop` | | 200 `{ durationMinutes }`; 409 dacă nu rulează |
| GET | `/api/tasks/{id}/time-entries` | | 200 listă de sesiuni |
| POST | `/api/tasks/{id}/time-entries` | `{ minutes* (1–1440), startedAt (nu în viitor) }` | 201 |
| DELETE | `/api/time-entries/{id}` | | 204 |

### Statistici

| Metodă | Cale | Răspuns |
|---|---|---|
| GET | `/api/stats/monthly?year=2026&month=11` | statistici pe lună, cu defalcare pe zile; 400 dacă luna nu e între 1 și 12 |
| GET | `/api/stats/yearly?year=2026` | statistici pe an, cu defalcare pe luni |
| GET | `/api/stats/yearly.csv?year=2026` | fișier CSV (`text/csv`) |

Exemplu de răspuns pentru `/api/stats/monthly` (zilele sunt trunchiate):

```json
{
  "year": 2026,
  "month": 11,
  "tasksCompleted": 3,
  "totalMinutesWorked": 1008,
  "totalMinutesEstimated": 1035,
  "totalMinutesActual": 1008,
  "days": [ { "day": 1, "tasksCompleted": 0, "minutesWorked": 0 }, "..." ]
}
```
