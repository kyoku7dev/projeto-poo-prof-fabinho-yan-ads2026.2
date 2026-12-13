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
    private final UsuarioService usuarioService;

    public CompeticaoService(CompeticaoDAO competicaoDAO, UsuarioService usuarioService) {
        this.competicaoDAO = competicaoDAO;
        this.usuarioService = usuarioService;
    }

    public List<Competicao> listar(String categoria, String modalidade, String status, String distancia, String busca) {
        return competicaoDAO.listarComFiltros(categoria, modalidade, status, distancia, busca);
    }

    public Competicao buscarPorId(int id) {
        return competicaoDAO.buscarPorId(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Corrida não encontrada."));
    }

    public Competicao criar(
            int adminUsuarioId,
            String titulo,
            String distancia,
            String categoria,
            String modalidade,
            String descricao,
            String localOuPlataforma,
            String detalheAcesso,
            String cidade,
            LocalDateTime dataEvento,
            LocalDateTime inicioPreAcesso,
            LocalDateTime fimPreAcesso,
            int vagasTotais,
            BigDecimal taxaInscricao,
            StatusCompeticao status,
            String organizador
    ) {
        usuarioService.exigirAdmin(adminUsuarioId);
        Competicao nova = construirCompeticao(
                0, titulo, distancia, categoria, modalidade, descricao, localOuPlataforma, detalheAcesso,
                cidade, dataEvento, inicioPreAcesso, fimPreAcesso, vagasTotais, 0, taxaInscricao, status, organizador
        );
        return competicaoDAO.inserir(nova);
    }

    public Competicao atualizar(
            int adminUsuarioId,
            int competicaoId,
            String titulo,
            String distancia,
            String categoria,
            String modalidade,
            String descricao,
            String localOuPlataforma,
            String detalheAcesso,
            String cidade,
            LocalDateTime dataEvento,
            LocalDateTime inicioPreAcesso,
            LocalDateTime fimPreAcesso,
            int vagasTotais,
            BigDecimal taxaInscricao,
            StatusCompeticao status,
            String organizador
    ) {
        usuarioService.exigirAdmin(adminUsuarioId);
        Competicao existente = buscarPorId(competicaoId);
        if (vagasTotais < existente.getVagasReservadas()) {
            throw new RegraNegocioException("Total de vagas não pode ser menor que o número já reservado (" + existente.getVagasReservadas() + ").");
        }
        Competicao atualizada = construirCompeticao(
                competicaoId, titulo, distancia, categoria, modalidade, descricao, localOuPlataforma, detalheAcesso,
                cidade, dataEvento, inicioPreAcesso, fimPreAcesso, vagasTotais, existente.getVagasReservadas(),
                taxaInscricao, status, organizador
        );
        return competicaoDAO.atualizar(atualizada);
    }

    public void excluir(int adminUsuarioId, int competicaoId) {
        usuarioService.exigirAdmin(adminUsuarioId);
        if (!competicaoDAO.excluir(competicaoId)) {
            throw new RecursoNaoEncontradoException("Corrida não encontrada.");
        }
    }

    private Competicao construirCompeticao(
            int id,
            String titulo,
            String distancia,
            String categoria,
            String modalidade,
            String descricao,
            String localOuPlataforma,
            String detalheAcesso,
            String cidade,
            LocalDateTime dataEvento,
            LocalDateTime inicioPreAcesso,
            LocalDateTime fimPreAcesso,
            int vagasTotais,
            int vagasReservadas,
            BigDecimal taxaInscricao,
            StatusCompeticao status,
            String organizador
    ) {
        if (titulo == null || titulo.trim().isEmpty()) {
            throw new RegraNegocioException("Título da corrida é obrigatório.");
        }
        if (vagasTotais <= 0) {
            throw new RegraNegocioException("Total de vagas deve ser maior que zero.");
        }
        if (dataEvento == null) {
            throw new RegraNegocioException("Data da corrida é obrigatória.");
        }

        LocalDateTime inicioPre = inicioPreAcesso != null ? inicioPreAcesso : LocalDateTime.now();
        LocalDateTime fimPre = fimPreAcesso != null ? fimPreAcesso : dataEvento.minusDays(2);
        String dist = distancia != null && !distancia.trim().isEmpty() ? distancia.trim().toUpperCase() : "5K";
        String cat = categoria != null && !categoria.trim().isEmpty() ? categoria.trim().toUpperCase() : "RUA";
        String desc = descricao != null && !descricao.trim().isEmpty() ? descricao.trim() : "Corrida oficial RunPass.";
        String local = localOuPlataforma != null && !localOuPlataforma.trim().isEmpty() ? localOuPlataforma.trim() : "Parque Central";
        String detalhe = detalheAcesso != null && !detalheAcesso.trim().isEmpty() ? detalheAcesso.trim() : "Retirada de kit na arena";
        String cid = cidade != null && !cidade.trim().isEmpty() ? cidade.trim() : "São Paulo - SP";
        String org = organizador != null && !organizador.trim().isEmpty() ? organizador.trim() : "RunPass Eventos";
        BigDecimal taxa = taxaInscricao != null && taxaInscricao.compareTo(BigDecimal.ZERO) >= 0 ? taxaInscricao : BigDecimal.ZERO;
        StatusCompeticao statusFinal = status != null ? status : StatusCompeticao.PRE_ACESSO;

        if ("ONLINE".equalsIgnoreCase(modalidade)) {
            return new CompeticaoOnline(
                    id, titulo.trim(), dist, cat, desc, local, detalhe, cid,
                    dataEvento, inicioPre, fimPre, vagasTotais, vagasReservadas, taxa,
                    statusFinal, org, LocalDateTime.now()
            );
        }
        return new CompeticaoPresencial(
                id, titulo.trim(), dist, cat, desc, local, detalhe, cid,
                dataEvento, inicioPre, fimPre, vagasTotais, vagasReservadas, taxa,
                statusFinal, org, LocalDateTime.now()
        );
    }
}
