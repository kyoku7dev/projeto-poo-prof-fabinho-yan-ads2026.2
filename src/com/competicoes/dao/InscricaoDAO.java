package com.competicoes.dao;

import com.competicoes.exception.PersistenciaException;
import com.competicoes.exception.RecursoNaoEncontradoException;
import com.competicoes.exception.RegraNegocioException;
import com.competicoes.model.Competicao;
import com.competicoes.model.Inscricao;
import com.competicoes.model.StatusCompeticao;
import com.competicoes.model.StatusInscricao;
import com.competicoes.model.StatusPagamento;
import com.competicoes.model.TipoReserva;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class InscricaoDAO {
    private static final String SELECT_JOIN = "SELECT i.id, i.usuario_id, i.competicao_id, i.tipo_reserva, i.status, "
            + "i.codigo_reserva, i.metodo_pagamento, i.status_pagamento, i.observacao, i.expira_em, i.criado_em, "
            + "u.nome AS u_nome, u.email AS u_email, "
            + "c.id AS c_id, c.titulo AS c_titulo, c.distancia AS c_distancia, c.categoria AS c_categoria, "
            + "c.tipo_modalidade AS c_tipo_modalidade, c.descricao AS c_descricao, "
            + "c.local_ou_plataforma AS c_local_ou_plataforma, c.detalhe_acesso AS c_detalhe_acesso, "
            + "c.cidade AS c_cidade, c.data_evento AS c_data_evento, c.inicio_pre_acesso AS c_inicio_pre_acesso, "
            + "c.fim_pre_acesso AS c_fim_pre_acesso, c.vagas_totais AS c_vagas_totais, "
            + "c.vagas_reservadas AS c_vagas_reservadas, c.taxa_inscricao AS c_taxa_inscricao, "
            + "c.status AS c_status, c.organizador AS c_organizador, c.criado_em AS c_criado_em "
            + "FROM inscricoes i "
            + "INNER JOIN usuarios u ON u.id = i.usuario_id "
            + "INNER JOIN competicoes c ON c.id = i.competicao_id ";

    private final ConexaoMySQL conexao;

    public InscricaoDAO(ConexaoMySQL conexao) {
        this.conexao = conexao;
    }

    public List<Inscricao> listarPorUsuario(int usuarioId) {
        String sql = SELECT_JOIN
                + "WHERE i.usuario_id = ? "
                + "ORDER BY FIELD(i.status, 'PRE_RESERVADA', 'CONFIRMADA', 'LISTA_ESPERA', 'CANCELADA'), i.criado_em DESC";
        return executarConsulta(sql, usuarioId);
    }

    public List<Inscricao> listarPorCompeticao(int competicaoId) {
        String sql = SELECT_JOIN
                + "WHERE i.competicao_id = ? "
                + "ORDER BY FIELD(i.status, 'CONFIRMADA', 'PRE_RESERVADA', 'LISTA_ESPERA', 'CANCELADA'), i.criado_em DESC";
        return executarConsulta(sql, competicaoId);
    }

    private List<Inscricao> executarConsulta(String sql, int paramId) {
        List<Inscricao> lista = new ArrayList<>();
        try (Connection conn = conexao.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, paramId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapearComCompeticao(rs));
                }
            }
            return lista;
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao listar inscrições.", e);
        }
    }

    public Inscricao registrarReservaTransacional(
            int usuarioId,
            int competicaoId,
            TipoReserva tipoReserva,
            String codigoReserva,
            String metodoPagamento,
            StatusPagamento statusPagamento,
            String observacao,
            LocalDateTime expiraEm
    ) {
        String lockCompSql = "SELECT id, titulo, vagas_totais, vagas_reservadas, status, inicio_pre_acesso, fim_pre_acesso "
                + "FROM competicoes WHERE id = ? FOR UPDATE";
        String checkDupSql = "SELECT id FROM inscricoes "
                + "WHERE usuario_id = ? AND competicao_id = ? AND status <> 'CANCELADA' LIMIT 1";
        String insertSql = "INSERT INTO inscricoes "
                + "(usuario_id, competicao_id, tipo_reserva, status, codigo_reserva, metodo_pagamento, status_pagamento, observacao, expira_em) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        String updateCompSql = "UPDATE competicoes SET vagas_reservadas = ?, status = ? WHERE id = ?";

        Connection conn = null;
        try {
            conn = conexao.abrirConexao();
            conn.setAutoCommit(false);

            int vagasTotais;
            int vagasReservadas;
            StatusCompeticao statusComp;
            LocalDateTime inicioPre;
            LocalDateTime fimPre;

            try (PreparedStatement lockStmt = conn.prepareStatement(lockCompSql)) {
                lockStmt.setInt(1, competicaoId);
                try (ResultSet rs = lockStmt.executeQuery()) {
                    if (!rs.next()) {
                        throw new RecursoNaoEncontradoException("Corrida não encontrada.");
                    }
                    vagasTotais = rs.getInt("vagas_totais");
                    vagasReservadas = rs.getInt("vagas_reservadas");
                    statusComp = StatusCompeticao.valueOf(rs.getString("status"));
                    inicioPre = rs.getTimestamp("inicio_pre_acesso").toLocalDateTime();
                    fimPre = rs.getTimestamp("fim_pre_acesso").toLocalDateTime();
                }
            }

            if (statusComp == StatusCompeticao.ENCERRADA) {
                throw new RegraNegocioException("As inscrições para esta corrida já foram encerradas.");
            }

            try (PreparedStatement dupStmt = conn.prepareStatement(checkDupSql)) {
                dupStmt.setInt(1, usuarioId);
                dupStmt.setInt(2, competicaoId);
                try (ResultSet rs = dupStmt.executeQuery()) {
                    if (rs.next()) {
                        throw new RegraNegocioException("Você já possui uma reserva ou inscrição ativa nesta corrida.");
                    }
                }
            }

            StatusInscricao statusFinal;
            LocalDateTime expiraFinal = expiraEm;
            int novasVagasReservadas = vagasReservadas;
            StatusCompeticao novoStatusComp = statusComp;
            StatusPagamento pagamentoFinal = statusPagamento;

            if (vagasReservadas < vagasTotais) {
                novasVagasReservadas = vagasReservadas + 1;
                statusFinal = tipoReserva == TipoReserva.PRE_ACESSO
                        ? StatusInscricao.PRE_RESERVADA
                        : StatusInscricao.CONFIRMADA;
                if (statusFinal == StatusInscricao.CONFIRMADA) {
                    expiraFinal = null;
                }
                if (novasVagasReservadas >= vagasTotais) {
                    novoStatusComp = StatusCompeticao.LOTADA;
                } else if (novoStatusComp == StatusCompeticao.LOTADA) {
                    LocalDateTime agora = LocalDateTime.now();
                    novoStatusComp = (!agora.isBefore(inicioPre) && !agora.isAfter(fimPre))
                            ? StatusCompeticao.PRE_ACESSO
                            : StatusCompeticao.INSCRICOES_ABERTAS;
                }
            } else {
                statusFinal = StatusInscricao.LISTA_ESPERA;
                expiraFinal = null;
                pagamentoFinal = StatusPagamento.PENDENTE;
                novoStatusComp = StatusCompeticao.LOTADA;
            }

            int novoId;
            try (PreparedStatement insStmt = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                insStmt.setInt(1, usuarioId);
                insStmt.setInt(2, competicaoId);
                insStmt.setString(3, tipoReserva.name());
                insStmt.setString(4, statusFinal.name());
                insStmt.setString(5, codigoReserva);
                insStmt.setString(6, metodoPagamento);
                insStmt.setString(7, pagamentoFinal.name());
                insStmt.setString(8, observacao != null ? observacao : "");
                if (expiraFinal != null) {
                    insStmt.setTimestamp(9, Timestamp.valueOf(expiraFinal));
                } else {
                    insStmt.setNull(9, java.sql.Types.TIMESTAMP);
                }
                insStmt.executeUpdate();
                try (ResultSet keys = insStmt.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new PersistenciaException("Falha ao obter ID da inscrição.", null);
                    }
                    novoId = keys.getInt(1);
                }
            }

            try (PreparedStatement updStmt = conn.prepareStatement(updateCompSql)) {
                updStmt.setInt(1, novasVagasReservadas);
                updStmt.setString(2, novoStatusComp.name());
                updStmt.setInt(3, competicaoId);
                updStmt.executeUpdate();
            }

            conn.commit();
            return buscarPorIdComCompeticao(novoId);
        } catch (RegraNegocioException e) {
            rollbackSilencioso(conn);
            throw e;
        } catch (SQLException e) {
            rollbackSilencioso(conn);
            throw new PersistenciaException("Erro ao registrar inscrição.", e);
        } finally {
            restaurarEFechar(conn);
        }
    }

    public Inscricao confirmarPreReserva(int inscricaoId, int usuarioId, String metodoPagamento, StatusPagamento statusPagamento) {
        String selectSql = "SELECT id, usuario_id, competicao_id, status FROM inscricoes WHERE id = ? FOR UPDATE";
        String updateSql = "UPDATE inscricoes SET status = 'CONFIRMADA', metodo_pagamento = ?, status_pagamento = ?, expira_em = NULL WHERE id = ?";

        Connection conn = null;
        try {
            conn = conexao.abrirConexao();
            conn.setAutoCommit(false);

            StatusInscricao statusAtual;
            int donoId;
            try (PreparedStatement stmt = conn.prepareStatement(selectSql)) {
                stmt.setInt(1, inscricaoId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (!rs.next()) {
                        throw new RecursoNaoEncontradoException("Reserva não encontrada.");
                    }
                    donoId = rs.getInt("usuario_id");
                    statusAtual = StatusInscricao.valueOf(rs.getString("status"));
                }
            }

            if (donoId != usuarioId) {
                throw new RegraNegocioException("Esta reserva pertence a outro usuário.", 403);
            }
            if (statusAtual != StatusInscricao.PRE_RESERVADA) {
                throw new RegraNegocioException("Apenas pré-reservas podem ser confirmadas.");
            }

            try (PreparedStatement upd = conn.prepareStatement(updateSql)) {
                upd.setString(1, metodoPagamento);
                upd.setString(2, statusPagamento.name());
                upd.setInt(3, inscricaoId);
                upd.executeUpdate();
            }

            conn.commit();
            return buscarPorIdComCompeticao(inscricaoId);
        } catch (RegraNegocioException e) {
            rollbackSilencioso(conn);
            throw e;
        } catch (SQLException e) {
            rollbackSilencioso(conn);
            throw new PersistenciaException("Erro ao confirmar pré-reserva.", e);
        } finally {
            restaurarEFechar(conn);
        }
    }

    public Inscricao cancelarReserva(int inscricaoId, int usuarioId, boolean isAdmin) {
        String selectInsSql = "SELECT id, usuario_id, competicao_id, status FROM inscricoes WHERE id = ? FOR UPDATE";
        String lockCompSql = "SELECT id, vagas_totais, vagas_reservadas, status, inicio_pre_acesso, fim_pre_acesso "
                + "FROM competicoes WHERE id = ? FOR UPDATE";
        String cancelSql = "UPDATE inscricoes SET status = 'CANCELADA', expira_em = NULL WHERE id = ?";
        String updateCompSql = "UPDATE competicoes SET vagas_reservadas = ?, status = ? WHERE id = ?";

        Connection conn = null;
        try {
            conn = conexao.abrirConexao();
            conn.setAutoCommit(false);

            int donoId;
            int competicaoId;
            StatusInscricao statusAtual;
            try (PreparedStatement stmt = conn.prepareStatement(selectInsSql)) {
                stmt.setInt(1, inscricaoId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (!rs.next()) {
                        throw new RecursoNaoEncontradoException("Inscrição não encontrada.");
                    }
                    donoId = rs.getInt("usuario_id");
                    competicaoId = rs.getInt("competicao_id");
                    statusAtual = StatusInscricao.valueOf(rs.getString("status"));
                }
            }

            if (donoId != usuarioId && !isAdmin) {
                throw new RegraNegocioException("Sem permissão para cancelar esta inscrição.", 403);
            }
            if (statusAtual == StatusInscricao.CANCELADA) {
                throw new RegraNegocioException("Esta inscrição já está cancelada.");
            }

            if (statusAtual == StatusInscricao.PRE_RESERVADA || statusAtual == StatusInscricao.CONFIRMADA) {
                try (PreparedStatement lockComp = conn.prepareStatement(lockCompSql)) {
                    lockComp.setInt(1, competicaoId);
                    try (ResultSet rs = lockComp.executeQuery()) {
                        if (rs.next()) {
                            int vagasReservadas = Math.max(0, rs.getInt("vagas_reservadas") - 1);
                            int vagasTotais = rs.getInt("vagas_totais");
                            StatusCompeticao statusComp = StatusCompeticao.valueOf(rs.getString("status"));
                            LocalDateTime inicioPre = rs.getTimestamp("inicio_pre_acesso").toLocalDateTime();
                            LocalDateTime fimPre = rs.getTimestamp("fim_pre_acesso").toLocalDateTime();

                            if (statusComp == StatusCompeticao.LOTADA && vagasReservadas < vagasTotais) {
                                LocalDateTime agora = LocalDateTime.now();
                                statusComp = (!agora.isBefore(inicioPre) && !agora.isAfter(fimPre))
                                        ? StatusCompeticao.PRE_ACESSO
                                        : StatusCompeticao.INSCRICOES_ABERTAS;
                            }

                            try (PreparedStatement updComp = conn.prepareStatement(updateCompSql)) {
                                updComp.setInt(1, vagasReservadas);
                                updComp.setString(2, statusComp.name());
                                updComp.setInt(3, competicaoId);
                                updComp.executeUpdate();
                            }
                        }
                    }
                }
            }

            try (PreparedStatement cancelStmt = conn.prepareStatement(cancelSql)) {
                cancelStmt.setInt(1, inscricaoId);
                cancelStmt.executeUpdate();
            }

            conn.commit();
            return buscarPorIdComCompeticao(inscricaoId);
        } catch (RegraNegocioException e) {
            rollbackSilencioso(conn);
            throw e;
        } catch (SQLException e) {
            rollbackSilencioso(conn);
            throw new PersistenciaException("Erro ao cancelar inscrição.", e);
        } finally {
            restaurarEFechar(conn);
        }
    }

    public Inscricao buscarPorIdComCompeticao(int id) {
        String sql = SELECT_JOIN + "WHERE i.id = ?";
        try (Connection conn = conexao.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapearComCompeticao(rs);
                }
                throw new RecursoNaoEncontradoException("Inscrição não encontrada.");
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao consultar inscrição.", e);
        }
    }

    private static Inscricao mapearComCompeticao(ResultSet rs) throws SQLException {
        Timestamp expiraTs = rs.getTimestamp("expira_em");
        Timestamp criadoTs = rs.getTimestamp("criado_em");
        Competicao competicao = CompeticaoDAO.mapearComPrefixo(rs, "c_");
        Inscricao inscricao = new Inscricao(
                rs.getInt("id"),
                rs.getInt("usuario_id"),
                rs.getInt("competicao_id"),
                TipoReserva.valueOf(rs.getString("tipo_reserva")),
                StatusInscricao.valueOf(rs.getString("status")),
                rs.getString("codigo_reserva"),
                rs.getString("metodo_pagamento"),
                StatusPagamento.valueOf(rs.getString("status_pagamento")),
                rs.getString("observacao"),
                expiraTs != null ? expiraTs.toLocalDateTime() : null,
                criadoTs != null ? criadoTs.toLocalDateTime() : LocalDateTime.now(),
                competicao
        );
        inscricao.setNomeParticipante(rs.getString("u_nome"));
        inscricao.setEmailParticipante(rs.getString("u_email"));
        return inscricao;
    }

    private static void rollbackSilencioso(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
            }
        }
    }

    private static void restaurarEFechar(Connection conn) {
        if (conn != null) {
            try {
                conn.setAutoCommit(true);
            } catch (SQLException ignored) {
            }
            try {
                conn.close();
            } catch (SQLException ignored) {
            }
        }
    }
}
