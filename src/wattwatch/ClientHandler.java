
package wattwatch;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Map;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.DoubleAdder;

public class ClientHandler implements Runnable {

    private final Socket socket;

    // Shared meter consumption across all client threads
    private static final ConcurrentHashMap<String, DoubleAdder>
            meterUsage = new ConcurrentHashMap<>();

    // Constructor
    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    // Load previously saved meter usage from CSV
    public static void initializeStorage() throws IOException {

        Map<String, Double> savedUsage = CsvStorage.loadUsage();

        for (Map.Entry<String, Double> entry : savedUsage.entrySet()) {

            DoubleAdder adder = new DoubleAdder();
            adder.add(entry.getValue());

            meterUsage.put(entry.getKey(), adder);
        }

        System.out.println("[CSV] Previous meter data loaded: "
                + savedUsage.size() + " meters.");
    }

    @Override
    public void run() {

        String meterId = "UNKNOWN";

        try (
            BufferedReader input = new BufferedReader(
                    new InputStreamReader(socket.getInputStream()));

            PrintWriter output = new PrintWriter(
                    socket.getOutputStream(), true)
        ) {

            System.out.println("[SERVER] Handling client: "
                    + socket.getInetAddress());

            String message;

            // Continuously receive messages from this client
            while ((message = input.readLine()) != null) {

                System.out.println("[RX] " + message);

                String[] parts = message.split("\\|");

                try {

                    if (parts.length == 0) {
                        output.println("ERROR|INVALID_MESSAGE");
                        continue;
                    }

                    switch (parts[0]) {

                        case "READING":

                            if (parts.length != 4) {
                                output.println("ERROR|INVALID_READING_FORMAT");
                                break;
                            }

                            meterId = parts[1];

                            double power = Double.parseDouble(parts[2]);
                            int interval = Integer.parseInt(parts[3]);

                            if (!meterId.matches("[A-Za-z0-9_-]{1,30}")
                                    || !Double.isFinite(power)
                                    || power < 0
                                    || interval < 0
                                    || interval > 86400) {

                                output.println("ERROR|INVALID_READING");
                                break;
                            }

                            double energy =
                                    BillingEngine.calculateEnergyKWh(
                                            power, interval);

                            DoubleAdder usage = meterUsage.computeIfAbsent(
                                    meterId, key -> new DoubleAdder());

                            usage.add(energy);

                            double totalKWh = usage.sum();

                            double bill =
                                    BillingEngine.calculateBill(totalKWh);

                            // Save reading to CSV
                            CsvStorage.appendReading(
                                    meterId,
                                    power,
                                    interval,
                                    energy,
                                    totalKWh,
                                    bill
                            );

                            System.out.println(
                                    "[CSV] Reading saved for " + meterId);

                            // Send acknowledgment to client
                            output.println(String.format(
                                    Locale.US,
                                    "ACK|%s|%.4f|%.2f",
                                    meterId, totalKWh, bill));

                            System.out.println(String.format(
                                    Locale.US,
                                    "[TX] ACK sent to %s | %.4f kWh | Rs. %.2f",
                                    meterId, totalKWh, bill));

                            // Check for high-power consumption
                            if (BillingEngine.isHighLoad(power)) {

                                String alert = String.format(
                                        Locale.US,
                                        "ALERT|%s|HIGH_LOAD|%.2f",
                                        meterId, power);

                                output.println(alert);

                                System.out.println("[ALERT] " + alert);
                            }

                            break;

                        case "QUERY_BILL":

                            if (parts.length != 2
                                    || !parts[1].matches(
                                            "[A-Za-z0-9_-]{1,30}")) {

                                output.println("ERROR|INVALID_QUERY");
                                break;
                            }

                            meterId = parts[1];

                            DoubleAdder existingUsage =
                                    meterUsage.get(meterId);

                            double queryTotal = existingUsage == null
                                    ? 0.0 : existingUsage.sum();

                            double queryBill =
                                    BillingEngine.calculateBill(queryTotal);

                            output.println(String.format(
                                    Locale.US,
                                    "BILL|%s|%.4f|%.2f",
                                    meterId, queryTotal, queryBill));

                            break;

                        case "STATUS":

                            output.println("STATUS|METER_COUNT|"
                                    + meterUsage.size());

                            for (String id : meterUsage.keySet()) {

                                DoubleAdder current = meterUsage.get(id);

                                if (current != null) {
                                    double currentTotal = current.sum();

                                    output.println(String.format(
                                            Locale.US,
                                            "METER|%s|%.4f|%.2f",
                                            id,
                                            currentTotal,
                                            BillingEngine.calculateBill(
                                                    currentTotal)));
                                }
                            }

                            output.println("STATUS_END");
                            break;

                        default:

                            output.println("ERROR|UNKNOWN_COMMAND");
                    }

                } catch (NumberFormatException e) {

                    output.println("ERROR|INVALID_NUMBER");

                } catch (IllegalArgumentException e) {

                    output.println("ERROR|INVALID_READING");

                } catch (Exception e) {

                    System.out.println("[ERROR] Request processing failed: "
                            + e.getMessage());

                    output.println("ERROR|PROCESSING_FAILED");
                }
            }

        } catch (IOException e) {

            System.out.println("[DISCONNECT] Client connection closed: "
                    + e.getMessage());

        } finally {

            try {
                socket.close();
            } catch (IOException e) {
                System.out.println("[ERROR] Could not close socket.");
            }

            System.out.println("[SERVER] Client handler stopped.");
        }
    }
}
