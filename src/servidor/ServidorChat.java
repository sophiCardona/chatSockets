package servidor;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.*;
import java.util.*;

public class ServidorChat {

    public static final int PUERTO = 8070;
    public static final int MAX_CLIENTES = 10;
    protected static final ExecutorService pool = Executors.newFixedThreadPool(MAX_CLIENTES);
    protected static final Semaphore semaforo = new Semaphore(MAX_CLIENTES);

    public static final ConcurrentHashMap<String, ClienteHandler> usuarios = new ConcurrentHashMap<>();
    public static final ConcurrentHashMap<String, String> credenciales = new ConcurrentHashMap<>();

    public static void main(String[] args) {
        cargarUsuariosDesdeCSV("usuarios.csv");

        try (ServerSocket serverSocket = new ServerSocket(PUERTO)) {
            System.out.println("✅ Servidor de chat iniciado en el puerto " + PUERTO);
            System.out.println("Usuarios registrados: " + credenciales.keySet());

            while (true) {
                Socket socket = serverSocket.accept();
                semaforo.acquire();
                pool.execute(new ClienteHandler(socket));
            }
        } catch (IOException e) {
            System.err.println("❌ Error en el servidor: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Carga usuarios válidos desde un CSV con formato: usuario,clave */
    private static void cargarUsuariosDesdeCSV(String nombreArchivo) {
        try {
            String baseDir = System.getProperty("user.dir");
            File archivo = new File(baseDir, nombreArchivo);
            System.out.println("🔍 Buscando archivo: " + archivo.getAbsolutePath());

            try (BufferedReader br = new BufferedReader(new FileReader(archivo))) {
                String linea = br.readLine(); // encabezado
                while ((linea = br.readLine()) != null) {
                    String[] partes = linea.split(",");
                    if (partes.length == 2) {
                        credenciales.put(partes[0].trim(), partes[1].trim());
                    }
                }
                System.out.println("📋 Usuarios cargados: " + credenciales.keySet());
            }
        } catch (IOException e) {
            System.err.println("⚠️ No se pudo leer el archivo de usuarios: " + e.getMessage());
        }
    }
}
