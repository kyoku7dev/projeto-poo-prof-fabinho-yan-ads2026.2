package com.competicoes.service;

import com.competicoes.dao.CompeticaoDAO;
import com.competicoes.exception.RecursoNaoEncontradoException;
import com.competicoes.exception.RegraNegocioException;
import com.competicoes.model.Competicao;
import com.competicoes.model.CompeticaoOnline;
import com.competicoes.model.CompeticaoPresencial;
import com.competicoes.model.StatusCompeticao;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class CompeticaoService {
    private final CompeticaoDAO competicaoDAO;

    public CompeticaoService(CompeticaoDAO competicaoDAO) {
        this.competicaoDAO = competicaoDAO;
    }

    public List<Competicao> listar(String categoria, String modalidade, String status, String busca) {
        return competicaoDAO.listarComFiltros(categoria, modalidade, status, busca);
    }

    public Competicao buscarPorId(int id) {
        return competicaoDAO.buscarPorId(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Competição não encontrada."));
    }

    public Competicao criar(
            String titulo,
            String categoria,
            String modalidade,
            String descricao,
            String localOuPlataforma,
            String detalheAcesso,
            LocalDateTime dataEvento,
            LocalDateTime inicioPreAcesso,
            LocalDateTime fimPreAcesso,
            int vagasTotais,
            BigDecimal taxaInscricao,
            StatusCompeticao status,
            String organizador
    ) {
        if (titulo == null || titulo.trim().isEmpty()) {
            throw new RegraNegocioException("Título da competição é obrigatório.");
        }
        if (vagasTotais <= 0) {
            throw new RegraNegocioException("Total de vagas deve ser maior que zero.");
        }
        if (dataEvento == null) {
            throw new RegraNegocioException("Data do evento é obrigatória.");
        }

        LocalDateTime inicioPre = inicioPreAcesso != null ? inicioPreAcesso : LocalDateTime.now();
        LocalDateTime fimPre = fimPreAcesso != null ? fimPreAcesso : dataEvento.minusDays(2);
        String cat = categoria != null && !categoria.trim().isEmpty() ? categoria.trim().toUpperCase() : "PROGRAMACAO";
        String desc = descricao != null && !descricao.trim().isEmpty() ? descricao.trim() : "Competição oficial cadastrada no sistema.";
        String local = localOuPlataforma != null && !localOuPlataforma.trim().isEmpty() ? localOuPlataforma.trim() : "Campus Central";
        String detalhe = detalheAcesso != null && !detalheAcesso.trim().isEmpty() ? detalheAcesso.trim() : "Acesso liberado após confirmação";
        String org = organizador != null && !organizador.trim().isEmpty() ? organizador.trim() : "Comissão Organizadora";
        BigDecimal taxa = taxaInscricao != null && taxaInscricao.compareTo(BigDecimal.ZERO) >= 0 ? taxaInscricao : BigDecimal.ZERO;
        StatusCompeticao statusInicial = status != null ? status : StatusCompeticao.PRE_ACESSO;

        Competicao nova;
        if ("ONLINE".equalsIgnoreCase(modalidade)) {
            nova = new CompeticaoOnline(
                    0, titulo.trim(), cat, desc, local, detalhe,
                    dataEvento, inicioPre, fimPre, vagasTotais, 0, taxa,
                    statusInicial, org, LocalDateTime.now()
            );
        } else {
            nova = new CompeticaoPresencial(
                    0, titulo.trim(), cat, desc, local, detalhe,
                    dataEvento, inicioPre, fimPre, vagasTotais, 0, taxa,
                    statusInicial, org, LocalDateTime.now()
            );
        }
        return competicaoDAO.inserir(nova);
    }
}
