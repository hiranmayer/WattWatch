# WattWatch

**A Java TCP Client–Server Electricity Usage Tracker**

WattWatch is a Computer Networks socket programming project that demonstrates communication between multiple electricity meter clients and a central Java server using **TCP sockets**. Meter clients send power readings to the server. The server calculates energy consumption, estimates electricity bills, detects high-load conditions, stores readings in a CSV file, and responds to client requests.

## Features

- TCP client–server communication using Java `Socket` and `ServerSocket`
- Multiple meter clients handled concurrently using an `ExecutorService`
- Energy consumption calculation in kilowatt-hours (kWh)
- Progressive slab-based illustrative billing
- High-load alerts when power exceeds the configured threshold
- CSV storage of readings and cumulative meter usage
- Bill enquiry using the `QUERY_BILL` command
- Server monitoring using the `STATUS` command
- Validation of incoming messages and invalid reading rejection

## Technology Stack

- **Language:** Java
- **Networking:** TCP sockets (`java.net.Socket`, `java.net.ServerSocket`)
- **Concurrency:** Java `ExecutorService`, `ConcurrentHashMap`, `DoubleAdder`
- **Storage:** CSV file
- **Default port:** `5050`

## Project Structure

```text
WattWatch/
├── src/
│   └── wattwatch/
│       ├── BillingEngine.java
│       ├── WattWatchServer.java
│       ├── ClientHandler.java
│       ├── MeterClient.java
│       ├── CsvStorage.java
│       └── BillQueryClient.java
├── data/
│   └── readings.csv       # Created/updated when the server stores readings
├── .gitignore
└── README.md
```

## How It Works

1. `WattWatchServer` creates a `ServerSocket` and listens on port `5050` by default.
2. A meter client connects to the server using a TCP `Socket`.
3. The client sends a newline-terminated text request containing its meter ID, power in watts, and interval in seconds.
4. The server accepts the connection and delegates it to a `ClientHandler`.
5. The handler validates the request, calculates energy and the estimated bill, updates that meter's cumulative usage, and stores the reading in CSV.
6. The server replies with an acknowledgement and, when applicable, a high-load alert.
7. Clients can also request a bill or ask the server for a status summary.

### Energy Calculation

The project uses:

```text
Energy (kWh) = Power (W) × Time (seconds) / 3,600,000
```

For example, a 900 W reading over 60 seconds produces:

```text
900 × 60 / 3,600,000 = 0.0150 kWh
```

### Illustrative Billing Configuration

The current prototype uses these example values:

| Consumption slab | Rate |
|---|---:|
| First 100 kWh | ₹4 per kWh |
| Next 100 kWh (100–200 kWh) | ₹6 per kWh |
| Above 200 kWh | ₹8 per kWh |
| Fixed charge | ₹50 |

The high-load alert threshold is **greater than 3000 W**.

> **Note:** These tariff values are illustrative settings for an academic project. They are not official BESCOM or other electricity-board tariffs.

## Build and Run

Run the commands from the root of the cloned repository.

### 1. Check Java

Install a JDK and verify that both commands are available:

```bash
java -version
javac -version
```

### 2. Compile the source files

```bash
mkdir -p out
javac -d out src/wattwatch/*.java
```

### 3. Start the server

Open Terminal 1:

```bash
java -cp out wattwatch.WattWatchServer
```

The server listens on port `5050` by default. It can also be started with a custom port:

```bash
java -cp out wattwatch.WattWatchServer 5051
```

### 4. Run a meter client

Open Terminal 2:

```bash
java -cp out wattwatch.MeterClient localhost 5050 METER_KITCHEN 900
```

Arguments are:

```text
MeterClient <host> <port> <meter_id> <power_watts>
```

The sample client sends five readings, each representing a 60-second interval, then requests the final bill.

### 5. Run multiple clients concurrently

With the server running, execute this in another Terminal window:

```bash
java -cp out wattwatch.MeterClient localhost 5050 METER_KITCHEN 900 &
java -cp out wattwatch.MeterClient localhost 5050 METER_AC 4500 &
java -cp out wattwatch.MeterClient localhost 5050 METER_LIGHTING 500 &
wait
```

The AC example exceeds the configured 3000 W threshold and should trigger a high-load alert.

## Text Protocol

Messages are plain text, with fields separated by `|` and each message terminated by a newline.

### Client-to-server commands

| Command | Purpose |
|---|---|
| `READING|<meter_id>|<power_watts>|<interval_seconds>` | Submit an electricity reading |
| `QUERY_BILL|<meter_id>` | Request cumulative usage and bill |
| `STATUS` | Request a summary of all known meters |

### Server responses

| Response | Purpose |
|---|---|
| `ACK|<meter_id>|<total_kWh>|<bill>` | Acknowledge a processed reading |
| `BILL|<meter_id>|<total_kWh>|<bill>` | Return the requested bill |
| `ALERT|<meter_id>|HIGH_LOAD|<power_watts>` | Report a high-load reading |
| `STATUS|METER_COUNT|<count>` | Begin a status response |
| `METER|<meter_id>|<total_kWh>|<bill>` | Report one meter's totals |
| `STATUS_END` | End the status response |
| `ERROR|<error_code>` | Report a rejected or invalid request |

## Socket Classes and Functions Used

- **`ServerSocket`** — creates the server's listening endpoint.
- **`ServerSocket.accept()`** — waits for a client connection and returns a connected `Socket`.
- **`Socket(host, port)`** — connects the meter client to the server.
- **`Socket.getInputStream()`** — obtains the incoming byte stream.
- **`Socket.getOutputStream()`** — obtains the outgoing byte stream.
- **`BufferedReader.readLine()`** — reads one newline-delimited protocol message.
- **`PrintWriter.println()`** — sends a newline-terminated message; auto-flush is enabled.
- **`Socket.close()`** — closes the connection after communication.
- **`ExecutorService`** — runs separate client handlers so multiple clients can be served concurrently.

## Testing

The following behaviour was exercised during development:

- Server startup and listening on port 5050
- Five readings from a meter client, with cumulative energy and bill acknowledgements
- CSV append and server restart recovery
- Three meter clients running concurrently
- High-load alerts for a 4500 W reading
- Status query returning three meter records
- Rejection of an unknown command, non-numeric power, invalid meter ID, and negative power
- Verification that rejected `METER_TEST` readings were not written to the CSV file

## Run the Bill Query Client

The included `BillQueryClient` sends a bill request for `METER_KITCHEN` to `localhost:5050`. With the server running:

```bash
java -cp out wattwatch.BillQueryClient
```

## Limitations

- This is an academic simulation; it does not connect to physical smart meters or a utility provider.
- The tariff values are illustrative and should be configured to match a specified tariff before real-world use.
- The current sample clients use `localhost`; clients on separate machines would need to connect to the server's reachable IP address and port.
- The text protocol is a simple demonstration protocol, not an authenticated or encrypted production protocol.

## Author

Created as a Computer Networks project to demonstrate Java TCP client–server socket programming.
