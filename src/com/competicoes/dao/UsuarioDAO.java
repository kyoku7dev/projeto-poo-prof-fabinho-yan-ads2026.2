package com.competicoes.dao;

import com.competicoes.exception.PersistenciaException;
import com.competicoes.model.NivelAcesso;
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
    private final ConexaoMySQL conexao;

    public UsuarioDAO(ConexaoMySQL conexao) {
        this.conexao = conexao;
    }

    public List<Usuario> listarTodos() {
        String sql = "SELECT id, nome, email, organizacao, nivel_acesso, criado_em FROM usuarios ORDER BY id ASC";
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
        String sql = "SELECT id, nome, email, organizacao, nivel_acesso, criado_em FROM usuarios WHERE id = ?";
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
        String sql = "SELECT id, nome, email, organizacao, nivel_acesso, criado_em FROM usuarios WHERE email = ?";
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
        String sql = "INSERT INTO usuarios (nome, email, organizacao, nivel_acesso) VALUES (?, ?, ?, ?)";
        try (Connection conn = conexao.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, usuario.getNome());
            stmt.setString(2, usuario.getEmail());
            stmt.setString(3, usuario.getOrganizacao());
            stmt.setString(4, usuario.getNivelAcesso().name());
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

    public static Usuario mapear(ResultSet rs) throws SQLException {
        Timestamp criadoTs = rs.getTimestamp("criado_em");
        LocalDateTime criadoEm = criadoTs != null ? criadoTs.toLocalDateTime() : LocalDateTime.now();
        return new Usuario(
                rs.getInt("id"),
                rs.getString("nome"),
                rs.getString("email"),
                rs.getString("organizacao"),
                NivelAcesso.valueOf(rs.getString("nivel_acesso")),
                criadoEm
        );
    }
}
