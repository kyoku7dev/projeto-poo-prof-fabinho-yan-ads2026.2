package com.competicoes.dao;

import com.competicoes.exception.PersistenciaException;
import com.competicoes.model.PapelUsuario;
import com.competicoes.model.TamanhoCamiseta;
import com.competicoes.model.Usuario;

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

public class UsuarioDAO {
    private static final String COLUNAS = "id, nome, email, senha, papel, telefone, cidade, clube_assessoria, "
            + "tamanho_camiseta, email_notificacoes, notif_pre_acesso, notif_confirmacao, notif_lembrete, criado_em";
    private final ConexaoMySQL conexao;

    public UsuarioDAO(ConexaoMySQL conexao) {
        this.conexao = conexao;
    }

    public List<Usuario> listarTodos() {
        String sql = "SELECT " + COLUNAS + " FROM usuarios ORDER BY id ASC";
        List<Usuario> lista = new ArrayList<>();
        try (Connection conn = conexao.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                lista.add(mapear(rs));
            }
            return lista;
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao listar usuários.", e);
        }
    }

    public Optional<Usuario> buscarPorId(int id) {
        String sql = "SELECT " + COLUNAS + " FROM usuarios WHERE id = ?";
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
            throw new PersistenciaException("Erro ao buscar usuário por ID.", e);
        }
    }

    public Optional<Usuario> buscarPorEmail(String email) {
        String sql = "SELECT " + COLUNAS + " FROM usuarios WHERE email = ?";
        try (Connection conn = conexao.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapear(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao buscar usuário por e-mail.", e);
        }
    }

    public Usuario inserir(Usuario usuario) {
        String sql = "INSERT INTO usuarios (nome, email, senha, papel, telefone, cidade, clube_assessoria, "
                + "tamanho_camiseta, email_notificacoes, notif_pre_acesso, notif_confirmacao, notif_lembrete) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = conexao.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, usuario.getNome());
            stmt.setString(2, usuario.getEmail());
            stmt.setString(3, usuario.getSenha());
            stmt.setString(4, usuario.getPapel().name());
            stmt.setString(5, usuario.getTelefone());
            stmt.setString(6, usuario.getCidade());
            stmt.setString(7, usuario.getClubeAssessoria());
            stmt.setString(8, usuario.getTamanhoCamiseta().name());
            stmt.setString(9, usuario.getEmailNotificacoes());
            stmt.setBoolean(10, usuario.isNotifPreAcesso());
            stmt.setBoolean(11, usuario.isNotifConfirmacao());
            stmt.setBoolean(12, usuario.isNotifLembrete());
            stmt.executeUpdate();
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    usuario.setId(keys.getInt(1));
                }
            }
            return buscarPorId(usuario.getId()).orElse(usuario);
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao cadastrar usuário.", e);
        }
    }

    public Usuario atualizarPerfil(Usuario usuario) {
        String sql = "UPDATE usuarios SET nome = ?, telefone = ?, cidade = ?, clube_assessoria = ?, tamanho_camiseta = ? WHERE id = ?";
        try (Connection conn = conexao.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, usuario.getNome());
            stmt.setString(2, usuario.getTelefone());
            stmt.setString(3, usuario.getCidade());
            stmt.setString(4, usuario.getClubeAssessoria());
            stmt.setString(5, usuario.getTamanhoCamiseta().name());
            stmt.setInt(6, usuario.getId());
            stmt.executeUpdate();
            return buscarPorId(usuario.getId()).orElse(usuario);
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao atualizar perfil.", e);
        }
    }

    public Usuario atualizarConfigEmail(Usuario usuario) {
        String sql = "UPDATE usuarios SET email = ?, email_notificacoes = ?, notif_pre_acesso = ?, notif_confirmacao = ?, notif_lembrete = ? WHERE id = ?";
        try (Connection conn = conexao.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, usuario.getEmail());
            stmt.setString(2, usuario.getEmailNotificacoes());
            stmt.setBoolean(3, usuario.isNotifPreAcesso());
            stmt.setBoolean(4, usuario.isNotifConfirmacao());
            stmt.setBoolean(5, usuario.isNotifLembrete());
            stmt.setInt(6, usuario.getId());
            stmt.executeUpdate();
            return buscarPorId(usuario.getId()).orElse(usuario);
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao atualizar configurações de e-mail.", e);
        }
    }

    public void atualizarSenha(int id, String novaSenha) {
        String sql = "UPDATE usuarios SET senha = ? WHERE id = ?";
        try (Connection conn = conexao.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, novaSenha);
            stmt.setInt(2, id);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao atualizar senha.", e);
        }
    }

    public static Usuario mapear(ResultSet rs) throws SQLException {
        Timestamp criadoTs = rs.getTimestamp("criado_em");
        LocalDateTime criadoEm = criadoTs != null ? criadoTs.toLocalDateTime() : LocalDateTime.now();
        return new Usuario(
                rs.getInt("id"),
                rs.getString("nome"),
                rs.getString("email"),
                rs.getString("senha"),
                PapelUsuario.valueOf(rs.getString("papel")),
                rs.getString("telefone"),
                rs.getString("cidade"),
                rs.getString("clube_assessoria"),
                TamanhoCamiseta.valueOf(rs.getString("tamanho_camiseta")),
                rs.getString("email_notificacoes"),
                rs.getBoolean("notif_pre_acesso"),
                rs.getBoolean("notif_confirmacao"),
                rs.getBoolean("notif_lembrete"),
                criadoEm
        );
    }
}
