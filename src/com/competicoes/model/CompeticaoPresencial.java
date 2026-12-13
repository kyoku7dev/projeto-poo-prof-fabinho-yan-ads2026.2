package com.competicoes.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class CompeticaoPresencial extends Competicao {
    private String localArena;
    private String enderecoDetalhe;

    public CompeticaoPresencial() {
        super();
    }

    public CompeticaoPresencial(
            int id,
            String titulo,
            String categoria,
            String descricao,
            String localArena,
            String enderecoDetalhe,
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
        super(id, titulo, categoria, descricao, dataEvento, inicioPreAcesso, fimPreAcesso,
                vagasTotais, vagasReservadas, taxaInscricao, status, organizador, criadoEm);
        this.localArena = localArena;
        this.enderecoDetalhe = enderecoDetalhe;
    }

    @Override
    public String obterTipoModalidade() {
        return "PRESENCIAL";
    }

    @Override
    public String resumoAcesso() {
        return "Presencial em " + localArena + " (" + enderecoDetalhe + ")";
    }

    @Override
    public String getLocalOuPlataforma() {
        return localArena;
    }

    @Override
    public String getDetalheAcesso() {
        return enderecoDetalhe;
    }

    public void setLocalArena(String localArena) {
        this.localArena = localArena;
    }

    public void setEnderecoDetalhe(String enderecoDetalhe) {
        this.enderecoDetalhe = enderecoDetalhe;
    }
}
