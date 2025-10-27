package cliente;

import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.net.Socket;

public class ClienteChat {

    private Socket socket;
    private BufferedReader input;
    private PrintWriter output;
    private VentanaChat ventana;

    private static final int MAX_INTENTOS = 3;

    public ClienteChat(String host, int puerto) {
        try {
            // Look & Feel del sistema (se ve mejor)
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) {}

            socket = new Socket(host, puerto);
            input  = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            output = new PrintWriter(socket.getOutputStream(), true);

            // ✅ primero autenticar (no lanzamos lector aún)
            if (!autenticarUsuario()) {
                JOptionPane.showMessageDialog(null, "❌ No se pudo autenticar. Cerrando aplicación.");
                socket.close();
                return;
            }

            // ✅ si login fue exitoso, lanzar interfaz
            ventana = new VentanaChat(this);
            ventana.mostrarMensaje("✅ Conectado al servidor " + host + ":" + puerto);

            // Lanzar lector en segundo plano
            new Thread(this::leerMensajes, "lector-servidor").start();

        } catch (IOException e) {
            JOptionPane.showMessageDialog(null, "Error conectando al servidor: " + e.getMessage());
        }
    }

    /** Proceso de login esperando tokens AUTH_OK / AUTH_FAIL */
    private boolean autenticarUsuario() {
        int intentos = 0;

        try {
            while (intentos < MAX_INTENTOS) {
                String usuario = JOptionPane.showInputDialog(null, "Usuario:", "Login", JOptionPane.QUESTION_MESSAGE);
                String clave   = JOptionPane.showInputDialog(null, "Contraseña:", "Login", JOptionPane.QUESTION_MESSAGE);

                if (usuario == null || clave == null) {
                    JOptionPane.showMessageDialog(null, "⚠️ Cancelado por el usuario.");
                    return false;
                }

                // Mandamos credenciales
                output.println(usuario);
                output.println(clave);

                // Esperamos hasta recibir AUTH_OK o AUTH_FAIL
                String linea;
                while ((linea = input.readLine()) != null) {
                    if ("AUTH_OK".equals(linea)) {
                        // Opcional: mostramos un aviso agradable
                        JOptionPane.showMessageDialog(null, "🔓 Autenticado como " + usuario);
                        return true;
                    }
                    if ("AUTH_FAIL".equals(linea) || linea.startsWith("❌") || linea.startsWith("⚠️")) {
                        JOptionPane.showMessageDialog(null, "❌ Usuario o contraseña inválidos.");
                        intentos++;
                        break; // volver a pedir credenciales
                    }
                    // Ignoramos banners/prompts; el hilo lector mostrará lo demás después
                    // (Bienvenido, comandos, etc., vendrán luego del AUTH_OK)
                }
            }

            // Límite de intentos
            JOptionPane.showMessageDialog(null, "⚠️ Límite de intentos alcanzado. Cerrando aplicación.");
            socket.close();
            System.exit(0);
            return false;

        } catch (IOException e) {
            JOptionPane.showMessageDialog(null, "❌ Error durante autenticación: " + e.getMessage());
            return false;
        }
    }

    public void enviar(String msg) {
        if (output != null && msg != null && !msg.trim().isEmpty()) output.println(msg);
    }

    private void leerMensajes() {
        try {
            String mensaje;
            while ((mensaje = input.readLine()) != null) {
                if (ventana != null) ventana.mostrarMensaje(mensaje);
            }
        } catch (IOException e) {
            if (ventana != null) ventana.mostrarMensaje("❌ Desconectado del servidor.");
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            // Diálogo de IP más grande y redimensionable
            JTextField campoIP = new JTextField(32);
            campoIP.setFont(new Font("Segoe UI", Font.PLAIN, 16));
            JPanel panel = new JPanel(new BorderLayout(8, 8));
            JLabel lbl = new JLabel("Ingrese la IP o dominio del servidor:");
            lbl.setFont(new Font("Segoe UI", Font.PLAIN, 16));
            panel.setBorder(BorderFactory.createEmptyBorder(12,12,12,12));
            panel.add(lbl, BorderLayout.NORTH);
            panel.add(campoIP, BorderLayout.CENTER);

            JDialog dialog = new JDialog((Frame) null, "Conexión al servidor", true);
            dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
            dialog.getContentPane().add(panel, BorderLayout.CENTER);

            JButton botonConectar = new JButton("Conectar");
            botonConectar.setFont(new Font("Segoe UI", Font.BOLD, 16));
            botonConectar.addActionListener(e -> dialog.dispose());
            JPanel panelBoton = new JPanel();
            panelBoton.add(botonConectar);
            dialog.getContentPane().add(panelBoton, BorderLayout.SOUTH);

            dialog.setSize(520, 180);
            dialog.setResizable(true);
            dialog.setLocationRelativeTo(null);
            dialog.setVisible(true);

            String host = campoIP.getText().trim();
            if (host.isEmpty()) {
                JOptionPane.showMessageDialog(null, "❌ Debe ingresar la IP o dominio del servidor.");
                return;
            }

            new ClienteChat(host, 8070);
        });
    }
}
