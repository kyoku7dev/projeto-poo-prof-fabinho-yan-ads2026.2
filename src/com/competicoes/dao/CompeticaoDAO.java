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
    private static final String COLUNAS = "id, titulo, distancia, categoria, tipo_modalidade, descricao, "
            + "local_ou_plataforma, detalhe_acesso, cidade, data_evento, inicio_pre_acesso, fim_pre_acesso, "
            + "vagas_totais, vagas_reservadas, taxa_inscricao, status, organizador, criado_em";
    private final ConexaoMySQL conexao;

    public CompeticaoDAO(ConexaoMySQL conexao) {
        this.conexao = conexao;
    }

    public List<Competicao> listarComFiltros(String categoria, String modalidade, String status, String distancia, String busca) {
        StringBuilder sql = new StringBuilder("SELECT " + COLUNAS + " FROM competicoes WHERE 1=1");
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
        if (distancia != null && !distancia.isEmpty() && !"TODAS".equalsIgnoreCase(distancia)) {
            sql.append(" AND UPPER(distancia) = UPPER(?)");
            params.add(distancia);
        }
        if (busca != null && !busca.isEmpty()) {
            sql.append(" AND (LOWER(titulo) LIKE ? OR LOWER(cidade) LIKE ? OR LOWER(local_ou_plataforma) LIKE ? OR LOWER(organizador) LIKE ?)");
            String termo = "%" + busca.toLowerCase() + "%";
            params.add(termo);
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
            throw new PersistenciaException("Erro ao listar corridas.", e);
        }
    }

    public Optional<Competicao> buscarPorId(int id) {
        String sql = "SELECT " + COLUNAS + " FROM competicoes WHERE id = ?";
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
            throw new PersistenciaException("Erro ao buscar corrida.", e);
        }
    }

    public Competicao inserir(Competicao competicao) {
        String sql = "INSERT INTO competicoes ("
                + "titulo, distancia, categoria, tipo_modalidade, descricao, local_ou_plataforma, detalhe_acesso, cidade, "
                + "data_evento, inicio_pre_acesso, fim_pre_acesso, vagas_totais, vagas_reservadas, "
                + "taxa_inscricao, status, organizador) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = conexao.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencherParametros(stmt, competicao, false);
            stmt.executeUpdate();
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    competicao.setId(keys.getInt(1));
                }
            }
            return buscarPorId(competicao.getId()).orElse(competicao);
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao criar corrida.", e);
        }
    }

    public Competicao atualizar(Competicao competicao) {
        String sql = "UPDATE competicoes SET "
                + "titulo = ?, distancia = ?, categoria = ?, tipo_modalidade = ?, descricao = ?, "
                + "local_ou_plataforma = ?, detalhe_acesso = ?, cidade = ?, data_evento = ?, "
                + "inicio_pre_acesso = ?, fim_pre_acesso = ?, vagas_totais = ?, taxa_inscricao = ?, "
                + "status = ?, organizador = ? "
                + "WHERE id = ?";
        try (Connection conn = conexao.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            preencherParametros(stmt, competicao, true);
            stmt.executeUpdate();
            return buscarPorId(competicao.getId()).orElse(competicao);
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao atualizar corrida.", e);
        }
    }

    public boolean excluir(int id) {
        String sql = "DELETE FROM competicoes WHERE id = ?";
        try (Connection conn = conexao.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao excluir corrida.", e);
        }
    }

    private static void preencherParametros(PreparedStatement stmt, Competicao c, boolean isUpdate) throws SQLException {
        stmt.setString(1, c.getTitulo());
        stmt.setString(2, c.getDistancia());
        stmt.setString(3, c.getCategoria());
        stmt.setString(4, c.obterTipoModalidade());
        stmt.setString(5, c.getDescricao());
        stmt.setString(6, c.getLocalOuPlataforma());
        stmt.setString(7, c.getDetalheAcesso());
        stmt.setString(8, c.getCidade());
        stmt.setTimestamp(9, Timestamp.valueOf(c.getDataEvento()));
        stmt.setTimestamp(10, Timestamp.valueOf(c.getInicioPreAcesso()));
        stmt.setTimestamp(11, Timestamp.valueOf(c.getFimPreAcesso()));
        stmt.setInt(12, c.getVagasTotais());
        if (!isUpdate) {
            stmt.setInt(13, c.getVagasReservadas());
            stmt.setBigDecimal(14, c.getTaxaInscricao());
            stmt.setString(15, c.getStatus().name());
            stmt.setString(16, c.getOrganizador());
        } else {
            stmt.setBigDecimal(13, c.getTaxaInscricao());
            stmt.setString(14, c.getStatus().name());
            stmt.setString(15, c.getOrganizador());
            stmt.setInt(16, c.getId());
        }
    }

    public static Competicao mapear(ResultSet rs) throws SQLException {
        return mapearComPrefixo(rs, "");
    }

    public static Competicao mapearComPrefixo(ResultSet rs, String prefixo) throws SQLException {
        String modalidade = rs.getString(prefixo + "tipo_modalidade");
        int id = rs.getInt(prefixo + "id");
        String titulo = rs.getString(prefixo + "titulo");
        String distancia = rs.getString(prefixo + "distancia");
        String categoria = rs.getString(prefixo + "categoria");
        String descricao = rs.getString(prefixo + "descricao");
        String localOuPlataforma = rs.getString(prefixo + "local_ou_plataforma");
        String detalheAcesso = rs.getString(prefixo + "detalhe_acesso");
        String cidade = rs.getString(prefixo + "cidade");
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
                    id, titulo, distancia, categoria, descricao, localOuPlataforma, detalheAcesso, cidade,
                    dataEvento, inicioPre, fimPre, vagasTotais, vagasReservadas, taxa,
                    status, organizador, criadoEm
            );
        }
        return new CompeticaoPresencial(
                id, titulo, distancia, categoria, descricao, localOuPlataforma, detalheAcesso, cidade,
                dataEvento, inicioPre, fimPre, vagasTotais, vagasReservadas, taxa,
                status, organizador, criadoEm
        );
    }
}
