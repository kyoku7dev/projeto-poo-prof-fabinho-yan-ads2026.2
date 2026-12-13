package com.competicoes.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public abstract class Competicao extends EntidadeBase implements Reservavel {
    private String titulo;
    private String distancia;
    private String categoria;
    private String descricao;
    private String cidade;
    private LocalDateTime dataEvento;
    private LocalDateTime inicioPreAcesso;
    private LocalDateTime fimPreAcesso;
    private int vagasTotais;
    private int vagasReservadas;
    private BigDecimal taxaInscricao;
    private StatusCompeticao status;
    private String organizador;

    protected Competicao() {
        super();
        this.distancia = "5K";
        this.cidade = "";
        this.taxaInscricao = BigDecimal.ZERO;
        this.status = StatusCompeticao.PRE_ACESSO;
    }

    protected Competicao(
            int id,
            String titulo,
            String distancia,
            String categoria,
            String descricao,
            String cidade,
            LocalDateTime dataEvento,
            LocalDateTime inicioPreAcesso,
            LocalDateTime fimPreAcesso,
            int vagasTotais,
            int vagasReservadas,
            BigDecimal taxaInscricao,
            StatusCompeticao status,
            String organizador,
            LocalDateTime criadoEm
    ) {
        super(id, criadoEm);
        this.titulo = titulo;
        this.distancia = distancia != null ? distancia : "5K";
        this.categoria = categoria;
        this.descricao = descricao;
        this.cidade = cidade != null ? cidade : "";
        this.dataEvento = dataEvento;
        this.inicioPreAcesso = inicioPreAcesso;
        this.fimPreAcesso = fimPreAcesso;
        this.vagasTotais = vagasTotais;
        this.vagasReservadas = vagasReservadas;
        this.taxaInscricao = taxaInscricao != null ? taxaInscricao : BigDecimal.ZERO;
        this.status = status != null ? status : StatusCompeticao.PRE_ACESSO;
        this.organizador = organizador;
    }

    @Override
    public boolean possuiVagasDisponiveis() {
        return vagasReservadas < vagasTotais && status != StatusCompeticao.ENCERRADA;
    }

    @Override
    public int vagasRestantes() {
        return Math.max(0, vagasTotais - vagasReservadas);
    }

    public abstract String getLocalOuPlataforma();

    public abstract String getDetalheAcesso();

    public boolean estaEmJanelaPreAcesso(LocalDateTime referencia) {
        if (status == StatusCompeticao.PRE_ACESSO) {
            return true;
        }
        if (inicioPreAcesso == null || fimPreAcesso == null || referencia == null) {
            return false;
        }
        return !referencia.isBefore(inicioPreAcesso) && !referencia.isAfter(fimPreAcesso);
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getDistancia() {
        return distancia;
    }

    public void setDistancia(String distancia) {
        this.distancia = distancia;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public String getCidade() {
        return cidade;
    }

    public void setCidade(String cidade) {
        this.cidade = cidade;
    }

    public LocalDateTime getDataEvento() {
        return dataEvento;
    }

    public void setDataEvento(LocalDateTime dataEvento) {
        this.dataEvento = dataEvento;
    }

    public LocalDateTime getInicioPreAcesso() {
        return inicioPreAcesso;
    }

    public void setInicioPreAcesso(LocalDateTime inicioPreAcesso) {
        this.inicioPreAcesso = inicioPreAcesso;
    }

    public LocalDateTime getFimPreAcesso() {
        return fimPreAcesso;
    }

    public void setFimPreAcesso(LocalDateTime fimPreAcesso) {
        this.fimPreAcesso = fimPreAcesso;
    }

    public int getVagasTotais() {
        return vagasTotais;
    }

    public void setVagasTotais(int vagasTotais) {
        this.vagasTotais = vagasTotais;
    }

    public int getVagasReservadas() {
        return vagasReservadas;
    }

    public void setVagasReservadas(int vagasReservadas) {
        this.vagasReservadas = vagasReservadas;
    }

    public BigDecimal getTaxaInscricao() {
        return taxaInscricao;
    }

    public void setTaxaInscricao(BigDecimal taxaInscricao) {
        this.taxaInscricao = taxaInscricao;
    }

    public StatusCompeticao getStatus() {
        return status;
    }

    public void setStatus(StatusCompeticao status) {
        this.status = status;
    }

    public String getOrganizador() {
        return organizador;
    }

    public void setOrganizador(String organizador) {
        this.organizador = organizador;
    }
}
