package com.competicoes.model;

import java.time.LocalDateTime;

public class Inscricao extends EntidadeBase {
    private int usuarioId;
    private int competicaoId;
    private TipoReserva tipoReserva;
    private StatusInscricao status;
    private String codigoReserva;
    private String observacao;
    private LocalDateTime expiraEm;
    private Competicao competicao;

    public Inscricao() {
        super();
        this.observacao = "";
    }

    public Inscricao(
            int id,
            int usuarioId,
            int competicaoId,
            TipoReserva tipoReserva,
            StatusInscricao status,
            String codigoReserva,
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
}
