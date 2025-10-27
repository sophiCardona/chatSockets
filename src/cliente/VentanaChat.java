package cliente;

import javax.swing.*;
import java.awt.*;

public class VentanaChat extends JFrame {

    private final JTextArea areaChat;
    private final JTextField campoMensaje;
    private final JButton botonEnviar;
    private final ClienteChat cliente;

    public VentanaChat(ClienteChat cliente) {
        super("Cliente de Chat");
        this.cliente = cliente;

        // --- componentes ---
        areaChat = new JTextArea();
        areaChat.setEditable(false);
        areaChat.setLineWrap(true);
        areaChat.setWrapStyleWord(true);
        areaChat.setFont(new Font("Segoe UI", Font.PLAIN, 18));  // 🔹 texto grande
        JScrollPane scroll = new JScrollPane(areaChat);
        scroll.setBorder(BorderFactory.createEmptyBorder(12, 12, 0, 12));

        campoMensaje = new JTextField();
        campoMensaje.setFont(new Font("Segoe UI", Font.PLAIN, 16));

        botonEnviar = new JButton("Enviar");
        botonEnviar.setFont(new Font("Segoe UI", Font.BOLD, 16));

        // --- eventos ---
        botonEnviar.addActionListener(e -> enviarMensaje());
        campoMensaje.addActionListener(e -> enviarMensaje());

        JPanel panelInferior = new JPanel(new BorderLayout(8, 8));
        panelInferior.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        panelInferior.add(campoMensaje, BorderLayout.CENTER);
        panelInferior.add(botonEnviar, BorderLayout.EAST);

        // --- layout general ---
        add(scroll, BorderLayout.CENTER);
        add(panelInferior, BorderLayout.SOUTH);

        setSize(960, 640);              // 🔹 ventana más grande
        setMinimumSize(new Dimension(720, 480));
        setResizable(true);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setVisible(true);

        campoMensaje.requestFocusInWindow();
    }

    private void enviarMensaje() {
        String msg = campoMensaje.getText().trim();
        if (!msg.isEmpty()) {
            cliente.enviar(msg);
            campoMensaje.setText("");
        }
    }

    public void mostrarMensaje(String msg) {
        SwingUtilities.invokeLater(() -> {
            areaChat.append(msg + "\n");
            areaChat.setCaretPosition(areaChat.getDocument().getLength()); // autoscroll
        });
    }
}
