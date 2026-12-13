package com.competicoes.model;

import java.time.LocalDateTime;

public class Usuario extends EntidadeBase {
    private String nome;
    private String email;
    private String organizacao;
    private NivelAcesso nivelAcesso;

    public Usuario() {
        super();
        this.nivelAcesso = NivelAcesso.PARTICIPANTE;
    }

    public Usuario(int id, String nome, String email, String organizacao, NivelAcesso nivelAcesso, LocalDateTime criadoEm) {
        super(id, criadoEm);
        this.nome = nome;
        this.email = email;
        this.organizacao = organizacao;
        this.nivelAcesso = nivelAcesso != null ? nivelAcesso : NivelAcesso.PARTICIPANTE;
    }

    public boolean podeAcessarPreVenda() {
        return nivelAcesso == NivelAcesso.VIP_PRE_ACESSO || nivelAcesso == NivelAcesso.ORGANIZADOR;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getOrganizacao() {
        return organizacao;
    }

    public void setOrganizacao(String organizacao) {
        this.organizacao = organizacao;
    }

    public NivelAcesso getNivelAcesso() {
        return nivelAcesso;
    }

    public void setNivelAcesso(NivelAcesso nivelAcesso) {
        this.nivelAcesso = nivelAcesso;
    }
}
