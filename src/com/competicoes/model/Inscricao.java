package com.competicoes.model;

import java.time.LocalDateTime;

public class Inscricao extends EntidadeBase {
    private int usuarioId;
    private int competicaoId;
    private TipoReserva tipoReserva;
    private StatusInscricao status;
    private String codigoReserva;
    private String metodoPagamento;
    private StatusPagamento statusPagamento;
    private String observacao;
    private LocalDateTime expiraEm;
    private Competicao competicao;
    private String nomeParticipante;
    private String emailParticipante;

    public Inscricao() {
        super();
        this.metodoPagamento = "A definir";
        this.statusPagamento = StatusPagamento.PENDENTE;
        this.observacao = "";
    }

    public Inscricao(
            int id,
            int usuarioId,
            int competicaoId,
            TipoReserva tipoReserva,
            StatusInscricao status,
            String codigoReserva,
            String metodoPagamento,
            StatusPagamento statusPagamento,
            String observacao,
            LocalDateTime expiraEm,
            LocalDateTime criadoEm,
            Competicao competicao
    ) {
        super(id, criadoEm);
        this.usuarioId = usuarioId;
        this.competicaoId = competicaoId;
        this.tipoReserva = tipoReserva;
        this.status = status;
        this.codigoReserva = codigoReserva;
        this.metodoPagamento = metodoPagamento != null ? metodoPagamento : "A definir";
        this.statusPagamento = statusPagamento != null ? statusPagamento : StatusPagamento.PENDENTE;
        this.observacao = observacao != null ? observacao : "";
        this.expiraEm = expiraEm;
        this.competicao = competicao;
    }

    public int getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(int usuarioId) {
        this.usuarioId = usuarioId;
    }

    public int getCompeticaoId() {
        return competicaoId;
    }

    public void setCompeticaoId(int competicaoId) {
        this.competicaoId = competicaoId;
    }

    public TipoReserva getTipoReserva() {
        return tipoReserva;
    }

    public void setTipoReserva(TipoReserva tipoReserva) {
        this.tipoReserva = tipoReserva;
    }

    public StatusInscricao getStatus() {
        return status;
    }

    public void setStatus(StatusInscricao status) {
        this.status = status;
    }

    public String getCodigoReserva() {
        return codigoReserva;
    }

    public void setCodigoReserva(String codigoReserva) {
        this.codigoReserva = codigoReserva;
    }

    public String getMetodoPagamento() {
        return metodoPagamento;
    }

    public void setMetodoPagamento(String metodoPagamento) {
        this.metodoPagamento = metodoPagamento;
    }

    public StatusPagamento getStatusPagamento() {
        return statusPagamento;
    }

    public void setStatusPagamento(StatusPagamento statusPagamento) {
        this.statusPagamento = statusPagamento;
    }

    public String getObservacao() {
        return observacao;
    }

    public void setObservacao(String observacao) {
        this.observacao = observacao;
    }

    public LocalDateTime getExpiraEm() {
        return expiraEm;
    }

    public void setExpiraEm(LocalDateTime expiraEm) {
        this.expiraEm = expiraEm;
    }

    public Competicao getCompeticao() {
        return competicao;
    }

    public void setCompeticao(Competicao competicao) {
        this.competicao = competicao;
    }

    public String getNomeParticipante() {
        return nomeParticipante;
    }

    public void setNomeParticipante(String nomeParticipante) {
        this.nomeParticipante = nomeParticipante;
    }

    public String getEmailParticipante() {
        return emailParticipante;
    }

    public void setEmailParticipante(String emailParticipante) {
        this.emailParticipante = emailParticipante;
    }
}
