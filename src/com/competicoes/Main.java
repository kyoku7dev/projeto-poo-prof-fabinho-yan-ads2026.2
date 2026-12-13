package com.competicoes;

import com.competicoes.config.ConfiguracaoSistema;
import com.competicoes.dao.CompeticaoDAO;
import com.competicoes.dao.ConexaoMySQL;
import com.competicoes.dao.InscricaoDAO;
import com.competicoes.dao.ListaDesejosDAO;
import com.competicoes.dao.UsuarioDAO;
import com.competicoes.http.ApiHandler;
import com.competicoes.http.ServidorAplicacao;
import com.competicoes.http.StaticFileHandler;
import com.competicoes.service.CompeticaoService;
import com.competicoes.service.InscricaoService;
import com.competicoes.service.ListaDesejosService;
import com.competicoes.service.UsuarioService;

import java.io.IOException;

public class Main {
    public static void main(String[] args) throws IOException {
        ConfiguracaoSistema config = ConfiguracaoSistema.carregar("config/database.properties");
        ConexaoMySQL.inicializar(config);
        ConexaoMySQL conexao = ConexaoMySQL.getInstancia();

        UsuarioDAO usuarioDAO = new UsuarioDAO(conexao);
        CompeticaoDAO competicaoDAO = new CompeticaoDAO(conexao);
        ListaDesejosDAO listaDesejosDAO = new ListaDesejosDAO(conexao);
        InscricaoDAO inscricaoDAO = new InscricaoDAO(conexao);

        UsuarioService usuarioService = new UsuarioService(usuarioDAO);
        CompeticaoService competicaoService = new CompeticaoService(competicaoDAO);
        ListaDesejosService listaDesejosService = new ListaDesejosService(listaDesejosDAO, usuarioService, competicaoService);
        InscricaoService inscricaoService = new InscricaoService(inscricaoDAO, usuarioService, competicaoService);

        ApiHandler apiHandler = new ApiHandler(usuarioService, competicaoService, listaDesejosService, inscricaoService);
        StaticFileHandler staticFileHandler = new StaticFileHandler("frontend");

        ServidorAplicacao servidor = new ServidorAplicacao(config.getServerPort(), apiHandler, staticFileHandler);
        servidor.iniciar();

        System.out.println("====================================================");
        System.out.println(" Sistema de Inscrição e Pré-Acesso em Competições");
        System.out.println(" Backend Java puro iniciado em: http://localhost:" + servidor.getPorta());
        System.out.println(" Banco MySQL: " + config.getDbHost() + ":" + config.getDbPort() + "/" + config.getDbName());
        System.out.println(" Status MySQL: " + (conexao.testarConexao() ? "CONECTADO" : "AGUARDANDO BANCO (verifique MySQL e schema.sql)"));
        System.out.println("====================================================");
    }
}
