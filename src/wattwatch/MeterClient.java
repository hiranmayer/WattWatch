
package wattwatch;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class MeterClient {

    public static void main(String[] args) {

        // Default connection settings
        String host = "localhost";
        int port = 5050;
        String meterId = "METER_101";
        double powerWatts = 1500;

        // Read command-line arguments
        try {

            if (args.length >= 1) {
                host = args[0];
            }

            if (args.length >= 2) {
                port = Integer.parseInt(args[1]);
            }

            if (args.length >= 3) {
                meterId = args[2];
            }

            if (args.length >= 4) {
                powerWatts = Double.parseDouble(args[3]);
            }

            if (port < 1 || port > 65535
                    || !meterId.matches("[A-Za-z0-9_-]{1,30}")
                    || !Double.isFinite(powerWatts)
                    || powerWatts < 0) {

                System.out.println("Invalid client configuration.");
                return;
            }

        } catch (NumberFormatException e) {

            System.out.println("Invalid command-line argument.");
            return;
        }

        System.out.println("======================================");
        System.out.println("       WATTWATCH SMART METER");
        System.out.println("======================================");
        System.out.println("Meter ID : " + meterId);
        System.out.println("Power    : " + powerWatts + " W");
        System.out.println("Server   : " + host + ":" + port);
        System.out.println("--------------------------------------");

        // Establish TCP connection
        try (
            Socket socket = new Socket(host, port);

            PrintWriter output = new PrintWriter(
                    socket.getOutputStream(), true);

            BufferedReader input = new BufferedReader(
                    new InputStreamReader(socket.getInputStream()))
        ) {

            System.out.println("[CONNECTED] Successfully connected to server.");

            // Simulate five electricity readings
            for (int i = 1; i <= 5; i++) {

                String message = String.format(
                        java.util.Locale.US,
                        "READING|%s|%.2f|60",
                        meterId, powerWatts);

                System.out.println("\n[TX] " + message);

                output.println(message);

                // Receive acknowledgment
                String response;

                while ((response = input.readLine()) != null) {

                    System.out.println("[RX] " + response);

                    // An ACK completes this reading exchange.
                    // ALERT may follow ACK, so check for both.
                    if (response.startsWith("ACK|")) {
                        break;
                    }
                }

                if (response == null) {
                    throw new java.io.IOException(
                            "Server disconnected.");
                }

                // Receive optional high-load alert
                if (powerWatts > BillingEngine.HIGH_LOAD_THRESHOLD) {

                    response = input.readLine();

                    if (response != null) {
                        System.out.println("[RX] " + response);
                    }
                }

                Thread.sleep(1000);
            }

            // Query final electricity bill
            System.out.println("\n[TX] QUERY_BILL|" + meterId);

            output.println("QUERY_BILL|" + meterId);

            String billResponse = input.readLine();

            if (billResponse != null) {
                System.out.println("[RX] " + billResponse);
            }

            System.out.println("\n[DISCONNECTED] Meter session completed.");

        } catch (java.net.ConnectException e) {

            System.out.println("[ERROR] Cannot connect to server.");
            System.out.println("Make sure WattWatchServer is running.");

        } catch (Exception e) {

            System.out.println("[ERROR] " + e.getMessage());
        }
    }
}
