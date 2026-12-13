package com.competicoes.model;

import java.time.LocalDateTime;

public class NotificacaoEmail extends EntidadeBase {
    private int usuarioId;
    private String destinatario;
    private String assunto;
    private String mensagem;

    public NotificacaoEmail(
            int id,
            int usuarioId,
            String destinatario,
            String assunto,
            String mensagem,
            LocalDateTime enviadoEm
    ) {
        super(id, enviadoEm);
        this.usuarioId = usuarioId;
        this.destinatario = destinatario;
        this.assunto = assunto;
        this.mensagem = mensagem;
    }

    public int getUsuarioId() {
        return usuarioId;
    }

    public String getDestinatario() {
        return destinatario;
    }

    public String getAssunto() {
        return assunto;
    }

    public String getMensagem() {
        return mensagem;
    }
}
