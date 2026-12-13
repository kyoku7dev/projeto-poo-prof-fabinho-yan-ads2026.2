package com.competicoes.dao;

import com.competicoes.exception.PersistenciaException;
import com.competicoes.model.NotificacaoEmail;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class LogEmailDAO {
    private final ConexaoMySQL conexao;

    public LogEmailDAO(ConexaoMySQL conexao) {
        this.conexao = conexao;
    }

    public NotificacaoEmail registrar(int usuarioId, String destinatario, String assunto, String mensagem) {
        String sql = "INSERT INTO logs_email (usuario_id, destinatario, assunto, mensagem) VALUES (?, ?, ?, ?)";
        try (Connection conn = conexao.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, usuarioId);
            stmt.setString(2, destinatario);
            stmt.setString(3, assunto);
            stmt.setString(4, mensagem);
            stmt.executeUpdate();
            int id = 0;
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    id = keys.getInt(1);
                }
            }
            return new NotificacaoEmail(id, usuarioId, destinatario, assunto, mensagem, LocalDateTime.now());
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao registrar notificação de e-mail.", e);
        }
    }

    public List<NotificacaoEmail> listarPorUsuario(int usuarioId) {
        String sql = "SELECT id, usuario_id, destinatario, assunto, mensagem, enviado_em "
                + "FROM logs_email WHERE usuario_id = ? ORDER BY enviado_em DESC, id DESC LIMIT 20";
        List<NotificacaoEmail> lista = new ArrayList<>();
        try (Connection conn = conexao.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, usuarioId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("enviado_em");
                    LocalDateTime enviadoEm = ts != null ? ts.toLocalDateTime() : LocalDateTime.now();
                    lista.add(new NotificacaoEmail(
                            rs.getInt("id"),
                            rs.getInt("usuario_id"),
                            rs.getString("destinatario"),
                            rs.getString("assunto"),
                            rs.getString("mensagem"),
                            enviadoEm
                    ));
                }
            }
            return lista;
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao listar histórico de e-mails.", e);
        }
    }
}
