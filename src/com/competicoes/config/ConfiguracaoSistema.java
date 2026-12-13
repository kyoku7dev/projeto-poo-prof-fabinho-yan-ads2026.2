package com.competicoes.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class ConfiguracaoSistema {
    private final String dbHost;
    private final int dbPort;
    private final String dbName;
    private final String dbUser;
    private final String dbPassword;
    private final int serverPort;

    private ConfiguracaoSistema(
            String dbHost,
            int dbPort,
            String dbName,
            String dbUser,
            String dbPassword,
            int serverPort
    ) {
        this.dbHost = dbHost;
        this.dbPort = dbPort;
        this.dbName = dbName;
        this.dbUser = dbUser;
        this.dbPassword = dbPassword;
        this.serverPort = serverPort;
    }

    public static ConfiguracaoSistema carregar(String caminhoArquivo) {
        Properties props = new Properties();
        try (InputStream input = new FileInputStream(caminhoArquivo)) {
            props.load(input);
        } catch (IOException ignored) {
        }

        String host = obterValor(props, "db.host", "DB_HOST", "localhost");
        int port = parseIntSeguro(obterValor(props, "db.port", "DB_PORT", "3306"), 3306);
        String name = obterValor(props, "db.name", "DB_NAME", "sistema_competicoes");
        String user = obterValor(props, "db.user", "DB_USER", "root");
        String password = obterValor(props, "db.password", "DB_PASSWORD", "");
        int httpPort = parseIntSeguro(obterValor(props, "server.port", "SERVER_PORT", "8080"), 8080);

        return new ConfiguracaoSistema(host, port, name, user, password, httpPort);
    }

    private static String obterValor(Properties props, String propKey, String envKey, String padrao) {
        String env = System.getenv(envKey);
        if (env != null && !env.trim().isEmpty()) {
            return env.trim();
        }
        String prop = props.getProperty(propKey);
        if (prop != null) {
            return prop.trim();
        }
        return padrao;
    }

    private static int parseIntSeguro(String valor, int padrao) {
        try {
            return Integer.parseInt(valor);
        } catch (NumberFormatException e) {
            return padrao;
        }
    }

    public String getJdbcUrl() {
        return "jdbc:mysql://" + dbHost + ":" + dbPort + "/" + dbName
                + "?useSSL=false&allowPublicKeyRetrieval=true&useUnicode=true&characterEncoding=UTF-8&serverTimezone=America/Sao_Paulo";
    }

    public String getDbHost() {
        return dbHost;
    }

    public int getDbPort() {
        return dbPort;
    }

    public String getDbName() {
        return dbName;
    }

    public String getDbUser() {
        return dbUser;
    }

    public String getDbPassword() {
        return dbPassword;
    }

    public int getServerPort() {
        return serverPort;
    }
}
