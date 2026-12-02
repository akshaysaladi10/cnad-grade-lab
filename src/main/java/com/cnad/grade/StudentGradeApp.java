package com.cnad.grade;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * HTTP service that evaluates and formats a student's grade status.
 */
public class StudentGradeApp {

    public static final String VERSION = "v2";
    public static final int PASS_MARK = 50;
    public static final int DEFAULT_MARKS = 75;
    public static final int DEFAULT_PORT = 8080;

    private final HttpServer server;
    private final ExecutorService executor;

    public StudentGradeApp(int port) throws IOException {
        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        this.executor = Executors.newFixedThreadPool(4);
        this.server.createContext("/", this::handleGradeRequest);
        this.server.createContext("/grade", this::handleGradeRequest);
        this.server.createContext("/health", exchange -> sendText(exchange, 200, "OK"));
        this.server.setExecutor(this.executor);
    }

    public static String evaluateResult(int marks) {
        return marks >= PASS_MARK ? "Pass" : "Fail";
    }

    public static String formatGradeResponse(int marks) {
        return String.format("Student Grade %s | Marks %d | %s", VERSION, marks, evaluateResult(marks));
    }

    public void start() {
        server.start();
    }

    public void stop(int delaySeconds) {
        server.stop(delaySeconds);
        executor.shutdown();
    }

    public int getPort() {
        return server.getAddress().getPort();
    }

    private void handleGradeRequest(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendText(exchange, 405, "Method Not Allowed");
            return;
        }

        int marks = DEFAULT_MARKS;
        String query = exchange.getRequestURI().getRawQuery();
        if (query != null && !query.isBlank()) {
            Integer parsedMarks = parseMarksParam(query);
            if (parsedMarks == null) {
                sendText(exchange, 400, "Invalid marks parameter");
                return;
            }
            marks = parsedMarks;
        }

        sendText(exchange, 200, formatGradeResponse(marks));
    }

    private static Integer parseMarksParam(String rawQuery) {
        for (String pair : rawQuery.split("&")) {
            int idx = pair.indexOf('=');
            if (idx <= 0) {
                continue;
            }
            String key = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
            if ("marks".equals(key)) {
                String val = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                try {
                    int parsed = Integer.parseInt(val.trim());
                    return (parsed >= 0 && parsed <= 100) ? parsed : null;
                } catch (NumberFormatException ex) {
                    return null;
                }
            }
        }
        return DEFAULT_MARKS;
    }

    private static void sendText(HttpExchange exchange, int statusCode, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    public static void main(String[] args) throws IOException {
        int port = DEFAULT_PORT;
        String envPort = System.getenv("PORT");
        if (envPort != null && !envPort.isBlank()) {
            port = Integer.parseInt(envPort.trim());
        }

        StudentGradeApp app = new StudentGradeApp(port);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> app.stop(0)));
        app.start();
        System.out.printf("StudentGradeApp (%s) listening on port %d%n", VERSION, app.getPort());
    }
}
