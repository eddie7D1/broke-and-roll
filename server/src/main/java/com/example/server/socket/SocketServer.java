package com.example.server.socket;

import com.example.server.dto.*;
import com.example.server.entity.GameSession;
import com.example.server.entity.Scenario;
import com.example.server.entity.User;
import com.example.server.repository.ScenarioRepo;
import com.example.server.repository.SessionRepo;
import com.example.server.repository.TxnRepo;
import com.example.server.repository.UserRepo;
import com.example.server.service.GameService;
import com.example.server.service.ReportService;
import com.example.server.socket.dto.SocketRequest;
import com.example.server.socket.dto.SocketResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;

@Component
public class SocketServer {

    private final int port;

    // IMPORTANT: use a safe, socket-local ObjectMapper that always has time modules registered
    private final ObjectMapper mapper;

    private final UserRepo userRepo;
    private final ScenarioRepo scenarioRepo;
    private final SessionRepo sessionRepo;
    private final TxnRepo txnRepo;

    private final PasswordEncoder encoder;
    private final GameService gameService;
    private final ReportService reportService;

    private volatile boolean running = true;
    private ServerSocket serverSocket;
    private Thread acceptThread;

    public SocketServer(
            @Value("${socket.port:9090}") int port,
            ObjectMapper mapper,                 // injected
            UserRepo userRepo,
            ScenarioRepo scenarioRepo,
            SessionRepo sessionRepo,
            TxnRepo txnRepo,
            PasswordEncoder encoder,
            GameService gameService,
            ReportService reportService
    ) {
        this.port = port;

        // Make a defensive copy so we don't mutate the global Spring mapper,
        // and ensure Java time modules (Instant, etc.) are always registered.
        this.mapper = mapper.copy();
        this.mapper.findAndRegisterModules();

        this.userRepo = userRepo;
        this.scenarioRepo = scenarioRepo;
        this.sessionRepo = sessionRepo;
        this.txnRepo = txnRepo;
        this.encoder = encoder;
        this.gameService = gameService;
        this.reportService = reportService;
    }

    @PostConstruct
    public void start() {
        acceptThread = new Thread(this::acceptLoop, "socket-accept-thread");
        acceptThread.setDaemon(true);
        acceptThread.start();
        System.out.println("[SocketServer] Listening on port " + port);
    }

    private void acceptLoop() {
        try (ServerSocket ss = new ServerSocket(port)) {
            this.serverSocket = ss;
            while (running) {
                Socket client = ss.accept();
                Thread t = new Thread(() -> handleClient(client), "socket-client-" + client.getPort());
                t.setDaemon(true);
                t.start();
            }
        } catch (IOException e) {
            if (running) System.err.println("[SocketServer] Accept loop error: " + e.getMessage());
        }
    }

