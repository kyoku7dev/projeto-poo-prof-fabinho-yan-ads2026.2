package com.competicoes.service;

import com.competicoes.dao.LogEmailDAO;
import com.competicoes.model.NotificacaoEmail;
import com.competicoes.model.Usuario;

import java.util.List;

public class LogEmailService {
    private final LogEmailDAO logEmailDAO;
    private final UsuarioService usuarioService;

    public LogEmailService(LogEmailDAO logEmailDAO, UsuarioService usuarioService) {
        this.logEmailDAO = logEmailDAO;
        this.usuarioService = usuarioService;
    }

    public List<NotificacaoEmail> listarPorUsuario(int usuarioId) {
        usuarioService.buscarPorId(usuarioId);
        return logEmailDAO.listarPorUsuario(usuarioId);
    }

    public NotificacaoEmail enviarTeste(int usuarioId) {
        Usuario usuario = usuarioService.buscarPorId(usuarioId);
        String dest = destinoDoUsuario(usuario);
        return logEmailDAO.registrar(
                usuario.getId(),
                dest,
                "Teste de configuração de e-mail — RunPass",
                "Olá, " + usuario.getNome() + "! Suas notificações do RunPass estão configuradas para este endereço."
        );
    }

    public void registrarSeAtivo(Usuario usuario, String tipo, String assunto, String mensagem) {
        boolean enviar = false;
        if ("PRE_ACESSO".equals(tipo) && usuario.isNotifPreAcesso()) {
            enviar = true;
        } else if ("CONFIRMACAO".equals(tipo) && usuario.isNotifConfirmacao()) {
            enviar = true;
        } else if ("LEMBRETE".equals(tipo) && usuario.isNotifLembrete()) {
            enviar = true;
        }
        if (enviar) {
            logEmailDAO.registrar(usuario.getId(), destinoDoUsuario(usuario), assunto, mensagem);
        }
    }

    private static String destinoDoUsuario(Usuario usuario) {
        if (usuario.getEmailNotificacoes() != null && !usuario.getEmailNotificacoes().trim().isEmpty()) {
            return usuario.getEmailNotificacoes().trim();
        }
        return usuario.getEmail();
    }
}
