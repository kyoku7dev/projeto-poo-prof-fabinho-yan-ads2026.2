package com.competicoes.service;

import com.competicoes.dao.MetodoPagamentoDAO;
import com.competicoes.exception.RecursoNaoEncontradoException;
import com.competicoes.exception.RegraNegocioException;
import com.competicoes.model.MetodoPagamento;
import com.competicoes.model.TipoPagamento;

import java.util.List;

public class MetodoPagamentoService {
    private final MetodoPagamentoDAO metodoPagamentoDAO;
    private final UsuarioService usuarioService;

    public MetodoPagamentoService(MetodoPagamentoDAO metodoPagamentoDAO, UsuarioService usuarioService) {
        this.metodoPagamentoDAO = metodoPagamentoDAO;
        this.usuarioService = usuarioService;
    }

    public List<MetodoPagamento> listarPorUsuario(int usuarioId) {
        usuarioService.buscarPorId(usuarioId);
        return metodoPagamentoDAO.listarPorUsuario(usuarioId);
    }

    public MetodoPagamento buscarDoUsuario(int usuarioId, int metodoId) {
        MetodoPagamento m = metodoPagamentoDAO.buscarPorId(metodoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Método de pagamento não encontrado."));
        if (m.getUsuarioId() != usuarioId) {
            throw new RegraNegocioException("Método de pagamento não pertence a este usuário.", 403);
        }
        return m;
    }

    public MetodoPagamento adicionar(
            int usuarioId,
            TipoPagamento tipo,
            String apelido,
            String titular,
            String numeroCartao,
            String bandeira,
            String chavePix,
            boolean principal
    ) {
        usuarioService.buscarPorId(usuarioId);
        if (tipo == null) {
            throw new RegraNegocioException("Selecione o tipo de pagamento.");
        }
        String apelidoFinal = apelido != null && !apelido.trim().isEmpty() ? apelido.trim() : tipo.name();
        String ultimos = "";
        String bandeiraFinal = bandeira != null ? bandeira.trim() : "";
        String chaveFinal = chavePix != null ? chavePix.trim() : "";
        String titularFinal = titular != null ? titular.trim() : "";

        if (tipo == TipoPagamento.CARTAO_CREDITO) {
            String digitos = numeroCartao != null ? numeroCartao.replaceAll("\\D", "") : "";
            if (digitos.length() < 4) {
                throw new RegraNegocioException("Informe ao menos os 4 últimos dígitos do cartão.");
            }
            ultimos = digitos.substring(digitos.length() - 4);
            if (bandeiraFinal.isEmpty()) {
                bandeiraFinal = "Visa";
            }
            if (titularFinal.isEmpty()) {
                throw new RegraNegocioException("Informe o nome do titular do cartão.");
            }
        } else if (tipo == TipoPagamento.PIX) {
            if (chaveFinal.isEmpty()) {
                throw new RegraNegocioException("Informe a chave PIX.");
            }
        }

        MetodoPagamento novo = new MetodoPagamento();
        novo.setUsuarioId(usuarioId);
        novo.setTipo(tipo);
        novo.setApelido(apelidoFinal);
        novo.setTitular(titularFinal);
        novo.setUltimosDigitos(ultimos);
        novo.setBandeira(bandeiraFinal);
        novo.setChavePix(chaveFinal);
        novo.setPrincipal(principal || metodoPagamentoDAO.listarPorUsuario(usuarioId).isEmpty());
        return metodoPagamentoDAO.inserir(novo);
    }

    public void definirPrincipal(int usuarioId, int metodoId) {
        buscarDoUsuario(usuarioId, metodoId);
        metodoPagamentoDAO.definirPrincipal(usuarioId, metodoId);
    }

    public void remover(int usuarioId, int metodoId) {
        buscarDoUsuario(usuarioId, metodoId);
        if (!metodoPagamentoDAO.remover(usuarioId, metodoId)) {
            throw new RecursoNaoEncontradoException("Método de pagamento não encontrado.");
        }
    }
}
