package server;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Insets;
import java.io.IOException;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

public class ServerGui extends JFrame {
    private static final Color CHAT_BACKGROUND = new Color(239, 234, 226);
    private final JPanel messagesPanel = new JPanel();
    private final JTextField messageField = new JTextField();
    private Server server;

    public ServerGui() {
        setTitle("Chat Server");
        setSize(420, 600);
        setMinimumSize(new java.awt.Dimension(320, 400));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        JLabel header = new JLabel("  Chat Server", SwingConstants.LEFT);
        header.setOpaque(true);
        header.setBackground(new Color(7, 94, 84));
        header.setForeground(Color.WHITE);
        header.setFont(new Font("SansSerif", Font.BOLD, 18));
        header.setBorder(BorderFactory.createEmptyBorder(14, 8, 14, 8));
        add(header, BorderLayout.NORTH);

        messagesPanel.setLayout(new BoxLayout(messagesPanel, BoxLayout.Y_AXIS));
        messagesPanel.setBackground(CHAT_BACKGROUND);
        messagesPanel.setBorder(BorderFactory.createEmptyBorder(12, 10, 12, 10));

        JScrollPane scrollPane = new JScrollPane(messagesPanel);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(CHAT_BACKGROUND);
        add(scrollPane, BorderLayout.CENTER);

        JButton sendButton = new JButton("Send");
        sendButton.setForeground(Color.WHITE);
        sendButton.setBackground(new Color(7, 94, 84));
        sendButton.setFocusPainted(false);
        sendButton.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));

        JPanel inputPanel = new JPanel(new BorderLayout(8, 0));
        inputPanel.setBackground(new Color(245, 245, 245));
        inputPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        messageField.setFont(new Font("SansSerif", Font.PLAIN, 14));
        messageField.setMargin(new Insets(9, 10, 9, 10));
        inputPanel.add(messageField, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);
        add(inputPanel, BorderLayout.SOUTH);

        sendButton.addActionListener(event -> sendMessage());
        messageField.addActionListener(event -> sendMessage());

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent event) {
                server.close();
            }
        });

        addMessageLabel("Starting server...", false);
        server = new Server(5000,
                message -> SwingUtilities.invokeLater(
                        () -> addMessageLabel("Client: " + message, false)),
                status -> SwingUtilities.invokeLater(
                        () -> addMessageLabel(status, false)));
    }

    private void sendMessage() {
        String message = messageField.getText().trim();
        if (message.isEmpty()) {
            return;
        }
        try {
            server.sendMessage(message);
            addMessageLabel("You: " + message, true);
            messageField.setText("");
        } catch (IOException e) {
            addMessageLabel("Message could not be sent: " + e.getMessage(), false);
        }
    }

    private void addMessageLabel(String text, boolean outgoing) {
        JLabel messageLabel = new JLabel("<html><div style='width: 240px;'>"
                + escapeHtml(text) + "</div></html>");
        messageLabel.setOpaque(true);
        messageLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));
        messageLabel.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));
        messageLabel.setBackground(outgoing ? new Color(220, 248, 198) : Color.WHITE);

        JPanel row = new JPanel(new FlowLayout(
                outgoing ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 4));
        row.setBackground(CHAT_BACKGROUND);
        row.add(messageLabel);
        messagesPanel.add(row);
        messagesPanel.add(Box.createVerticalStrut(3));
        messagesPanel.revalidate();
        messagesPanel.repaint();
        SwingUtilities.invokeLater(() ->
                messageLabel.scrollRectToVisible(messageLabel.getBounds()));
    }

    private String escapeHtml(String text) {
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\n", "<br>");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ServerGui().setVisible(true));
    }
}
