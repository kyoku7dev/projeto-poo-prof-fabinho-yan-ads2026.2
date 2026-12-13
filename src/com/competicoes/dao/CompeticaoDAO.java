package com.competicoes.dao;

import com.competicoes.exception.PersistenciaException;
import com.competicoes.model.Competicao;
import com.competicoes.model.CompeticaoOnline;
import com.competicoes.model.CompeticaoPresencial;
import com.competicoes.model.StatusCompeticao;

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

public class CompeticaoDAO {
    private final ConexaoMySQL conexao;

    public CompeticaoDAO(ConexaoMySQL conexao) {
        this.conexao = conexao;
    }

    public List<Competicao> listarComFiltros(String categoria, String modalidade, String status, String busca) {
        StringBuilder sql = new StringBuilder(
                "SELECT id, titulo, categoria, tipo_modalidade, descricao, local_ou_plataforma, "
                        + "detalhe_acesso, data_evento, inicio_pre_acesso, fim_pre_acesso, "
                        + "vagas_totais, vagas_reservadas, taxa_inscricao, status, organizador, criado_em "
                        + "FROM competicoes WHERE 1=1"
        );
        List<Object> params = new ArrayList<>();

        if (categoria != null && !categoria.isEmpty() && !"TODAS".equalsIgnoreCase(categoria)) {
            sql.append(" AND UPPER(categoria) = UPPER(?)");
            params.add(categoria);
        }
        if (modalidade != null && !modalidade.isEmpty() && !"TODAS".equalsIgnoreCase(modalidade)) {
            sql.append(" AND tipo_modalidade = ?");
            params.add(modalidade.toUpperCase());
        }
        if (status != null && !status.isEmpty() && !"TODOS".equalsIgnoreCase(status)) {
            sql.append(" AND status = ?");
            params.add(status.toUpperCase());
        }
        if (busca != null && !busca.isEmpty()) {
            sql.append(" AND (LOWER(titulo) LIKE ? OR LOWER(descricao) LIKE ? OR LOWER(organizador) LIKE ?)");
            String termo = "%" + busca.toLowerCase() + "%";
            params.add(termo);
            params.add(termo);
            params.add(termo);
        }
        sql.append(" ORDER BY data_evento ASC, id ASC");

        List<Competicao> lista = new ArrayList<>();
        try (Connection conn = conexao.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
            return lista;
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao listar competições.", e);
        }
    }

    public Optional<Competicao> buscarPorId(int id) {
        String sql = "SELECT id, titulo, categoria, tipo_modalidade, descricao, local_ou_plataforma, "
                + "detalhe_acesso, data_evento, inicio_pre_acesso, fim_pre_acesso, "
                + "vagas_totais, vagas_reservadas, taxa_inscricao, status, organizador, criado_em "
                + "FROM competicoes WHERE id = ?";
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
            throw new PersistenciaException("Erro ao buscar competição.", e);
        }
    }

    public Competicao inserir(Competicao competicao) {
        String sql = "INSERT INTO competicoes ("
                + "titulo, categoria, tipo_modalidade, descricao, local_ou_plataforma, detalhe_acesso, "
                + "data_evento, inicio_pre_acesso, fim_pre_acesso, vagas_totais, vagas_reservadas, "
                + "taxa_inscricao, status, organizador) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = conexao.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, competicao.getTitulo());
            stmt.setString(2, competicao.getCategoria());
            stmt.setString(3, competicao.obterTipoModalidade());
            stmt.setString(4, competicao.getDescricao());
            stmt.setString(5, competicao.getLocalOuPlataforma());
            stmt.setString(6, competicao.getDetalheAcesso());
            stmt.setTimestamp(7, Timestamp.valueOf(competicao.getDataEvento()));
            stmt.setTimestamp(8, Timestamp.valueOf(competicao.getInicioPreAcesso()));
            stmt.setTimestamp(9, Timestamp.valueOf(competicao.getFimPreAcesso()));
            stmt.setInt(10, competicao.getVagasTotais());
            stmt.setInt(11, competicao.getVagasReservadas());
            stmt.setBigDecimal(12, competicao.getTaxaInscricao());
            stmt.setString(13, competicao.getStatus().name());
            stmt.setString(14, competicao.getOrganizador());
            stmt.executeUpdate();
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    competicao.setId(keys.getInt(1));
                }
            }
            return buscarPorId(competicao.getId()).orElse(competicao);
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao criar competição.", e);
        }
    }

    public static Competicao mapear(ResultSet rs) throws SQLException {
        return mapearComPrefixo(rs, "");
    }

    public static Competicao mapearComPrefixo(ResultSet rs, String prefixo) throws SQLException {
        String modalidade = rs.getString(prefixo + "tipo_modalidade");
        int id = rs.getInt(prefixo + "id");
        String titulo = rs.getString(prefixo + "titulo");
        String categoria = rs.getString(prefixo + "categoria");
        String descricao = rs.getString(prefixo + "descricao");
        String localOuPlataforma = rs.getString(prefixo + "local_ou_plataforma");
        String detalheAcesso = rs.getString(prefixo + "detalhe_acesso");
        LocalDateTime dataEvento = rs.getTimestamp(prefixo + "data_evento").toLocalDateTime();
        LocalDateTime inicioPre = rs.getTimestamp(prefixo + "inicio_pre_acesso").toLocalDateTime();
        LocalDateTime fimPre = rs.getTimestamp(prefixo + "fim_pre_acesso").toLocalDateTime();
        int vagasTotais = rs.getInt(prefixo + "vagas_totais");
        int vagasReservadas = rs.getInt(prefixo + "vagas_reservadas");
        java.math.BigDecimal taxa = rs.getBigDecimal(prefixo + "taxa_inscricao");
        StatusCompeticao status = StatusCompeticao.valueOf(rs.getString(prefixo + "status"));
        String organizador = rs.getString(prefixo + "organizador");
        Timestamp criadoTs = rs.getTimestamp(prefixo + "criado_em");
        LocalDateTime criadoEm = criadoTs != null ? criadoTs.toLocalDateTime() : LocalDateTime.now();

        if ("ONLINE".equalsIgnoreCase(modalidade)) {
            return new CompeticaoOnline(
                    id, titulo, categoria, descricao, localOuPlataforma, detalheAcesso,
                    dataEvento, inicioPre, fimPre, vagasTotais, vagasReservadas, taxa,
                    status, organizador, criadoEm
            );
        }
        return new CompeticaoPresencial(
                id, titulo, categoria, descricao, localOuPlataforma, detalheAcesso,
                dataEvento, inicioPre, fimPre, vagasTotais, vagasReservadas, taxa,
                status, organizador, criadoEm
        );
    }
}
