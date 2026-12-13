package com.competicoes.dao;

import com.competicoes.config.ConfiguracaoSistema;
import com.competicoes.exception.PersistenciaException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class ConexaoMySQL {
    private static ConexaoMySQL instancia;
    private final ConfiguracaoSistema configuracao;

    private ConexaoMySQL(ConfiguracaoSistema configuracao) {
        this.configuracao = configuracao;
        try {
            Class.forName("com.mysql.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
            } catch (ClassNotFoundException ex) {
                throw new PersistenciaException("Driver JDBC do MySQL não encontrado no classpath.", ex);
            }
        }
    }

    public static synchronized void inicializar(ConfiguracaoSistema configuracao) {
        instancia = new ConexaoMySQL(configuracao);
    }

    public static ConexaoMySQL getInstancia() {
        if (instancia == null) {
            throw new IllegalStateException("ConexaoMySQL ainda não foi inicializada.");
        }
        return instancia;
    }

    public Connection abrirConexao() {
        try {
            return DriverManager.getConnection(
                    configuracao.getJdbcUrl(),
                    configuracao.getDbUser(),
                    configuracao.getDbPassword()
            );
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao conectar ao MySQL: " + e.getMessage(), e);
        }
    }

    public boolean testarConexao() {
        try (Connection conn = abrirConexao()) {
            return conn != null && !conn.isClosed();
        } catch (RuntimeException | SQLException e) {
            return false;
        }
    }
}
