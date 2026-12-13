package com.competicoes.dao;

import com.competicoes.exception.PersistenciaException;
import com.competicoes.model.MetodoPagamento;
import com.competicoes.model.TipoPagamento;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MetodoPagamentoDAO {
    private final ConexaoMySQL conexao;

    public MetodoPagamentoDAO(ConexaoMySQL conexao) {
        this.conexao = conexao;
    }

    public List<MetodoPagamento> listarPorUsuario(int usuarioId) {
        String sql = "SELECT id, usuario_id, tipo, apelido, titular, ultimos_digitos, bandeira, chave_pix, principal, criado_em "
                + "FROM metodos_pagamento WHERE usuario_id = ? ORDER BY principal DESC, id DESC";
        List<MetodoPagamento> lista = new ArrayList<>();
        try (Connection conn = conexao.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, usuarioId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
            return lista;
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao listar métodos de pagamento.", e);
        }
    }

    public Optional<MetodoPagamento> buscarPorId(int id) {
        String sql = "SELECT id, usuario_id, tipo, apelido, titular, ultimos_digitos, bandeira, chave_pix, principal, criado_em "
                + "FROM metodos_pagamento WHERE id = ?";
        try (Connection conn = conexao.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapear(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao buscar método de pagamento.", e);
        }
    }

    public MetodoPagamento inserir(MetodoPagamento metodo) {
        String limparSql = "UPDATE metodos_pagamento SET principal = 0 WHERE usuario_id = ?";
        String sql = "INSERT INTO metodos_pagamento (usuario_id, tipo, apelido, titular, ultimos_digitos, bandeira, chave_pix, principal) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = conexao.abrirConexao()) {
            if (metodo.isPrincipal()) {
                try (PreparedStatement limpa = conn.prepareStatement(limparSql)) {
                    limpa.setInt(1, metodo.getUsuarioId());
                    limpa.executeUpdate();
                }
            }
            try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                stmt.setInt(1, metodo.getUsuarioId());
                stmt.setString(2, metodo.getTipo().name());
                stmt.setString(3, metodo.getApelido());
                stmt.setString(4, metodo.getTitular());
                stmt.setString(5, metodo.getUltimosDigitos());
                stmt.setString(6, metodo.getBandeira());
                stmt.setString(7, metodo.getChavePix());
                stmt.setBoolean(8, metodo.isPrincipal());
                stmt.executeUpdate();
                try (ResultSet keys = stmt.getGeneratedKeys()) {
                    if (keys.next()) {
                        metodo.setId(keys.getInt(1));
                    }
                }
            }
            return buscarPorId(metodo.getId()).orElse(metodo);
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao salvar método de pagamento.", e);
        }
    }

    public void definirPrincipal(int usuarioId, int metodoId) {
        String limparSql = "UPDATE metodos_pagamento SET principal = 0 WHERE usuario_id = ?";
        String setSql = "UPDATE metodos_pagamento SET principal = 1 WHERE id = ? AND usuario_id = ?";
        try (Connection conn = conexao.abrirConexao()) {
            try (PreparedStatement limpa = conn.prepareStatement(limparSql)) {
                limpa.setInt(1, usuarioId);
                limpa.executeUpdate();
            }
            try (PreparedStatement setStmt = conn.prepareStatement(setSql)) {
                setStmt.setInt(1, metodoId);
                setStmt.setInt(2, usuarioId);
                setStmt.executeUpdate();
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao definir método de pagamento principal.", e);
        }
    }

    public boolean remover(int usuarioId, int metodoId) {
        String sql = "DELETE FROM metodos_pagamento WHERE id = ? AND usuario_id = ?";
        try (Connection conn = conexao.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, metodoId);
            stmt.setInt(2, usuarioId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao remover método de pagamento.", e);
        }
    }

    private static MetodoPagamento mapear(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("criado_em");
        LocalDateTime criadoEm = ts != null ? ts.toLocalDateTime() : LocalDateTime.now();
        return new MetodoPagamento(
                rs.getInt("id"),
                rs.getInt("usuario_id"),
                TipoPagamento.valueOf(rs.getString("tipo")),
                rs.getString("apelido"),
                rs.getString("titular"),
                rs.getString("ultimos_digitos"),
                rs.getString("bandeira"),
                rs.getString("chave_pix"),
                rs.getBoolean("principal"),
                criadoEm
        );
    }
}
