package com.competicoes.service;

import com.competicoes.dao.UsuarioDAO;
import com.competicoes.exception.RecursoNaoEncontradoException;
import com.competicoes.exception.RegraNegocioException;
import com.competicoes.model.NivelAcesso;
import com.competicoes.model.Usuario;

import java.util.List;

public class UsuarioService {
    private final UsuarioDAO usuarioDAO;

    public UsuarioService(UsuarioDAO usuarioDAO) {
        this.usuarioDAO = usuarioDAO;
    }

    public List<Usuario> listarTodos() {
        return usuarioDAO.listarTodos();
    }

    public Usuario buscarPorId(int id) {
        return usuarioDAO.buscarPorId(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
    }

    public Usuario cadastrar(String nome, String email, String organizacao, NivelAcesso nivelAcesso) {
        if (nome == null || nome.trim().isEmpty()) {
            throw new RegraNegocioException("Nome do participante é obrigatório.");
        }
        if (email == null || !email.contains("@")) {
            throw new RegraNegocioException("Informe um e-mail válido.");
        }
        String emailNormalizado = email.trim().toLowerCase();
        if (usuarioDAO.buscarPorEmail(emailNormalizado).isPresent()) {
            throw new RegraNegocioException("Já existe um participante cadastrado com esse e-mail.");
        }
        Usuario novo = new Usuario();
        novo.setNome(nome.trim());
        novo.setEmail(emailNormalizado);
        novo.setOrganizacao(organizacao != null && !organizacao.trim().isEmpty() ? organizacao.trim() : "Comunidade Geral");
        novo.setNivelAcesso(nivelAcesso != null ? nivelAcesso : NivelAcesso.VIP_PRE_ACESSO);
        return usuarioDAO.inserir(novo);
    }
}
