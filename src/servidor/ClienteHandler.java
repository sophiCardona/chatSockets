package servidor;

import java.io.*;
import java.net.Socket;

public class ClienteHandler implements Runnable {

    private final Socket socket;
    private String username;
    private BufferedReader input;
    private PrintWriter output;

    public ClienteHandler(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {
        try {
            input  = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            output = new PrintWriter(socket.getOutputStream(), true);

            // Banner / prompts (opcionales, solo informativos)
            output.println("=== Servidor de Chat ===");
            output.println("Usuario:");
            username = input.readLine();

            output.println("Contraseña:");
            String password = input.readLine();

            // 🔒 Validar usuario antes de aceptar
            if (!autenticar(username, password)) {
                output.println("AUTH_FAIL");
                output.println("❌ Credenciales inválidas o usuario inexistente.");
                socket.close();
                ServidorChat.semaforo.release();
                return;
            }

            synchronized (ServidorChat.usuarios) {
                if (ServidorChat.usuarios.containsKey(username)) {
                    output.println("AUTH_FAIL");
                    output.println("⚠️ Este usuario ya está conectado.");
                    socket.close();
                    ServidorChat.semaforo.release();
                    return;
                }
                ServidorChat.usuarios.put(username, this);
            }

            // ✅ Respuesta de autenticación clara para el cliente
            output.println("AUTH_OK");
            // El propio usuario también recibe el "se ha unido"
            output.println("🔔 " + username + " se ha unido al chat.");
            output.println("✅ Bienvenido " + username + "!");
            output.println("Comandos: /usuarios, /msg <usuario> <mensaje>, /salir");

            // Aviso al resto
            broadcast("🔔 " + username + " se ha unido al chat.", this);

            // ----------------- Bucle de mensajes -----------------
            String mensaje;
            while ((mensaje = input.readLine()) != null) {
                if (mensaje.equalsIgnoreCase("/salir")) break;

                if (mensaje.equalsIgnoreCase("/usuarios")) {
                    output.println("👥 Conectados: " + ServidorChat.usuarios.keySet());
                } else if (mensaje.startsWith("/msg ")) {
                    String[] partes = mensaje.split(" ", 3);
                    if (partes.length == 3) enviarPrivado(partes[1], partes[2]);
                    else output.println("Formato: /msg <usuario> <mensaje>");
                } else {
                    broadcast("[" + username + "]: " + mensaje, this);
                }
            }

        } catch (IOException e) {
            System.err.println("⚠️ Cliente desconectado: " + username);
        } finally {
            ServidorChat.usuarios.remove(username);
            broadcast("🚪 " + username + " salió del chat.", this);
            ServidorChat.semaforo.release();
            try { socket.close(); } catch (IOException ignored) {}
        }
    }

    private boolean autenticar(String user, String pass) {
        return ServidorChat.credenciales.containsKey(user)
                && ServidorChat.credenciales.get(user).equals(pass);
    }

    private void broadcast(String mensaje, ClienteHandler remitente) {
        ServidorChat.usuarios.values().forEach(u -> {
            if (u != remitente) u.output.println(mensaje);
        });
        System.out.println(mensaje);
    }

    private void enviarPrivado(String destino, String mensaje) {
        ClienteHandler receptor = ServidorChat.usuarios.get(destino);
        if (receptor != null) {
            receptor.output.println("💬 (Privado de " + username + "): " + mensaje);
            output.println("📤 (A " + destino + "): " + mensaje);
        } else {
            output.println("❌ Usuario no encontrado.");
        }
    }
}
