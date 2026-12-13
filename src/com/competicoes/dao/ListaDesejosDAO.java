package com.competicoes.dao;

import com.competicoes.exception.PersistenciaException;
import com.competicoes.model.Competicao;
import com.competicoes.model.ItemListaDesejos;
import com.competicoes.model.PrioridadeDesejo;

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

public class ListaDesejosDAO {
    private final ConexaoMySQL conexao;

    public ListaDesejosDAO(ConexaoMySQL conexao) {
        this.conexao = conexao;
    }

    public List<ItemListaDesejos> listarPorUsuario(int usuarioId) {
        String sql = "SELECT d.id, d.usuario_id, d.competicao_id, d.prioridade, d.observacao, d.criado_em, "
                + "c.id AS c_id, c.titulo AS c_titulo, c.distancia AS c_distancia, c.categoria AS c_categoria, "
                + "c.tipo_modalidade AS c_tipo_modalidade, c.descricao AS c_descricao, "
                + "c.local_ou_plataforma AS c_local_ou_plataforma, c.detalhe_acesso AS c_detalhe_acesso, "
                + "c.cidade AS c_cidade, c.data_evento AS c_data_evento, c.inicio_pre_acesso AS c_inicio_pre_acesso, "
                + "c.fim_pre_acesso AS c_fim_pre_acesso, c.vagas_totais AS c_vagas_totais, "
                + "c.vagas_reservadas AS c_vagas_reservadas, c.taxa_inscricao AS c_taxa_inscricao, "
                + "c.status AS c_status, c.organizador AS c_organizador, c.criado_em AS c_criado_em "
                + "FROM lista_desejos d "
                + "INNER JOIN competicoes c ON c.id = d.competicao_id "
                + "WHERE d.usuario_id = ? "
                + "ORDER BY FIELD(d.prioridade, 'ALTA', 'MEDIA', 'BAIXA'), d.criado_em DESC";

        List<ItemListaDesejos> lista = new ArrayList<>();
        try (Connection conn = conexao.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, usuarioId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Timestamp criadoTs = rs.getTimestamp("criado_em");
                    LocalDateTime criadoEm = criadoTs != null ? criadoTs.toLocalDateTime() : LocalDateTime.now();
                    Competicao competicao = CompeticaoDAO.mapearComPrefixo(rs, "c_");
                    lista.add(new ItemListaDesejos(
                            rs.getInt("id"),
                            rs.getInt("usuario_id"),
                            rs.getInt("competicao_id"),
                            PrioridadeDesejo.valueOf(rs.getString("prioridade")),
                            rs.getString("observacao"),
                            criadoEm,
                            competicao
                    ));
                }
            }
            return lista;
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao listar corridas desejadas.", e);
        }
    }

    public Optional<ItemListaDesejos> buscarPorUsuarioECompeticao(int usuarioId, int competicaoId) {
        String sql = "SELECT id, usuario_id, competicao_id, prioridade, observacao, criado_em "
                + "FROM lista_desejos WHERE usuario_id = ? AND competicao_id = ?";
        try (Connection conn = conexao.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, usuarioId);
            stmt.setInt(2, competicaoId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Timestamp criadoTs = rs.getTimestamp("criado_em");
                    LocalDateTime criadoEm = criadoTs != null ? criadoTs.toLocalDateTime() : LocalDateTime.now();
                    return Optional.of(new ItemListaDesejos(
                            rs.getInt("id"),
                            rs.getInt("usuario_id"),
                            rs.getInt("competicao_id"),
                            PrioridadeDesejo.valueOf(rs.getString("prioridade")),
                            rs.getString("observacao"),
                            criadoEm,
                            null
                    ));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao consultar lista de desejos.", e);
        }
    }

    public ItemListaDesejos salvarOuAtualizar(int usuarioId, int competicaoId, PrioridadeDesejo prioridade, String observacao) {
        Optional<ItemListaDesejos> existente = buscarPorUsuarioECompeticao(usuarioId, competicaoId);
        if (existente.isPresent()) {
            String updateSql = "UPDATE lista_desejos SET prioridade = ?, observacao = ? WHERE id = ?";
            try (Connection conn = conexao.abrirConexao();
                 PreparedStatement stmt = conn.prepareStatement(updateSql)) {
                stmt.setString(1, prioridade.name());
                stmt.setString(2, observacao);
                stmt.setInt(3, existente.get().getId());
                stmt.executeUpdate();
            } catch (SQLException e) {
                throw new PersistenciaException("Erro ao atualizar corrida desejada.", e);
            }
        } else {
            String insertSql = "INSERT INTO lista_desejos (usuario_id, competicao_id, prioridade, observacao) VALUES (?, ?, ?, ?)";
            try (Connection conn = conexao.abrirConexao();
                 PreparedStatement stmt = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                stmt.setInt(1, usuarioId);
                stmt.setInt(2, competicaoId);
                stmt.setString(3, prioridade.name());
                stmt.setString(4, observacao);
                stmt.executeUpdate();
            } catch (SQLException e) {
                throw new PersistenciaException("Erro ao adicionar corrida desejada.", e);
            }
        }
        return listarPorUsuario(usuarioId).stream()
                .filter(item -> item.getCompeticaoId() == competicaoId)
                .findFirst()
                .orElseThrow(() -> new PersistenciaException("Falha ao recuperar item salvo.", null));
    }

    public boolean remover(int usuarioId, int competicaoId) {
        String sql = "DELETE FROM lista_desejos WHERE usuario_id = ? AND competicao_id = ?";
        try (Connection conn = conexao.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, usuarioId);
            stmt.setInt(2, competicaoId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao remover corrida desejada.", e);
        }
    }
}
