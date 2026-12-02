package com.cnad.grade;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StudentGradeAppTest {

    private StudentGradeApp app;
    private HttpClient client;

    @BeforeEach
    void setUp() throws IOException {
        app = new StudentGradeApp(0);
        app.start();
        client = HttpClient.newHttpClient();
    }

    @AfterEach
    void tearDown() {
        if (app != null) {
            app.stop(0);
        }
    }

    @Test
    void marks49ShouldFail() {
        assertEquals("Fail", StudentGradeApp.evaluateResult(49));
        assertEquals("Student Grade v2 | Marks 49 | Fail", StudentGradeApp.formatGradeResponse(49));
    }

    @Test
    void marks50ShouldPass() {
        assertEquals("Pass", StudentGradeApp.evaluateResult(50));
        assertEquals("Student Grade v2 | Marks 50 | Pass", StudentGradeApp.formatGradeResponse(50));
    }

    @Test
    void marks75ShouldReturnExactV2Response() {
        assertEquals("Student Grade v2 | Marks 75 | Pass", StudentGradeApp.formatGradeResponse(75));
    }

    @Test
    void httpEndpointShouldReturnExpectedGradeResponses() throws Exception {
        String baseUrl = "http://127.0.0.1:" + app.getPort();

        HttpResponse<String> defaultResp = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/")).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, defaultResp.statusCode());
        assertEquals("Student Grade v2 | Marks 75 | Pass", defaultResp.body());

        HttpResponse<String> failResp = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/?marks=49")).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, failResp.statusCode());
        assertEquals("Student Grade v2 | Marks 49 | Fail", failResp.body());

        HttpResponse<String> passResp = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/?marks=50")).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, passResp.statusCode());
        assertEquals("Student Grade v2 | Marks 50 | Pass", passResp.body());
    }
}
