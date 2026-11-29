package network;

import controller.UserController;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * SmartShipClient
 * ---------------
 * The desktop app's connection to SmartShipServer.
 *
 * One connection is opened and reused for every login (the original opened
 * a new socket every time the login screen was shown and never closed it).
 * If the server is not running, login falls back to checking the database
 * directly, so the app still works on a single machine.
 */
public final class SmartShipClient {

    private static final String HOST = "127.0.0.1";
    private static final int TIMEOUT_MS = 1500;

    private static Socket socket;
    private static ObjectOutputStream out;
    private static ObjectInputStream in;

    private SmartShipClient() {}

    /** True if connected (connects on first call). */
    public static synchronized boolean isConnected() {
        if (socket != null && !socket.isClosed()) {
            try {
                out.writeUTF("PING");
                out.flush();
                if ("PONG".equals(in.readUTF())) return true;
            } catch (IOException e) {
                close();
            }
        }
        try {
            socket = new Socket();
            socket.connect(new InetSocketAddress(HOST, SmartShipServer.PORT), TIMEOUT_MS);
            socket.setSoTimeout(15_000);
            out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            in = new ObjectInputStream(socket.getInputStream());
            System.out.println("[Client] Connected to SmartShip server.");
            return true;
        } catch (IOException e) {
            close();
            return false;
        }
    }

    /**
     * Logs in through the server if it is running, otherwise directly.
     * Returns the same LoginResult either way.
     */
    public static synchronized UserController.LoginResult login(String identifier, String password,
                                                               UserController localFallback) {
        if (isConnected()) {
            try {
                out.writeUTF("LOGIN");
                out.writeUTF(identifier);
                out.writeUTF(password);
                out.flush();
                if (!in.readBoolean()) {
                    return new UserController.LoginResult(null, in.readUTF());
                }
                in.readUTF();                         // role – the object's class already tells us
                Object user = in.readObject();
                return new UserController.LoginResult(user, null);
            } catch (IOException | ClassNotFoundException e) {
                System.err.println("[Client] Server error, using direct login: " + e.getMessage());
                close();
            }
        }
        return localFallback.login(identifier, password);
    }

    public static synchronized void close() {
        try {
            if (out != null) { out.writeUTF("BYE"); out.flush(); }
        } catch (IOException ignored) {}
        try { if (socket != null) socket.close(); } catch (IOException ignored) {}
        socket = null;
        out = null;
        in = null;
    }
}
