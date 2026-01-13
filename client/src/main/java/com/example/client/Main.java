package com.example.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class Main {

    private static final ObjectMapper mapper = new ObjectMapper();

    public static void main(String[] args) {
        System.out.println("Broke-and-Roll Socket Client (9090)\n");

        try (
                Socket socket = new Socket("127.0.0.1", 9090);
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                BufferedWriter out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
                Scanner sc = new Scanner(System.in, StandardCharsets.UTF_8)
        ) {
            String welcome = in.readLine();
            if (welcome == null) {
                System.out.println("Server closed connection immediately.");
                return;
            }
            System.out.println("SERVER: " + welcome);

            System.out.print("Username: ");
            String username = sc.nextLine().trim();

            System.out.print("Password: ");
            String password = sc.nextLine().trim();

            // LOGIN (only login — do NOT auto-start session)
            JsonNode loginResp = sendAndRead(out, in,
                    "{\"type\":\"LOGIN\",\"username\":\"" + escape(username) + "\",\"password\":\"" + escape(password) + "\"}"
            );
            if (loginResp == null) return;

            System.out.println("LOGIN: " + loginResp);

            if (!loginResp.path("ok").asBoolean(false)) {
                System.out.println("Login failed.");
                return;
            }

            long sessionId = -1;

            while (true) {
                System.out.println("""
                        
                        Choose:
                        1) START session (type=START_SESSION)
                        2) START session (type=START)
                        3) START session (type=SESSION_START)
                        4) CHOOSE action (needs sessionId)
                        5) TXNS (needs sessionId)
                        6) REPORT (needs sessionId)
                        7) Send RAW JSON (you type a JSON line)
                        0) EXIT
                        """);
                System.out.print("> ");
                String choice = sc.nextLine().trim();

                switch (choice) {
                    case "0" -> { return; }

                    case "1" -> {
                        JsonNode resp = sendAndRead(out, in, "{\"type\":\"START_SESSION\",\"scenarioId\":1}");
                        if (resp == null) return;
                        System.out.println("RESP: " + resp);
                        sessionId = extractSessionId(resp, sessionId);
                        System.out.println("sessionId = " + sessionId);
                    }
                    case "2" -> {
                        JsonNode resp = sendAndRead(out, in, "{\"type\":\"START\",\"scenarioId\":1}");
                        if (resp == null) return;
                        System.out.println("RESP: " + resp);
                        sessionId = extractSessionId(resp, sessionId);
                        System.out.println("sessionId = " + sessionId);
                    }
                    case "3" -> {
                        JsonNode resp = sendAndRead(out, in, "{\"type\":\"SESSION_START\",\"scenarioId\":1}");
                        if (resp == null) return;
                        System.out.println("RESP: " + resp);
                        sessionId = extractSessionId(resp, sessionId);
                        System.out.println("sessionId = " + sessionId);
                    }
                    case "4" -> {
                        if (sessionId < 0) {
                            System.out.println("Start a session first (1/2/3).");
                            break;
                        }
                        System.out.print("Action code (e.g. TRAIN_TICKET): ");
                        String code = sc.nextLine().trim();
                        JsonNode resp = sendAndRead(out, in,
                                "{\"type\":\"CHOOSE\",\"sessionId\":" + sessionId + ",\"actionCode\":\"" + escape(code) + "\"}"
                        );
                        if (resp == null) return;
                        System.out.println("RESP: " + resp);
                    }
                    case "5" -> {
                        if (sessionId < 0) {
                            System.out.println("Start a session first.");
                            break;
                        }
                        JsonNode resp = sendAndRead(out, in, "{\"type\":\"TXNS\",\"sessionId\":" + sessionId + "}");
                        if (resp == null) return;
                        System.out.println("RESP: " + resp);
                    }
                    case "6" -> {
                        if (sessionId < 0) {
                            System.out.println("Start a session first.");
                            break;
                        }
                        JsonNode resp = sendAndRead(out, in, "{\"type\":\"REPORT\",\"sessionId\":" + sessionId + "}");
                        if (resp == null) return;
                        System.out.println("RESP: " + resp);
                    }
                    case "7" -> {
                        System.out.println("Type a full JSON line:");
                        String raw = sc.nextLine();
                        JsonNode resp = sendAndRead(out, in, raw);
                        if (resp == null) return;
                        System.out.println("RESP: " + resp);
                        sessionId = extractSessionId(resp, sessionId);
                        System.out.println("sessionId = " + sessionId);
                    }
                    default -> System.out.println("Invalid option");
                }
            }

        } catch (Exception e) {
            System.out.println("Client error: " + e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    private static JsonNode sendAndRead(BufferedWriter out, BufferedReader in, String json) throws IOException {
        System.out.println(">>> " + json);
        out.write(json.trim());
        out.write("\n");
        out.flush();

        String line = in.readLine();
        if (line == null) {
            System.out.println("<<< (EOF) Server closed connection.");
            return null;
        }

        System.out.println("<<< " + line);
        return mapper.readTree(line);
    }

    private static long extractSessionId(JsonNode resp, long current) {
        long id1 = resp.path("data").path("id").asLong(-1);
        if (id1 > 0) return id1;

        long id2 = resp.path("id").asLong(-1);
        if (id2 > 0) return id2;

        long id3 = resp.path("data").asLong(-1);
        if (id3 > 0) return id3;

        return current;
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
