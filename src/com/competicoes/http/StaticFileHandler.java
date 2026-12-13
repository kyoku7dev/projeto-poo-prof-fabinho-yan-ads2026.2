package com.competicoes.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class StaticFileHandler implements HttpHandler {
    private final Path diretorioBase;

    public StaticFileHandler(String caminhoFrontend) {
        this.diretorioBase = Paths.get(caminhoFrontend).toAbsolutePath().normalize();
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            enviarTexto(exchange, 405, "Método não permitido.");
            return;
        }

        String reqPath = exchange.getRequestURI().getPath();
        if ("/".equals(reqPath) || reqPath == null || reqPath.isEmpty()) {
            reqPath = "/index.html";
        }
        if (reqPath.startsWith("/")) {
            reqPath = reqPath.substring(1);
        }

        Path alvo = diretorioBase.resolve(reqPath).normalize();
        if (!alvo.startsWith(diretorioBase) || !Files.exists(alvo) || Files.isDirectory(alvo)) {
            Path fallback = diretorioBase.resolve("index.html");
            if (!reqPath.contains(".") && Files.exists(fallback)) {
                alvo = fallback;
            } else {
                enviarTexto(exchange, 404, "Arquivo não encontrado.");
                return;
            }
        }

        byte[] bytes = Files.readAllBytes(alvo);
        exchange.getResponseHeaders().set("Content-Type", detectarContentType(alvo.toString()));
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String detectarContentType(String nomeArquivo) {
        String lower = nomeArquivo.toLowerCase();
        if (lower.endsWith(".html")) {
            return "text/html; charset=UTF-8";
        }
        if (lower.endsWith(".css")) {
            return "text/css; charset=UTF-8";
        }
        if (lower.endsWith(".js")) {
            return "application/javascript; charset=UTF-8";
        }
        if (lower.endsWith(".svg")) {
            return "image/svg+xml";
        }
        if (lower.endsWith(".png")) {
            return "image/png";
        }
        if (lower.endsWith(".json")) {
            return "application/json; charset=UTF-8";
        }
        return "application/octet-stream";
    }

    private static void enviarTexto(HttpExchange exchange, int status, String texto) throws IOException {
        byte[] bytes = texto.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
