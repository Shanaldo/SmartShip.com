package network;

import controller.UserController;
import model.*;
import storage.Database;
import storage.SchemaManager;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * SmartShipServer
 * ---------------
 * Multi-threaded login server. Each client connection gets its own thread.
 *
 * Protocol (ObjectStreams):
 *   PING                       -> "PONG"
 *   LOGIN, identifier, password -> boolean ok; if ok: role (String) + user object;
 *                                  if not ok: error message (String)
 *   BYE                        -> connection closes
 *
 * Start this class first, then SmartShipMainFrame. If the server isn't
 * running, the client logs in directly against the database instead.
 */
public class SmartShipServer {

    public static final int PORT = 8040;

    private final UserController userController = new UserController();

    public void start() {
        String dbError = SchemaManager.ensureSchema();
        if (dbError != null) {
            log("Cannot use the database (" + Database.describe() + "): " + dbError);
            log("Start MySQL (USBWebserver) and run the server again.");
            return;
        }
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            log("SmartShip server listening on port " + PORT + " (database " + Database.describe() + ")");
            while (true) {
                Socket client = serverSocket.accept();
                log("Client connected: " + client.getInetAddress().getHostAddress());
                Thread t = new Thread(new ClientHandler(client, userController), "client-" + client.getPort());
                t.setDaemon(true);
                t.start();
            }
        } catch (IOException e) {
            log("Server stopped: " + e.getMessage());
        }
    }

    private static void log(String msg) {
        System.out.println("[" + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")) + "] " + msg);
    }

    // ===========================
    // One thread per client
    // ===========================
    private static class ClientHandler implements Runnable {

        private final Socket socket;
        private final UserController userController;

        ClientHandler(Socket socket, UserController userController) {
            this.socket = socket;
            this.userController = userController;
        }

        @Override
        public void run() {
            try (ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream())) {
                out.flush();
                try (ObjectInputStream in = new ObjectInputStream(socket.getInputStream())) {
                    while (true) {
                        String command;
                        try {
                            command = in.readUTF();
                        } catch (EOFException e) {
                            break;
                        }
                        switch (command) {
                            case "PING" -> { out.writeUTF("PONG"); out.flush(); }
                            case "LOGIN" -> handleLogin(in, out);
                            case "BYE" -> { return; }
                            default -> log("Unknown command: " + command);
                        }
                    }
                }
            } catch (IOException e) {
                log("Connection error: " + e.getMessage());
            } finally {
                try { socket.close(); } catch (IOException ignored) {}
                log("Client disconnected.");
            }
        }

        private void handleLogin(ObjectInputStream in, ObjectOutputStream out) throws IOException {
            String identifier = in.readUTF();
            String password = in.readUTF();

            UserController.LoginResult result = userController.login(identifier, password);
            if (!result.ok()) {
                log("Login failed for '" + identifier + "'");
                out.writeBoolean(false);
                out.writeUTF(result.message());
                out.flush();
                return;
            }

            Object user = result.user();
            String role = user instanceof Customer ? "CUSTOMER"
                        : user instanceof Clerk    ? "CLERK"
                        : user instanceof Manager  ? "MANAGER"
                        : "DRIVER";
            log("Login OK: " + identifier + " (" + role + ")");
            out.writeBoolean(true);
            out.writeUTF(role);
            out.writeObject(user);
            out.reset();     // forget sent objects, so the next login sends fresh data
            out.flush();
        }
    }

    public static void main(String[] args) {
        new SmartShipServer().start();
    }
}
