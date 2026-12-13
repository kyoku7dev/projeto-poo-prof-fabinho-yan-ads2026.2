package com.competicoes.service;

import com.competicoes.dao.ListaDesejosDAO;
import com.competicoes.exception.RecursoNaoEncontradoException;
import com.competicoes.model.ItemListaDesejos;
import com.competicoes.model.PrioridadeDesejo;

import java.util.List;

public class ListaDesejosService {
    private final ListaDesejosDAO listaDesejosDAO;
    private final UsuarioService usuarioService;
    private final CompeticaoService competicaoService;

    public ListaDesejosService(
            ListaDesejosDAO listaDesejosDAO,
            UsuarioService usuarioService,
            CompeticaoService competicaoService
    ) {
        this.listaDesejosDAO = listaDesejosDAO;
        this.usuarioService = usuarioService;
        this.competicaoService = competicaoService;
    }

    public List<ItemListaDesejos> listarPorUsuario(int usuarioId) {
        usuarioService.buscarPorId(usuarioId);
        return listaDesejosDAO.listarPorUsuario(usuarioId);
    }

    public ItemListaDesejos salvar(int usuarioId, int competicaoId, PrioridadeDesejo prioridade, String observacao) {
        usuarioService.buscarPorId(usuarioId);
        competicaoService.buscarPorId(competicaoId);
        PrioridadeDesejo prio = prioridade != null ? prioridade : PrioridadeDesejo.MEDIA;
        String obs = observacao != null ? observacao.trim() : "";
        return listaDesejosDAO.salvarOuAtualizar(usuarioId, competicaoId, prio, obs);
    }

    public void remover(int usuarioId, int competicaoId) {
        usuarioService.buscarPorId(usuarioId);
        if (!listaDesejosDAO.remover(usuarioId, competicaoId)) {
            throw new RecursoNaoEncontradoException("Competição não estava na lista de desejos.");
        }
    }
}
