package com.competicoes.service;

import com.competicoes.dao.LogEmailDAO;
import com.competicoes.exception.RegraNegocioException;
import com.competicoes.model.NotificacaoEmail;
import com.competicoes.model.Usuario;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class LogEmailService {
    private static final Logger LOGGER = LoggerFactory.getLogger(LogEmailService.class);
    private final LogEmailDAO logEmailDAO;
    private final UsuarioService usuarioService;
    private final EmailSenderService emailSenderService;

    public LogEmailService(LogEmailDAO logEmailDAO, UsuarioService usuarioService,
                           EmailSenderService emailSenderService) {
        this.logEmailDAO = logEmailDAO;
        this.usuarioService = usuarioService;
        this.emailSenderService = emailSenderService;
    }

    public List<NotificacaoEmail> listarPorUsuario(int usuarioId) {
        usuarioService.buscarPorId(usuarioId);
        return logEmailDAO.listarPorUsuario(usuarioId);
    }

    public NotificacaoEmail enviarTeste(int usuarioId) {
        Usuario usuario = usuarioService.buscarPorId(usuarioId);
        String destinatario = destinoDoUsuario(usuario);
        String assunto = "Teste de configuração de e-mail — RunPass";
        String mensagem = "Olá, " + usuario.getNome()
                + "! Suas notificações do RunPass estão configuradas para este endereço.";
        emailSenderService.enviar(destinatario, assunto, mensagem);
        return logEmailDAO.registrar(usuario.getId(), destinatario, assunto, mensagem);
    }

    public void registrarSeAtivo(Usuario usuario, String tipo, String assunto, String mensagem) {
        boolean ativo = ("PRE_ACESSO".equals(tipo) && usuario.isNotifPreAcesso())
                || ("CONFIRMACAO".equals(tipo) && usuario.isNotifConfirmacao())
                || ("LEMBRETE".equals(tipo) && usuario.isNotifLembrete());
        if (!ativo) {
            return;
        }

        String destinatario = destinoDoUsuario(usuario);
        try {
            emailSenderService.enviar(destinatario, assunto, mensagem);
            logEmailDAO.registrar(usuario.getId(), destinatario, assunto, mensagem);
        } catch (RegraNegocioException e) {
            LOGGER.warn("Notificação não enviada para {}: {}", destinatario, e.getMessage());
        }
    }

    private static String destinoDoUsuario(Usuario usuario) {
        if (usuario.getEmailNotificacoes() != null && !usuario.getEmailNotificacoes().trim().isEmpty()) {
            return usuario.getEmailNotificacoes().trim();
        }
        return usuario.getEmail();
    }
}
