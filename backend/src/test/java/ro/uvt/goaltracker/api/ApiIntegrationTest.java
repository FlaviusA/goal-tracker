package ro.uvt.goaltracker.api;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Teste end-to-end ale API-ului: cereri HTTP reale prin tot lanțul
 * (securitate → controller → serviciu → repository → bază de date H2 în memorie).
 */
@SpringBootTest
@AutoConfigureMockMvc
class ApiIntegrationTest {

    @Autowired
    MockMvc mvc;

    // ---------- autentificare ----------

    @Test
    void registerLoginAndAccessProtectedEndpoint() throws Exception {
        String email = uniqueEmail();
        mvc.perform(json(post("/api/auth/register"), credentials(email, "parola123")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.email").value(email));

        String token = login(email, "parola123");
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));
    }

    @Test
    void registerRejectsDuplicateEmail() throws Exception {
        String email = uniqueEmail();
        register(email);
        mvc.perform(json(post("/api/auth/register"), credentials(email.toUpperCase(), "parola123")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Există deja un cont cu acest email"));
    }

    @Test
    void registerValidatesInput() throws Exception {
        mvc.perform(json(post("/api/auth/register"), credentials("nu-e-email", "scurt")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void loginWithWrongPasswordReturns401WithGenericMessage() throws Exception {
        String email = uniqueEmail();
        register(email);
        mvc.perform(json(post("/api/auth/login"), credentials(email, "gresita123")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Email sau parolă incorectă"));
    }

    @Test
    void protectedEndpointsRequireValidToken() throws Exception {
        mvc.perform(get("/api/goals")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/goals").header("Authorization", "Bearer abc.def.ghi"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    // ---------- flux complet: obiectiv → task-uri → cronometru → finalizare → statistici ----------

    @Test
    void fullGoalTaskTimerFlowUpdatesProgressAndStats() throws Exception {
        String token = register(uniqueEmail());

        long goalId = id(mvc.perform(json(post("/api/goals"), """
                        {"title":"Licență","description":"Lucrarea de licență","dueDate":"2027-06-30"}""", token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.progress").value(0))
                .andExpect(jsonPath("$.status").value("ACTIVE")));

        long task1 = id(mvc.perform(json(post("/api/goals/" + goalId + "/tasks"), """
                        {"title":"Scrie capitolul 1","priority":"HIGH","estimatedMinutes":240}""", token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("TODO"))
                .andExpect(jsonPath("$.goalTitle").value("Licență")));
        id(mvc.perform(json(post("/api/goals/" + goalId + "/tasks"), """
                {"title":"Bibliografie","estimatedMinutes":60}""", token))
                .andExpect(jsonPath("$.priority").value("MEDIUM")));

        // cronometru: start → task IN_PROGRESS; al doilea start → 409
        mvc.perform(auth(post("/api/tasks/" + task1 + "/timer/start"), token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.running").value(true));
        mvc.perform(auth(get("/api/tasks/" + task1), token))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.timerStartedAt").isNotEmpty());
        mvc.perform(auth(post("/api/tasks/" + task1 + "/timer/start"), token))
                .andExpect(status().isConflict());

        mvc.perform(auth(post("/api/tasks/" + task1 + "/timer/stop"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.running").value(false))
                .andExpect(jsonPath("$.durationMinutes").value(1));
        mvc.perform(auth(post("/api/tasks/" + task1 + "/timer/stop"), token))
                .andExpect(status().isConflict());

        // timp manual
        mvc.perform(json(post("/api/tasks/" + task1 + "/time-entries"), "{\"minutes\":45}", token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.manual").value(true));
        mvc.perform(auth(get("/api/tasks/" + task1 + "/time-entries"), token))
                .andExpect(jsonPath("$", hasSize(2)));

        // finalizare → progres 50%
        mvc.perform(auth(patch("/api/tasks/" + task1 + "/complete"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.completedAt").isNotEmpty())
                .andExpect(jsonPath("$.actualMinutes").value(46));
        mvc.perform(auth(get("/api/goals/" + goalId), token))
                .andExpect(jsonPath("$.taskCount").value(2))
                .andExpect(jsonPath("$.doneCount").value(1))
                .andExpect(jsonPath("$.progress").value(50))
                .andExpect(jsonPath("$.minutesWorked").value(46));

        // pe un task finalizat nu se mai poate porni cronometrul
        mvc.perform(auth(post("/api/tasks/" + task1 + "/timer/start"), token))
                .andExpect(status().isConflict());

        // statisticile lunii curente reflectă task-ul finalizat
        LocalDate now = LocalDate.now();
        mvc.perform(auth(get("/api/stats/monthly?year=" + now.getYear() + "&month=" + now.getMonthValue()), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tasksCompleted").value(1))
                .andExpect(jsonPath("$.totalMinutesEstimated").value(240))
                .andExpect(jsonPath("$.totalMinutesActual").value(46));
        mvc.perform(auth(get("/api/stats/yearly?year=" + now.getYear()), token))
                .andExpect(jsonPath("$.tasksCompleted").value(1))
                .andExpect(jsonPath("$.months", hasSize(12)));
    }

    @Test
    void completingTaskStopsRunningTimer() throws Exception {
        String token = register(uniqueEmail());
        long goalId = createGoal(token, "Obiectiv");
        long taskId = createTask(token, goalId, "Task");
        mvc.perform(auth(post("/api/tasks/" + taskId + "/timer/start"), token)).andExpect(status().isCreated());

        mvc.perform(auth(patch("/api/tasks/" + taskId + "/complete"), token))
                .andExpect(jsonPath("$.timerStartedAt").value(nullValue()))
                .andExpect(jsonPath("$.actualMinutes").value(1));
    }

    @Test
    void onlyOneRunningTimerPerUser() throws Exception {
        String token = register(uniqueEmail());
        long goalId = createGoal(token, "Obiectiv");
        long a = createTask(token, goalId, "A");
        long b = createTask(token, goalId, "B");
        mvc.perform(auth(post("/api/tasks/" + a + "/timer/start"), token)).andExpect(status().isCreated());
        mvc.perform(auth(post("/api/tasks/" + b + "/timer/start"), token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("„A”")));
    }

    @Test
    void reopeningTaskClearsCompletionDate() throws Exception {
        String token = register(uniqueEmail());
        long goalId = createGoal(token, "Obiectiv");
        long taskId = createTask(token, goalId, "Task");
        mvc.perform(auth(patch("/api/tasks/" + taskId + "/complete"), token));

        mvc.perform(json(put("/api/tasks/" + taskId), "{\"title\":\"Task\",\"status\":\"TODO\"}", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("TODO"))
                .andExpect(jsonPath("$.completedAt").value(nullValue()));
    }

    // ---------- consultare, modificare, ștergere ----------

    @Test
    void updateAndDeleteGoalCascadesToTasks() throws Exception {
        String token = register(uniqueEmail());
        long goalId = createGoal(token, "Vechi");
        long taskId = createTask(token, goalId, "Task");

        mvc.perform(json(put("/api/goals/" + goalId), """
                        {"title":"Nou","description":"desc","status":"COMPLETED"}""", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Nou"))
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        mvc.perform(auth(delete("/api/goals/" + goalId), token)).andExpect(status().isNoContent());
        mvc.perform(auth(get("/api/goals/" + goalId), token)).andExpect(status().isNotFound());
        mvc.perform(auth(get("/api/tasks/" + taskId), token)).andExpect(status().isNotFound());
    }

    @Test
    void searchFiltersTasks() throws Exception {
        String token = register(uniqueEmail());
        long goalId = createGoal(token, "Obiectiv");
        LocalDate today = LocalDate.now();
        mvc.perform(json(post("/api/goals/" + goalId + "/tasks"),
                "{\"title\":\"Capitol întârziat\",\"dueDate\":\"" + today.minusDays(3) + "\"}", token));
        mvc.perform(json(post("/api/goals/" + goalId + "/tasks"),
                "{\"title\":\"Capitol azi\",\"dueDate\":\"" + today + "\"}", token));
        long done = createTask(token, goalId, "Gata");
        mvc.perform(auth(patch("/api/tasks/" + done + "/complete"), token));

        mvc.perform(auth(get("/api/tasks?overdue=true"), token))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Capitol întârziat"))
                .andExpect(jsonPath("$[0].overdue").value(true));
        mvc.perform(auth(get("/api/tasks?from=" + today + "&to=" + today), token))
                .andExpect(jsonPath("$[*].title", contains("Capitol azi")));
        mvc.perform(auth(get("/api/tasks?status=DONE"), token))
                .andExpect(jsonPath("$[*].title", contains("Gata")));
        mvc.perform(auth(get("/api/tasks?q=CAPITOL"), token))
                .andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(auth(get("/api/tasks?from=" + today + "&to=" + today.minusDays(1)), token))
                .andExpect(status().isBadRequest());
    }

    // ---------- izolarea datelor între utilizatori ----------

    @Test
    void usersCannotSeeOrModifyOtherUsersData() throws Exception {
        String alice = register(uniqueEmail());
        String bob = register(uniqueEmail());
        long goalId = createGoal(alice, "Secret");
        long taskId = createTask(alice, goalId, "Task secret");

        mvc.perform(auth(get("/api/goals"), bob)).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(auth(get("/api/goals/" + goalId), bob)).andExpect(status().isNotFound());
        mvc.perform(json(put("/api/goals/" + goalId), "{\"title\":\"x\"}", bob)).andExpect(status().isNotFound());
        mvc.perform(auth(delete("/api/goals/" + goalId), bob)).andExpect(status().isNotFound());
        mvc.perform(json(post("/api/goals/" + goalId + "/tasks"), "{\"title\":\"x\"}", bob))
                .andExpect(status().isNotFound());
        mvc.perform(auth(get("/api/tasks/" + taskId), bob)).andExpect(status().isNotFound());
        mvc.perform(auth(post("/api/tasks/" + taskId + "/timer/start"), bob)).andExpect(status().isNotFound());
        mvc.perform(auth(get("/api/tasks"), bob)).andExpect(jsonPath("$", hasSize(0)));

        mvc.perform(auth(get("/api/goals/" + goalId), alice)).andExpect(status().isOk());
    }

    // ---------- validare ----------

    @Test
    void invalidInputIsRejectedWith400() throws Exception {
        String token = register(uniqueEmail());
        long goalId = createGoal(token, "Obiectiv");
        long taskId = createTask(token, goalId, "Task");

        mvc.perform(json(post("/api/goals"), "{\"title\":\"   \"}", token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").value("Titlul este obligatoriu"));
        mvc.perform(json(post("/api/goals"), "{\"title\":\"" + "a".repeat(201) + "\"}", token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").exists());
        mvc.perform(json(post("/api/goals"), "{\"title\":\"x\",\"dueDate\":\"31-12-2026\"}", token))
                .andExpect(status().isBadRequest());
        mvc.perform(json(post("/api/goals"), "{nu e json", token))
                .andExpect(status().isBadRequest());
        mvc.perform(json(post("/api/goals/" + goalId + "/tasks"),
                        "{\"title\":\"x\",\"estimatedMinutes\":0}", token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.estimatedMinutes").exists());
        mvc.perform(json(post("/api/goals/" + goalId + "/tasks"),
                        "{\"title\":\"x\",\"priority\":\"URGENT\"}", token))
                .andExpect(status().isBadRequest());
        mvc.perform(json(post("/api/tasks/" + taskId + "/time-entries"), "{\"minutes\":2000}", token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.minutes").exists());
        mvc.perform(json(post("/api/tasks/" + taskId + "/time-entries"),
                        "{\"minutes\":10,\"startedAt\":\"2999-01-01T10:00:00\"}", token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.startedAt").exists());
        mvc.perform(auth(get("/api/stats/monthly?year=2026&month=13"), token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.month").exists());
        mvc.perform(auth(get("/api/stats/monthly?year=2026"), token))
                .andExpect(status().isBadRequest());
        mvc.perform(auth(get("/api/goals/abc"), token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void statsCsvExport() throws Exception {
        String token = register(uniqueEmail());
        mvc.perform(auth(get("/api/stats/yearly.csv?year=2026"), token))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .content().string(startsWith("luna,taskuri_finalizate")));
    }

    // ---------- utilitare ----------

    private static String uniqueEmail() {
        return "user-" + UUID.randomUUID() + "@test.ro";
    }

    private static String credentials(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }

    private String register(String email) throws Exception {
        String body = mvc.perform(json(post("/api/auth/register"), credentials(email, "parola123")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private String login(String email, String password) throws Exception {
        String body = mvc.perform(json(post("/api/auth/login"), credentials(email, password)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private long createGoal(String token, String title) throws Exception {
        return id(mvc.perform(json(post("/api/goals"), "{\"title\":\"" + title + "\"}", token))
                .andExpect(status().isCreated()));
    }

    private long createTask(String token, long goalId, String title) throws Exception {
        return id(mvc.perform(json(post("/api/goals/" + goalId + "/tasks"), "{\"title\":\"" + title + "\"}", token))
                .andExpect(status().isCreated()));
    }

    private static long id(ResultActions result) throws Exception {
        Number id = JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    private static MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder req, String token) {
        return req.header("Authorization", "Bearer " + token);
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder req, String body) {
        return req.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder req, String body, String token) {
        return auth(json(req, body), token);
    }
}
