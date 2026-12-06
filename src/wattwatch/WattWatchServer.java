
package wattwatch;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WattWatchServer {

    private static final int DEFAULT_PORT = 5050;

    // Thread pool for handling multiple meter clients
    private static final ExecutorService threadPool =
            Executors.newCachedThreadPool();

    
public static void main(String[] args) {

    int port = DEFAULT_PORT;

    if (args.length > 0) {
        try {
            port = Integer.parseInt(args[0]);

            if (port < 1 || port > 65535) {
                throw new NumberFormatException();
            }

        } catch (NumberFormatException e) {
            System.out.println("Invalid port number.");
            return;
        }
    }

    System.out.println("======================================");
    System.out.println("       WATTWATCH TCP SERVER");
    System.out.println("======================================");

    try {

        // Restore previously saved meter readings
        ClientHandler.initializeStorage();

        try (ServerSocket serverSocket = new ServerSocket(port)) {

            System.out.println("[SERVER] Listening on port " + port);
            System.out.println("[SERVER] Waiting for meter connections...");
            System.out.println("--------------------------------------");

            while (true) {

                Socket clientSocket = serverSocket.accept();

                System.out.println("[CONNECT] New client connected: "
                        + clientSocket.getInetAddress()
                        + ":" + clientSocket.getPort());

                threadPool.execute(
                        new ClientHandler(clientSocket)
                );
            }
        }

    } catch (IOException e) {

        System.out.println("[SERVER ERROR] " + e.getMessage());

    } finally {

        threadPool.shutdown();
        System.out.println("[SERVER] Server shutting down.");
    }
}
}