    private void handleClient(Socket socket) {
        SocketClientState state = new SocketClientState();

        try (
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                BufferedWriter out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()))
        ) {
            safeWrite(out, SocketResponse.ok("WELCOME", "Connected. Send JSON lines."));

            String line;
            while ((line = in.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                SocketRequest req;
                try {
                    req = mapper.readValue(line, SocketRequest.class);
                } catch (Exception ex) {
                    // bad JSON from client: keep connection alive
                    safeWrite(out, SocketResponse.fail("ERROR", "Invalid JSON"));
                    continue;
                }

                SocketResponse resp;
                try {
                    resp = handleRequest(req, state);
                } catch (Exception ex) {
                    // THIS is the key fix: never drop the socket on server-side exceptions
                    System.err.println("[SocketServer] Exception while handling request: " + line);
                    ex.printStackTrace();

                    resp = SocketResponse.fail("ERROR",
                            "Server exception: " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
                }

                // Writing can also fail (serialization or client disconnect). If it fails, log and stop this client loop.
                if (!safeWrite(out, resp)) {
                    break;
                }
            }
        } catch (IOException ex) {
            // client disconnected or stream broke
            // keep quiet, but you can log if you want:
            // System.err.println("[SocketServer] Client IO ended: " + ex.getMessage());
        } finally {
            try { socket.close(); } catch (IOException ignored) {}
        }
    }

    private SocketResponse handleRequest(SocketRequest req, SocketClientState state) {
        if (req.type == null) return SocketResponse.fail("ERROR", "Missing type");

        try {
            return switch (req.type) {
                case "LOGIN" -> handleLogin(req, state);
                case "START_SESSION" -> requireLogin(state, () -> handleStartSession(req, state));
                case "CHOOSE" -> requireLogin(state, () -> handleChoose(req, state));
                case "TXNS" -> requireLogin(state, () -> handleTxns(req, state));
                case "REPORT" -> requireLogin(state, () -> handleReport(req, state));
                case "PING" -> SocketResponse.ok("PONG", "OK");
                default -> SocketResponse.fail("ERROR", "Unknown type: " + req.type);
            };
        } catch (IllegalArgumentException e) {
            return SocketResponse.fail("ERROR", e.getMessage());
        } catch (Exception e) {
            // Log server-side errors so you can see them in the console
            System.err.println("[SocketServer] handleRequest error for type=" + req.type);
            e.printStackTrace();
            return SocketResponse.fail("ERROR", "Server error: " + e.getMessage());
        }
    }

    private SocketResponse handleLogin(SocketRequest req, SocketClientState state) {
        if (req.username == null || req.password == null) {
            return SocketResponse.fail("LOGIN", "username/password required");
        }

        User u = userRepo.findByUsername(req.username)
                .orElseThrow(() -> new IllegalArgumentException("Invalid username or password"));

        if (!encoder.matches(req.password, u.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid username or password");
        }

        state.userId = u.getId();
        state.username = u.getUsername();

        return SocketResponse.ok("LOGIN_OK",
                new UserView(u.getId(), u.getUsername(), u.getEmail(), u.getRoles()));
    }

    private SocketResponse handleStartSession(SocketRequest req, SocketClientState state) {
        if (req.scenarioId == null) throw new IllegalArgumentException("scenarioId required");

        if (state.userId == null) {
            // extra guard (helps if isLoggedIn() only checks username)
            throw new IllegalArgumentException("Not logged in. Send LOGIN first.");
        }

        User u = userRepo.findById(state.userId)
                .orElseThrow(() -> new IllegalArgumentException("Logged in user not found in DB"));

        Scenario sc = scenarioRepo.findById(req.scenarioId)
                .orElseThrow(() -> new IllegalArgumentException("Scenario not found: " + req.scenarioId));

        GameSession saved = sessionRepo.save(new GameSession(u, sc));

        SessionView view = new SessionView(
                saved.getId(),
                new UserView(u.getId(), u.getUsername(), u.getEmail(), u.getRoles()),
                new ScenarioView(sc.getId(), sc.getName(), sc.getDescription(), sc.getInitialBalance()),
                saved.getCurrentBalance(),
                saved.getTurnIndex(),
                saved.getRiskLevel(),
                saved.getStartTime(),
                saved.getEndTime()
        );

        return SocketResponse.ok("SESSION_STARTED", view);
    }

    private SocketResponse handleChoose(SocketRequest req, SocketClientState state) {
        if (req.sessionId == null) throw new IllegalArgumentException("sessionId required");
        if (req.actionCode == null) throw new IllegalArgumentException("actionCode required");

        TurnOutcome outcome = gameService.choose(req.sessionId, state.userId, req.actionCode);
        return SocketResponse.ok("TURN_OUTCOME", outcome);
    }

    private SocketResponse handleTxns(SocketRequest req, SocketClientState state) {
        if (req.sessionId == null) throw new IllegalArgumentException("sessionId required");

        gameService.assertSessionOwnedByUser(req.sessionId, state.userId);

        List<TxnView> list = txnRepo.findBySessionIdOrderByTimeAsc(req.sessionId).stream()
                .map(t -> new TxnView(
                        t.getId(),
                        t.getSession().getId(),
                        t.getCategory().getName(),
                        t.getAmount(),
                        t.getDescription(),
                        t.getTime()
                ))
                .toList();

        return SocketResponse.ok("TXNS", list);
    }

    private SocketResponse handleReport(SocketRequest req, SocketClientState state) {
        if (req.sessionId == null) throw new IllegalArgumentException("sessionId required");

        gameService.assertSessionOwnedByUser(req.sessionId, state.userId);

        var r = reportService.generateForSession(req.sessionId);
        ReportView view = new ReportView(r.getId(), r.getSession().getId(), r.getPersonaType(), r.getSummaryText());
        return SocketResponse.ok("REPORT", view);
    }

    private SocketResponse requireLogin(SocketClientState state, Handler h) throws Exception {
        if (!state.isLoggedIn()) return SocketResponse.fail("ERROR", "Not logged in. Send LOGIN first.");
        return h.run();
    }

    @FunctionalInterface
    private interface Handler {
        SocketResponse run() throws Exception;
    }

    /**
     * Writes safely; returns false if the client is gone or write failed.
     * Also logs serialization problems instead of silently killing the socket.
     */
    private boolean safeWrite(BufferedWriter out, SocketResponse resp) {
        try {
            out.write(mapper.writeValueAsString(resp));
            out.write("\n");
            out.flush();
            return true;
        } catch (Exception ex) {
            System.err.println("[SocketServer] Failed to write response (socket will close). Response type=" + resp.type);
            ex.printStackTrace();
            return false;
        }
    }

    @PreDestroy
    public void stop() {
        running = false;
        try { if (serverSocket != null) serverSocket.close(); } catch (IOException ignored) {}
    }
}
