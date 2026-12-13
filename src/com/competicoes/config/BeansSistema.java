package com.competicoes.config;

import com.competicoes.dao.*;
import com.competicoes.http.ApiHandler;
import com.competicoes.service.*;
import org.springframework.core.env.Environment;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;

@Configuration
@PropertySource(value = "file:config/database.properties", ignoreResourceNotFound = true)
public class BeansSistema {
    @Bean
    public ConfiguracaoSistema configuracaoSistema() {
        return ConfiguracaoSistema.carregar("config/database.properties");
    }

    @Bean
    public ConexaoMySQL conexaoMySQL(ConfiguracaoSistema configuracao) {
        ConexaoMySQL.inicializar(configuracao);
        return ConexaoMySQL.getInstancia();
    }

    @Bean
    public UsuarioDAO usuarioDAO(ConexaoMySQL conexao) { return new UsuarioDAO(conexao); }

    @Bean
    public CompeticaoDAO competicaoDAO(ConexaoMySQL conexao) { return new CompeticaoDAO(conexao); }

    @Bean
    public ListaDesejosDAO listaDesejosDAO(ConexaoMySQL conexao) { return new ListaDesejosDAO(conexao); }

    @Bean
    public InscricaoDAO inscricaoDAO(ConexaoMySQL conexao) { return new InscricaoDAO(conexao); }

    @Bean
    public MetodoPagamentoDAO metodoPagamentoDAO(ConexaoMySQL conexao) { return new MetodoPagamentoDAO(conexao); }

    @Bean
    public LogEmailDAO logEmailDAO(ConexaoMySQL conexao) { return new LogEmailDAO(conexao); }

    @Bean
    public UsuarioService usuarioService(UsuarioDAO dao) { return new UsuarioService(dao); }

    @Bean
    public CompeticaoService competicaoService(CompeticaoDAO dao, UsuarioService usuarios) {
        return new CompeticaoService(dao, usuarios);
    }

    @Bean
    public ListaDesejosService listaDesejosService(ListaDesejosDAO dao, UsuarioService usuarios,
                                                   CompeticaoService competicoes) {
        return new ListaDesejosService(dao, usuarios, competicoes);
    }

    @Bean
    public MetodoPagamentoService metodoPagamentoService(MetodoPagamentoDAO dao, UsuarioService usuarios) {
        return new MetodoPagamentoService(dao, usuarios);
    }

    @Bean
    public LogEmailService logEmailService(LogEmailDAO dao, UsuarioService usuarios,
                                           EmailSenderService emailSenderService) {
        return new LogEmailService(dao, usuarios, emailSenderService);
    }

    @Bean
    public EmailSenderService emailSenderService(JavaMailSender mailSender, Environment environment) {
        return new EmailSenderService(mailSender, environment);
    }

    @Bean
    public EmailTemplateService emailTemplateService() {
        return new EmailTemplateService();
    }

    @Bean
    public InscricaoService inscricaoService(InscricaoDAO dao, UsuarioService usuarios,
                                              CompeticaoService competicoes, MetodoPagamentoService pagamentos,
                                              LogEmailService emails, EmailTemplateService templates) {
        return new InscricaoService(dao, usuarios, competicoes, pagamentos, emails, templates);
    }

    @Bean
    public ApiHandler apiHandler(UsuarioService usuarios, CompeticaoService competicoes,
                                 ListaDesejosService desejos, InscricaoService inscricoes,
                                 MetodoPagamentoService pagamentos, LogEmailService emails) {
        return new ApiHandler(usuarios, competicoes, desejos, inscricoes, pagamentos, emails);
    }
}
