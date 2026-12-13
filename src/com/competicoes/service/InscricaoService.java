package com.competicoes.service;

import com.competicoes.dao.InscricaoDAO;
import com.competicoes.exception.RegraNegocioException;
import com.competicoes.model.Competicao;
import com.competicoes.model.Inscricao;
import com.competicoes.model.MetodoPagamento;
import com.competicoes.model.StatusCompeticao;
import com.competicoes.model.StatusInscricao;
import com.competicoes.model.StatusPagamento;
import com.competicoes.model.TipoReserva;
import com.competicoes.model.Usuario;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;

public class InscricaoService {
    private static final String ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private final SecureRandom random = new SecureRandom();
    private final InscricaoDAO inscricaoDAO;
    private final UsuarioService usuarioService;
    private final CompeticaoService competicaoService;
    private final MetodoPagamentoService metodoPagamentoService;
    private final LogEmailService logEmailService;
    private final EmailTemplateService emailTemplateService;

    public InscricaoService(
            InscricaoDAO inscricaoDAO,
            UsuarioService usuarioService,
            CompeticaoService competicaoService,
            MetodoPagamentoService metodoPagamentoService,
            LogEmailService logEmailService,
            EmailTemplateService emailTemplateService
    ) {
        this.inscricaoDAO = inscricaoDAO;
        this.usuarioService = usuarioService;
        this.competicaoService = competicaoService;
        this.metodoPagamentoService = metodoPagamentoService;
        this.logEmailService = logEmailService;
        this.emailTemplateService = emailTemplateService;
    }

    public List<Inscricao> listarPorUsuario(int usuarioId) {
        usuarioService.buscarPorId(usuarioId);
        return inscricaoDAO.listarPorUsuario(usuarioId);
    }

    public List<Inscricao> listarInscritosPorCompeticao(int adminUsuarioId, int competicaoId) {
        usuarioService.exigirAdmin(adminUsuarioId);
        competicaoService.buscarPorId(competicaoId);
        return inscricaoDAO.listarPorCompeticao(competicaoId);
    }

    public Inscricao reservar(int usuarioId, int competicaoId, TipoReserva tipoReserva,
                              int metodoPagamentoId, String observacao) {
        Usuario usuario = usuarioService.buscarPorId(usuarioId);
        Competicao competicao = competicaoService.buscarPorId(competicaoId);

        if (competicao.getStatus() == StatusCompeticao.ENCERRADA) {
            throw new RegraNegocioException("Inscrições encerradas para esta corrida.");
        }

        TipoReserva tipo = tipoReserva != null ? tipoReserva : TipoReserva.PRE_ACESSO;
        boolean gratuita = competicao.getTaxaInscricao().compareTo(BigDecimal.ZERO) <= 0;
        String metodoResumo = "A definir na confirmação";
        StatusPagamento statusPagamento = gratuita ? StatusPagamento.ISENTO : StatusPagamento.PENDENTE;

        if (tipo == TipoReserva.DIRETA) {
            if (gratuita) {
                metodoResumo = "Inscrição Gratuita";
                statusPagamento = StatusPagamento.ISENTO;
            } else {
                metodoResumo = resolverMetodoPagamento(usuarioId, metodoPagamentoId);
                statusPagamento = StatusPagamento.PAGO;
            }
        }

        String prefixo = tipo == TipoReserva.PRE_ACESSO ? "PRE" : "RP";
        String codigo = gerarCodigoReserva(prefixo);
        LocalDateTime expiraEm = tipo == TipoReserva.PRE_ACESSO ? LocalDateTime.now().plusDays(3) : null;

        Inscricao criada = inscricaoDAO.registrarReservaTransacional(
                usuarioId, competicaoId, tipo, codigo, metodoResumo, statusPagamento,
                observacao != null ? observacao.trim() : "", expiraEm);

        if (criada.getStatus() == StatusInscricao.PRE_RESERVADA) {
            logEmailService.registrarSeAtivo(
                    usuario, "PRE_ACESSO",
                    "Pré-reserva: " + competicao.getTitulo() + " — " + criada.getCodigoReserva(),
                    emailTemplateService.confirmacaoPreReserva(usuario, competicao, criada));
        } else if (criada.getStatus() == StatusInscricao.CONFIRMADA) {
            logEmailService.registrarSeAtivo(
                    usuario, "CONFIRMACAO",
                    assuntoConfirmacao(competicao, criada),
                    emailTemplateService.confirmacaoInscricao(usuario, competicao, criada));
        }
        return criada;
    }

    public Inscricao confirmarPreReserva(int inscricaoId, int usuarioId, int metodoPagamentoId) {
        Usuario usuario = usuarioService.buscarPorId(usuarioId);
        Inscricao existente = inscricaoDAO.buscarPorIdComCompeticao(inscricaoId);
        Competicao competicao = existente.getCompeticao();
        boolean gratuita = competicao.getTaxaInscricao().compareTo(BigDecimal.ZERO) <= 0;

        String metodoResumo = gratuita ? "Inscrição Gratuita" : resolverMetodoPagamento(usuarioId, metodoPagamentoId);
        StatusPagamento statusPagamento = gratuita ? StatusPagamento.ISENTO : StatusPagamento.PAGO;
        Inscricao confirmada = inscricaoDAO.confirmarPreReserva(inscricaoId, usuarioId, metodoResumo, statusPagamento);

        logEmailService.registrarSeAtivo(
                usuario, "CONFIRMACAO", assuntoConfirmacao(competicao, confirmada),
                emailTemplateService.confirmacaoInscricao(usuario, competicao, confirmada));
        return confirmada;
    }

    public Inscricao cancelar(int inscricaoId, int usuarioId) {
        Usuario usuario = usuarioService.buscarPorId(usuarioId);
        return inscricaoDAO.cancelarReserva(inscricaoId, usuarioId, usuario.isAdministrador());
    }

    private String resolverMetodoPagamento(int usuarioId, int metodoPagamentoId) {
        if (metodoPagamentoId > 0) {
            MetodoPagamento metodo = metodoPagamentoService.buscarDoUsuario(usuarioId, metodoPagamentoId);
            return metodo.resumoFormatado();
        }
        List<MetodoPagamento> metodos = metodoPagamentoService.listarPorUsuario(usuarioId);
        if (metodos.isEmpty()) {
            throw new RegraNegocioException(
                    "Cadastre um método de pagamento no seu perfil antes de confirmar uma corrida paga.");
        }
        return metodos.get(0).resumoFormatado();
    }

    private String gerarCodigoReserva(String prefixo) {
        StringBuilder sb = new StringBuilder(prefixo).append("-2026-");
        for (int i = 0; i < 6; i++) {
            sb.append(ALFABETO.charAt(random.nextInt(ALFABETO.length())));
        }
        return sb.toString();
    }

    private static String assuntoConfirmacao(Competicao competicao, Inscricao inscricao) {
        return "Inscrição confirmada: " + competicao.getTitulo() + " — " + inscricao.getCodigoReserva();
    }
}
