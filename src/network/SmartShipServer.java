package network;

import controller.UserController;
import controller.DriverController;
import model.*;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;

public class SmartShipServer {

    private final UserController userController;
    private final DriverController driverController;

    public SmartShipServer() {
        
        this.userController = new UserController();
        this.driverController = new DriverController();
    }

    public void start() {
        try (ServerSocket serverSocket = new ServerSocket(8040)) {
            System.out.println("SmartShip Server started on port 8040...");

            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("Client connected: " + clientSocket.getInetAddress());

               
                new Thread(new ClientHandler(clientSocket, userController, driverController)).start();
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // ===========================
    // Client Handler (per thread)
    // ===========================
    private static class ClientHandler implements Runnable {

        private final Socket socket;
        private final UserController userController;
        private final DriverController driverController;

        ClientHandler(Socket socket,
                      UserController userController,
                      DriverController driverController) {
            this.socket = socket;
            this.userController = userController;
            this.driverController = driverController;
        }

        @Override
        public void run() {
            try (ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
                 ObjectInputStream in = new ObjectInputStream(socket.getInputStream())) {

                while (true) {
                    String command;
                    try {
                        command = in.readUTF();   
                    } catch (EOFException e) {
                        break; 
                    }

                    if ("LOGIN".equalsIgnoreCase(command)) {
                        handleLogin(in, out);
                    } else {
                        System.out.println("Unknown command: " + command);
                    }
                }

            } catch (IOException | ClassNotFoundException e) {
                e.printStackTrace();
            } finally {
                try { socket.close(); } catch (IOException ignored) {}
                System.out.println("Client disconnected.");
            }
        }

        private void handleLogin(ObjectInputStream in, ObjectOutputStream out)
                throws IOException, ClassNotFoundException {

            String identifier = in.readUTF();
            String password   = in.readUTF();

            
            userController.reloadCustomers();
            Object user = userController.login(identifier, password);

            
            if (user == null) {
                for (Driver d : driverController.getAllDrivers()) {
                    if (d.getUsername().equalsIgnoreCase(identifier)
                            && d.getPassword().equals(password)) {
                        user = d;
                        break;
                    }
                }
            }

            if (user == null) {
                out.writeBoolean(false);  
                out.flush();
                return;
            }

            
            out.writeBoolean(true);

            if (user instanceof Customer c) {
                out.writeUTF("CUSTOMER");
                out.writeObject(c);
            } else if (user instanceof Clerk cl) {
                out.writeUTF("CLERK");
                out.writeObject(cl);
            } else if (user instanceof Manager m) {
                out.writeUTF("MANAGER");
                out.writeObject(m);
            } else if (user instanceof Driver d) {
                out.writeUTF("DRIVER");
                out.writeObject(d);
            } else {
                out.writeUTF("UNKNOWN");
            }
            out.flush();
        }
    }

    public static void main(String[] args) {
        new SmartShipServer().start();
    }
}
