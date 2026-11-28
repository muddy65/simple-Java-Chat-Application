package client;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.function.Consumer;

/** Maintains the socket connection used by the chat GUI. */
public class Client implements AutoCloseable {
    private static final String EXIT_MESSAGE = "Over";

    private final Socket socket;
    private final DataInputStream input;
    private final DataOutputStream output;
    private final Consumer<String> onMessage;
    private final Consumer<String> onStatus;

    public Client(String host, int port, Consumer<String> onMessage,
                  Consumer<String> onStatus) throws IOException {
        this.socket = new Socket(host, port);
        this.input = new DataInputStream(socket.getInputStream());
        this.output = new DataOutputStream(socket.getOutputStream());
        this.onMessage = onMessage;
        this.onStatus = onStatus;

        onStatus.accept("Connected to " + host + ":" + port);
        Thread receiver = new Thread(this::receiveMessages, "chat-client-receiver");
        receiver.setDaemon(true);
        receiver.start();
    }

    public synchronized void sendMessage(String message) throws IOException {
        if (socket.isClosed()) {
            throw new IOException("The connection is closed.");
        }
        output.writeUTF(message);
        output.flush();
    }

    private void receiveMessages() {
        try {
            while (!socket.isClosed()) {
                String message = input.readUTF();
                if (message.equalsIgnoreCase(EXIT_MESSAGE)) {
                    onStatus.accept("Server ended the conversation.");
                    break;
                }
                onMessage.accept(message);
            }
        } catch (IOException e) {
            if (!socket.isClosed()) {
                onStatus.accept("Disconnected from server.");
            }
        } finally {
            closeSocket();
        }
    }

    @Override
    public synchronized void close() {
        if (socket.isClosed()) {
            return;
        }
        try {
            output.writeUTF(EXIT_MESSAGE);
            output.flush();
        } catch (IOException ignored) {
            // The connection may already have been closed by the server.
        }
        closeSocket();
    }

    private void closeSocket() {
        try {
            socket.close();
        } catch (IOException ignored) {
            // The socket is already closing.
        }
    }
}
