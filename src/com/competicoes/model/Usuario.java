package com.competicoes.model;

import java.time.LocalDateTime;

public class Usuario extends EntidadeBase {
    private String nome;
    private String email;
    private String senha;
    private PapelUsuario papel;
    private String telefone;
    private String cidade;
    private String clubeAssessoria;
    private TamanhoCamiseta tamanhoCamiseta;
    private String emailNotificacoes;
    private boolean notifPreAcesso;
    private boolean notifConfirmacao;
    private boolean notifLembrete;

    public Usuario() {
        super();
        this.papel = PapelUsuario.USUARIO;
        this.tamanhoCamiseta = TamanhoCamiseta.M;
        this.notifPreAcesso = true;
        this.notifConfirmacao = true;
        this.notifLembrete = true;
    }

    public Usuario(
            int id,
            String nome,
            String email,
            String senha,
            PapelUsuario papel,
            String telefone,
            String cidade,
            String clubeAssessoria,
            TamanhoCamiseta tamanhoCamiseta,
            String emailNotificacoes,
            boolean notifPreAcesso,
            boolean notifConfirmacao,
            boolean notifLembrete,
            LocalDateTime criadoEm
    ) {
        super(id, criadoEm);
        this.nome = nome;
        this.email = email;
        this.senha = senha;
        this.papel = papel != null ? papel : PapelUsuario.USUARIO;
        this.telefone = telefone != null ? telefone : "";
        this.cidade = cidade != null ? cidade : "";
        this.clubeAssessoria = clubeAssessoria != null ? clubeAssessoria : "";
        this.tamanhoCamiseta = tamanhoCamiseta != null ? tamanhoCamiseta : TamanhoCamiseta.M;
        this.emailNotificacoes = emailNotificacoes != null && !emailNotificacoes.isEmpty() ? emailNotificacoes : email;
        this.notifPreAcesso = notifPreAcesso;
        this.notifConfirmacao = notifConfirmacao;
        this.notifLembrete = notifLembrete;
    }

    public boolean isAdministrador() {
        return papel == PapelUsuario.ADMINISTRADOR;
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

    public String getSenha() {
        return senha;
    }

    public void setSenha(String senha) {
        this.senha = senha;
    }

    public PapelUsuario getPapel() {
        return papel;
    }

    public void setPapel(PapelUsuario papel) {
        this.papel = papel;
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    public String getCidade() {
        return cidade;
    }

    public void setCidade(String cidade) {
        this.cidade = cidade;
    }

    public String getClubeAssessoria() {
        return clubeAssessoria;
    }

    public void setClubeAssessoria(String clubeAssessoria) {
        this.clubeAssessoria = clubeAssessoria;
    }

    public TamanhoCamiseta getTamanhoCamiseta() {
        return tamanhoCamiseta;
    }

    public void setTamanhoCamiseta(TamanhoCamiseta tamanhoCamiseta) {
        this.tamanhoCamiseta = tamanhoCamiseta;
    }

    public String getEmailNotificacoes() {
        return emailNotificacoes;
    }

    public void setEmailNotificacoes(String emailNotificacoes) {
        this.emailNotificacoes = emailNotificacoes;
    }

    public boolean isNotifPreAcesso() {
        return notifPreAcesso;
    }

    public void setNotifPreAcesso(boolean notifPreAcesso) {
        this.notifPreAcesso = notifPreAcesso;
    }

    public boolean isNotifConfirmacao() {
        return notifConfirmacao;
    }

    public void setNotifConfirmacao(boolean notifConfirmacao) {
        this.notifConfirmacao = notifConfirmacao;
    }

    public boolean isNotifLembrete() {
        return notifLembrete;
    }

    public void setNotifLembrete(boolean notifLembrete) {
        this.notifLembrete = notifLembrete;
    }
}
