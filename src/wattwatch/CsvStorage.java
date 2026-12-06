
package wattwatch;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class CsvStorage {

    private static final Path FILE_PATH =
            Path.of("data", "readings.csv");

    // Create the CSV file if it does not exist
    private static void initializeFile() throws IOException {

        Files.createDirectories(FILE_PATH.getParent());

        if (!Files.exists(FILE_PATH)) {

            String header =
                    "MeterID,PowerWatts,IntervalSeconds,EnergyKWh,"
                    + "Timestamp,TotalKWh,Bill\n";

            Files.writeString(FILE_PATH, header,
                    StandardOpenOption.CREATE);
        }
    }

    // Load previously accumulated energy for every meter
    public static Map<String, Double> loadUsage()
            throws IOException {

        initializeFile();

        Map<String, Double> usage = new HashMap<>();

        try (BufferedReader reader =
                     Files.newBufferedReader(FILE_PATH)) {

            String line;

            // Skip CSV header
            reader.readLine();

            while ((line = reader.readLine()) != null) {

                String[] values = line.split(",", -1);

                if (values.length != 7) {
                    continue;
                }

                try {

                    String meterId = values[0];

                    double totalKWh =
                            Double.parseDouble(values[5]);

                    if (!meterId.matches("[A-Za-z0-9_-]{1,30}")
                            || !Double.isFinite(totalKWh)
                            || totalKWh < 0) {
                        continue;
                    }

                    usage.put(meterId, totalKWh);

                } catch (NumberFormatException e) {

                    System.out.println(
                            "[CSV] Skipping invalid record.");
                }
            }
        }

        return usage;
    }

    // Append every new reading to the CSV file
    public static synchronized void appendReading(
            String meterId,
            double power,
            int interval,
            double energy,
            double totalKWh,
            double bill) throws IOException {

        initializeFile();

        String record = String.format(
                Locale.US,
                "%s,%.2f,%d,%.4f,%s,%.4f,%.2f%n",
                meterId,
                power,
                interval,
                energy,
                Instant.now(),
                totalKWh,
                bill
        );

        Files.writeString(
                FILE_PATH,
                record,
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND
        );
    }
}
