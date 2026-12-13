package com.competicoes;

import com.competicoes.config.ConfiguracaoSistema;
import com.competicoes.dao.CompeticaoDAO;
import com.competicoes.dao.ConexaoMySQL;
import com.competicoes.dao.InscricaoDAO;
import com.competicoes.dao.ListaDesejosDAO;
import com.competicoes.dao.LogEmailDAO;
import com.competicoes.dao.MetodoPagamentoDAO;
import com.competicoes.dao.UsuarioDAO;
import com.competicoes.http.ApiHandler;
import com.competicoes.http.ServidorAplicacao;
import com.competicoes.http.StaticFileHandler;
import com.competicoes.service.CompeticaoService;
import com.competicoes.service.InscricaoService;
import com.competicoes.service.ListaDesejosService;
import com.competicoes.service.LogEmailService;
import com.competicoes.service.MetodoPagamentoService;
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
        MetodoPagamentoDAO metodoPagamentoDAO = new MetodoPagamentoDAO(conexao);
        LogEmailDAO logEmailDAO = new LogEmailDAO(conexao);

        UsuarioService usuarioService = new UsuarioService(usuarioDAO);
        CompeticaoService competicaoService = new CompeticaoService(competicaoDAO, usuarioService);
        ListaDesejosService listaDesejosService = new ListaDesejosService(listaDesejosDAO, usuarioService, competicaoService);
        MetodoPagamentoService metodoPagamentoService = new MetodoPagamentoService(metodoPagamentoDAO, usuarioService);
        LogEmailService logEmailService = new LogEmailService(logEmailDAO, usuarioService);
        InscricaoService inscricaoService = new InscricaoService(
                inscricaoDAO,
                usuarioService,
                competicaoService,
                metodoPagamentoService,
                logEmailService
        );

        ApiHandler apiHandler = new ApiHandler(
                usuarioService,
                competicaoService,
                listaDesejosService,
                inscricaoService,
                metodoPagamentoService,
                logEmailService
        );
        StaticFileHandler staticFileHandler = new StaticFileHandler("frontend");

        ServidorAplicacao servidor = new ServidorAplicacao(config.getServerPort(), apiHandler, staticFileHandler);
        servidor.iniciar();

        System.out.println("====================================================");
        System.out.println(" RunPass - Inscricao e pre-acesso em corridas");
        System.out.println(" Backend Java puro iniciado em: http://localhost:" + servidor.getPorta());
        System.out.println(" Banco MySQL: " + config.getDbHost() + ":" + config.getDbPort() + "/" + config.getDbName());
        System.out.println(" Status MySQL: " + (conexao.testarConexao() ? "CONECTADO" : "AGUARDANDO BANCO (verifique MySQL e schema.sql)"));
        System.out.println("====================================================");
    }
}
