package com.competicoes.service;

import com.competicoes.dao.InscricaoDAO;
import com.competicoes.exception.RegraNegocioException;
import com.competicoes.model.Competicao;
import com.competicoes.model.Inscricao;
import com.competicoes.model.StatusCompeticao;
import com.competicoes.model.TipoReserva;
import com.competicoes.model.Usuario;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;

public class InscricaoService {
    private static final String ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private final SecureRandom random = new SecureRandom();
    private final InscricaoDAO inscricaoDAO;
    private final UsuarioService usuarioService;
    private final CompeticaoService competicaoService;

    public InscricaoService(
            InscricaoDAO inscricaoDAO,
            UsuarioService usuarioService,
            CompeticaoService competicaoService
    ) {
        this.inscricaoDAO = inscricaoDAO;
        this.usuarioService = usuarioService;
        this.competicaoService = competicaoService;
    }

    public List<Inscricao> listarPorUsuario(int usuarioId) {
        usuarioService.buscarPorId(usuarioId);
        return inscricaoDAO.listarPorUsuario(usuarioId);
    }

    public Inscricao reservar(int usuarioId, int competicaoId, TipoReserva tipoReserva, String observacao) {
        Usuario usuario = usuarioService.buscarPorId(usuarioId);
        Competicao competicao = competicaoService.buscarPorId(competicaoId);

        if (competicao.getStatus() == StatusCompeticao.ENCERRADA) {
            throw new RegraNegocioException("Inscrições encerradas para esta competição.");
        }

        TipoReserva tipo = tipoReserva != null ? tipoReserva : TipoReserva.PRE_ACESSO;
        if (tipo == TipoReserva.PRE_ACESSO && !competicao.estaEmJanelaPreAcesso(LocalDateTime.now())
                && competicao.getStatus() == StatusCompeticao.INSCRICOES_ABERTAS) {
            tipo = TipoReserva.DIRETA;
        }

        if (tipo == TipoReserva.DIRETA && competicao.getStatus() == StatusCompeticao.PRE_ACESSO
                && !usuario.podeAcessarPreVenda()) {
            throw new RegraNegocioException(
                    "Esta competição está em janela de pré-acesso. Faça uma pré-reserva de vaga ou utilize um perfil VIP/Organizador."
            );
        }

        String prefixo = tipo == TipoReserva.PRE_ACESSO ? "PRE" : "INS";
        String codigo = gerarCodigoReserva(prefixo);
        LocalDateTime expiraEm = tipo == TipoReserva.PRE_ACESSO
                ? LocalDateTime.now().plusDays(3)
                : null;

        return inscricaoDAO.registrarReservaTransacional(
                usuarioId,
                competicaoId,
                tipo,
                codigo,
                observacao != null ? observacao.trim() : "",
                expiraEm
        );
    }

    public Inscricao confirmarPreReserva(int inscricaoId, int usuarioId) {
        usuarioService.buscarPorId(usuarioId);
        return inscricaoDAO.confirmarPreReserva(inscricaoId, usuarioId);
    }

    public Inscricao cancelar(int inscricaoId, int usuarioId) {
        usuarioService.buscarPorId(usuarioId);
        return inscricaoDAO.cancelarReserva(inscricaoId, usuarioId);
    }

    private String gerarCodigoReserva(String prefixo) {
        StringBuilder sb = new StringBuilder(prefixo).append("-2026-");
        for (int i = 0; i < 6; i++) {
            sb.append(ALFABETO.charAt(random.nextInt(ALFABETO.length())));
        }
        return sb.toString();
    }
}
