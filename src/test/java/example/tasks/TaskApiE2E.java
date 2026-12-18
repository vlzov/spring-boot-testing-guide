package example.tasks;

import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.net.ConnectException;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static io.restassured.config.HttpClientConfig.httpClientConfig;
import static io.restassured.config.RestAssuredConfig.config;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.*;

class TaskApiE2E {
    private static final String BASE_URL = System.getenv()
        .getOrDefault("TASKS_BASE_URL", "http://127.0.0.1:8080");

    private static RequestSpecification api() {
        return given().baseUri(BASE_URL)
            .config(config().httpClient(httpClientConfig()
                .setParam("http.connection.timeout", 3000)
                .setParam("http.socket.timeout", 5000)))
            .redirects().follow(false)
            .contentType(ContentType.JSON);
    }

    @BeforeAll
    static void waitForServer() {
        await().alias("GET " + BASE_URL + "/tasks/0")
            .atMost(Duration.ofSeconds(60))
            .pollInterval(Duration.ofMillis(500))
            .ignoreExceptionsInstanceOf(ConnectException.class)
            .until(() -> api().get("/tasks/0").statusCode() == 404);
    }

    @Test
    void createsAndReadsTask() {
        String title = "e2e-" + UUID.randomUUID();
        Response created = api()
            .body(Map.of("title", "  " + title + "  "))
            .post("/tasks").then()
            .statusCode(201).contentType(ContentType.JSON)
            .extract().response();

        Object id = created.jsonPath().get("id");
        assertTrue(id instanceof Integer || id instanceof Long);
        assertTrue(((Number) id).longValue() > 0);
        assertEquals(title, created.jsonPath().getString("title"));
        String location = created.header("Location");
        assertEquals("/tasks/" + id, location);

        Response read = api().get(location).then()
            .statusCode(200).contentType(ContentType.JSON)
            .extract().response();
        assertEquals(created.as(Map.class), read.as(Map.class));
    }

    @Test
    void rejectsBlankTitle() {
        api().body(Map.of("title", "   "))
            .post("/tasks").then().statusCode(400);
    }
}
