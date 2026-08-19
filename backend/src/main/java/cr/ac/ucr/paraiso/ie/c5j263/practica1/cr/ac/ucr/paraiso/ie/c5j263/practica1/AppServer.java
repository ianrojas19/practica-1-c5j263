package cr.ac.ucr.paraiso.ie.c5j263.practica1.cr.ac.ucr.paraiso.ie.c5j263.practica1;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import com.google.gson.Gson;

public class AppServer {
    public static void main(String[] args) throws IOException {
        // Inicializar servidor en el puerto 8080
        HttpServer server = HttpServer.create(
                new InetSocketAddress(8080), 0);
        // Mapear rutas
        server.createContext("/", new StaticFileHandler());
        server.createContext("/api/submit", new ApiHandler());
        server.setExecutor(null); // Usar ejecutor por defecto
        System.out.println("Servidor en: http://localhost:8080");
        server.start();
    }

    // Handler para servir HTML y CSS
    static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/")) {
                path = "/index.html";
            }
            // Buscar los archivos en la carpeta frontend vecina del backend
            File file = new File("../frontend" + path);
            if (!file.exists() || file.isDirectory()) {
                String err = "404 - Archivo no encontrado";
                exchange.sendResponseHeaders(404, err.length());
                OutputStream os = exchange.getResponseBody();
                os.write(err.getBytes());
                os.close();
                return;
            }
            // Detectar el tipo MIME correcto
            String mime = "text/plain";
            if (path.endsWith(".html"))
                mime = "text/html";
            else if (path.endsWith(".css"))
                mime = "text/css";
            else if (path.endsWith(".js"))
                mime = "text/javascript";
            exchange.getResponseHeaders().set("Content-Type", mime);
            byte[] bytes = Files.readAllBytes(file.toPath());
            exchange.sendResponseHeaders(200, bytes.length);
            OutputStream os = exchange.getResponseBody();
            os.write(bytes);
            os.close();
        }
    }

    // Handler para procesar el JSON del Frontend
    static class ApiHandler implements HttpHandler {
        private final Gson gson = new Gson();

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            // Solo permitir solicitudes de tipo POST
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(405, -1); // 405 Method Not Allowed
                return;
            }
            // Leer cuerpo de la petición HTTP
            InputStreamReader reader = new InputStreamReader(
                    exchange.getRequestBody(), StandardCharsets.UTF_8);
            // Convertir JSON a objeto Java
            UserData data = gson.fromJson(reader, UserData.class);
            reader.close();
            // Lógica de negocio (Crear saludo)
            String greeting = "¡Hola, " + data.nombre + "! "
                    + "Hemos registrado su correo: " + data.correo;
            JsonResponse responseObj = new JsonResponse(
                    "success", greeting);
            String responseJson = gson.toJson(responseObj);
            // Enviar respuesta en formato JSON
            byte[] bytes = responseJson.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            OutputStream os = exchange.getResponseBody();
            os.write(bytes);
            os.close();
        }
    }

    // Estructuras de datos para mapeo de JSON (DTOs)
    static class UserData {
        String nombre;
        String correo;
    }

    static class JsonResponse {
        String status;
        String message;

        JsonResponse(String status, String message) {
            this.status = status;
            this.message = message;
        }
    }
}
