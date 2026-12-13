package com.competicoes.model;

import java.time.LocalDateTime;

public class ItemListaDesejos extends EntidadeBase {
    private int usuarioId;
    private int competicaoId;
    private PrioridadeDesejo prioridade;
    private String observacao;
    private Competicao competicao;

    public ItemListaDesejos() {
        super();
        this.prioridade = PrioridadeDesejo.MEDIA;
        this.observacao = "";
    }

    public ItemListaDesejos(
            int id,
            int usuarioId,
            int competicaoId,
            PrioridadeDesejo prioridade,
            String observacao,
            LocalDateTime criadoEm,
            Competicao competicao
    ) {
        super(id, criadoEm);
        this.usuarioId = usuarioId;
        this.competicaoId = competicaoId;
        this.prioridade = prioridade != null ? prioridade : PrioridadeDesejo.MEDIA;
        this.observacao = observacao != null ? observacao : "";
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

    public PrioridadeDesejo getPrioridade() {
        return prioridade;
    }

    public void setPrioridade(PrioridadeDesejo prioridade) {
        this.prioridade = prioridade;
    }

    public String getObservacao() {
        return observacao;
    }

    public void setObservacao(String observacao) {
        this.observacao = observacao;
    }

    public Competicao getCompeticao() {
        return competicao;
    }

    public void setCompeticao(Competicao competicao) {
        this.competicao = competicao;
    }
}
