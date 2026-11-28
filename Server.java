package server;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.function.Consumer;

/** Accepts one chat client and sends and receives UTF messages. */
public class Server implements AutoCloseable {
    private static final String EXIT_MESSAGE = "Over";

    private final int port;
    private final Consumer<String> onMessage;
    private final Consumer<String> onStatus;
    private volatile ServerSocket serverSocket;
    private volatile Socket clientSocket;
    private DataInputStream input;
    private DataOutputStream output;

    public Server(int port, Consumer<String> onMessage, Consumer<String> onStatus) {
        this.port = port;
        this.onMessage = onMessage;
        this.onStatus = onStatus;

        Thread serverThread = new Thread(this::start, "chat-server");
        serverThread.start();
    }

    private void start() {
        try (ServerSocket listeningSocket = new ServerSocket(port)) {
            serverSocket = listeningSocket;
            onStatus.accept("Listening on port " + port + "...");

            Socket acceptedSocket = listeningSocket.accept();
            clientSocket = acceptedSocket;
            input = new DataInputStream(acceptedSocket.getInputStream());
            output = new DataOutputStream(acceptedSocket.getOutputStream());
            onStatus.accept("Client connected: " + acceptedSocket.getInetAddress());

            String message;
            while (!acceptedSocket.isClosed()) {
                message = input.readUTF();
                if (message.equalsIgnoreCase(EXIT_MESSAGE)) {
                    onStatus.accept("Client ended the conversation.");
                    break;
                }
                onMessage.accept(message);
            }
        } catch (IOException e) {
            if (serverSocket != null && !serverSocket.isClosed()) {
                onStatus.accept("Server error: " + e.getMessage());
            }
        } finally {
            closeClientSocket();
            serverSocket = null;
        }
    }

    public synchronized void sendMessage(String message) throws IOException {
        if (output == null || clientSocket == null || clientSocket.isClosed()) {
            throw new IOException("No client is connected.");
        }
        output.writeUTF(message);
        output.flush();
    }

    @Override
    public synchronized void close() {
        try {
            if (output != null && clientSocket != null && !clientSocket.isClosed()) {
                output.writeUTF(EXIT_MESSAGE);
                output.flush();
            }
        } catch (IOException ignored) {
            // The client may already have disconnected.
        }
        closeClientSocket();
        ServerSocket listeningSocket = serverSocket;
        if (listeningSocket != null) {
            try {
                listeningSocket.close();
            } catch (IOException ignored) {
                // The listening socket is already closing.
            }
        }
    }

    private void closeClientSocket() {
        Socket socket = clientSocket;
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException ignored) {
                // The client socket is already closing.
            }
        }
    }

    public static void main(String[] args) {
        new Server(5000, System.out::println, System.out::println);
    }
}
