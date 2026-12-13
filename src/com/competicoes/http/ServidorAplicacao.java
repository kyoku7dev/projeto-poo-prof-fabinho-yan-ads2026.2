package com.competicoes.http;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

public class ServidorAplicacao {
    private final int porta;
    private final ApiHandler apiHandler;
    private final StaticFileHandler staticFileHandler;
    private HttpServer server;

    public ServidorAplicacao(int porta, ApiHandler apiHandler, StaticFileHandler staticFileHandler) {
        this.porta = porta;
        this.apiHandler = apiHandler;
        this.staticFileHandler = staticFileHandler;
    }

    public void iniciar() throws IOException {
        server = HttpServer.create(new InetSocketAddress(porta), 0);
        server.createContext("/api/", apiHandler);
        server.createContext("/", staticFileHandler);
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
    }

    public int getPorta() {
        return porta;
    }
}
