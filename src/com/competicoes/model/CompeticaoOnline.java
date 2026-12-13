package com.competicoes.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class CompeticaoOnline extends Competicao {
    private String plataforma;
    private String salaOuServidor;

    public CompeticaoOnline() {
        super();
    }

    public CompeticaoOnline(
            int id,
            String titulo,
            String categoria,
            String descricao,
            String plataforma,
            String salaOuServidor,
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
        this.plataforma = plataforma;
        this.salaOuServidor = salaOuServidor;
    }

    @Override
    public String obterTipoModalidade() {
        return "ONLINE";
    }

    @Override
    public String resumoAcesso() {
        return "Online via " + plataforma + " (" + salaOuServidor + ")";
    }

    @Override
    public String getLocalOuPlataforma() {
        return plataforma;
    }

    @Override
    public String getDetalheAcesso() {
        return salaOuServidor;
    }

    public void setPlataforma(String plataforma) {
        this.plataforma = plataforma;
    }

    public void setSalaOuServidor(String salaOuServidor) {
        this.salaOuServidor = salaOuServidor;
    }
}
