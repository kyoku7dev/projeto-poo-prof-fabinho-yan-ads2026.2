package com.competicoes;

import com.competicoes.config.ConfiguracaoSistema;
import com.competicoes.dao.ConexaoMySQL;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication(exclude = DataSourceAutoConfiguration.class)
public class Main {
    public static void main(String[] args) {
        SpringApplication.run(Main.class, args);
    }

    @Bean
    CommandLineRunner mostrarStatus(ConfiguracaoSistema config, ConexaoMySQL conexao) {
        return args -> {
            System.out.println("RunPass iniciado em http://localhost:" + config.getServerPort());
            System.out.println("Banco MySQL: " + config.getDbHost() + ":" + config.getDbPort()
                    + "/" + config.getDbName());
            System.out.println("Status MySQL: " + (conexao.testarConexao()
                    ? "CONECTADO" : "SEM CONEXAO (verifique MySQL e schema.sql)"));
        };
    }
}
