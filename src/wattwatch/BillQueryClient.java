package wattwatch;

import java.io.*;
import java.net.Socket;

public class BillQueryClient {

    public static void main(String[] args) throws IOException {

        try (
            Socket socket = new Socket("localhost", 5050);
            PrintWriter output = new PrintWriter(
                    socket.getOutputStream(), true);
            BufferedReader input = new BufferedReader(
                    new InputStreamReader(socket.getInputStream()))
        ) {

            output.println("QUERY_BILL|METER_KITCHEN");

            System.out.println("[SERVER RESPONSE] " + input.readLine());
        }
    }
}
