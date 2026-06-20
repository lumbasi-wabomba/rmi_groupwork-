import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

final class LibraryClient {
    private final String host;
    private final int port;

    LibraryClient(String host, int port) {
        this.host = host;
        this.port = port;
    }

    ServerResponse send(String command) throws IOException {
        try (Socket socket = new Socket(host, port);
             BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter writer = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8)) {
            writer.println(command);

            String firstLine = reader.readLine();
            if (firstLine == null) {
                return ServerResponse.error("No response from server");
            }
            if (firstLine.startsWith("ERR|")) {
                return ServerResponse.error(firstLine.substring(4));
            }
            if (firstLine.startsWith("OK|")) {
                return ServerResponse.ok(firstLine.substring(3));
            }

            List<String> lines = new ArrayList<>();
            String line;
            while ((line = reader.readLine()) != null && !"END".equals(line)) {
                if (!line.isBlank()) {
                    lines.add(line);
                }
            }
            return ServerResponse.list(lines);
        }
    }

   
    List<String> sendList(String command) throws IOException {
        ServerResponse response = send(command);
        if (!response.ok) {
            throw new IOException(response.message);
        }
        return response.lines;
    }

    String sendMessage(String command) throws IOException {
        ServerResponse response = send(command);
        if (!response.ok) {
            throw new IOException(response.message);
        }
        return response.message;
    }
}

final class ServerResponse {
    final boolean ok;
    final String message;
    final List<String> lines;

    private ServerResponse(boolean ok, String message, List<String> lines) {
        this.ok = ok;
        this.message = message;
        this.lines = lines;
    }

    static ServerResponse ok(String message) {
        return new ServerResponse(true, message, new ArrayList<>());
    }

    static ServerResponse list(List<String> lines) {
        return new ServerResponse(true, "OK", lines);
    }

    static ServerResponse error(String message) {
        return new ServerResponse(false, message, new ArrayList<>());
    }
}
