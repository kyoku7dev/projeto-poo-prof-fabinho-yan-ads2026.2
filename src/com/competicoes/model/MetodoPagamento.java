package com.competicoes.model;

import java.time.LocalDateTime;

public class MetodoPagamento extends EntidadeBase {
    private int usuarioId;
    private TipoPagamento tipo;
    private String apelido;
    private String titular;
    private String ultimosDigitos;
    private String bandeira;
    private String chavePix;
    private boolean principal;

    public MetodoPagamento() {
        super();
    }

    public MetodoPagamento(
            int id,
            int usuarioId,
            TipoPagamento tipo,
            String apelido,
            String titular,
            String ultimosDigitos,
            String bandeira,
            String chavePix,
            boolean principal,
            LocalDateTime criadoEm
    ) {
        super(id, criadoEm);
        this.usuarioId = usuarioId;
        this.tipo = tipo;
        this.apelido = apelido;
        this.titular = titular != null ? titular : "";
        this.ultimosDigitos = ultimosDigitos != null ? ultimosDigitos : "";
        this.bandeira = bandeira != null ? bandeira : "";
        this.chavePix = chavePix != null ? chavePix : "";
        this.principal = principal;
    }

    public String resumoFormatado() {
        if (tipo == TipoPagamento.CARTAO_CREDITO) {
            return bandeira + " •••• " + ultimosDigitos + " (" + apelido + ")";
        }
        if (tipo == TipoPagamento.PIX) {
            return "PIX: " + apelido;
        }
        return "Boleto Bancário: " + apelido;
    }

    public int getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(int usuarioId) {
        this.usuarioId = usuarioId;
    }

    public TipoPagamento getTipo() {
        return tipo;
    }

    public void setTipo(TipoPagamento tipo) {
        this.tipo = tipo;
    }

    public String getApelido() {
        return apelido;
    }

    public void setApelido(String apelido) {
        this.apelido = apelido;
    }

    public String getTitular() {
        return titular;
    }

    public void setTitular(String titular) {
        this.titular = titular;
    }

    public String getUltimosDigitos() {
        return ultimosDigitos;
    }

    public void setUltimosDigitos(String ultimosDigitos) {
        this.ultimosDigitos = ultimosDigitos;
    }

    public String getBandeira() {
        return bandeira;
    }

    public void setBandeira(String bandeira) {
        this.bandeira = bandeira;
    }

    public String getChavePix() {
        return chavePix;
    }

    public void setChavePix(String chavePix) {
        this.chavePix = chavePix;
    }

    public boolean isPrincipal() {
        return principal;
    }

    public void setPrincipal(boolean principal) {
        this.principal = principal;
    }
}
