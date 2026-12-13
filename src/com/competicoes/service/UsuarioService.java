package com.competicoes.service;

import com.competicoes.dao.UsuarioDAO;
import com.competicoes.exception.RecursoNaoEncontradoException;
import com.competicoes.exception.RegraNegocioException;
import com.competicoes.model.PapelUsuario;
import com.competicoes.model.TamanhoCamiseta;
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

    public Usuario exigirAdmin(int usuarioId) {
        Usuario u = buscarPorId(usuarioId);
        if (!u.isAdministrador()) {
            throw new RegraNegocioException("Acesso restrito a contas de Administrador.", 403);
        }
        return u;
    }

    public Usuario autenticar(String email, String senha) {
        if (email == null || email.trim().isEmpty() || senha == null || senha.isEmpty()) {
            throw new RegraNegocioException("Informe e-mail e senha para entrar.");
        }
        Usuario usuario = usuarioDAO.buscarPorEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new RegraNegocioException("E-mail ou senha inválidos.", 401));
        if (!usuario.getSenha().equals(senha)) {
            throw new RegraNegocioException("E-mail ou senha inválidos.", 401);
        }
        return usuario;
    }

    public Usuario cadastrar(
            String nome,
            String email,
            String senha,
            String telefone,
            String cidade,
            String clubeAssessoria,
            TamanhoCamiseta tamanhoCamiseta
    ) {
        if (nome == null || nome.trim().isEmpty()) {
            throw new RegraNegocioException("Nome completo é obrigatório.");
        }
        if (email == null || !email.contains("@")) {
            throw new RegraNegocioException("Informe um e-mail válido.");
        }
        if (senha == null || senha.length() < 4) {
            throw new RegraNegocioException("A senha deve ter pelo menos 4 caracteres.");
        }
        String emailNormalizado = email.trim().toLowerCase();
        if (usuarioDAO.buscarPorEmail(emailNormalizado).isPresent()) {
            throw new RegraNegocioException("Já existe uma conta cadastrada com esse e-mail.");
        }
        Usuario novo = new Usuario();
        novo.setNome(nome.trim());
        novo.setEmail(emailNormalizado);
        novo.setSenha(senha);
        novo.setPapel(PapelUsuario.USUARIO);
        novo.setTelefone(telefone != null ? telefone.trim() : "");
        novo.setCidade(cidade != null ? cidade.trim() : "");
        novo.setClubeAssessoria(clubeAssessoria != null ? clubeAssessoria.trim() : "");
        novo.setTamanhoCamiseta(tamanhoCamiseta != null ? tamanhoCamiseta : TamanhoCamiseta.M);
        novo.setEmailNotificacoes(emailNormalizado);
        novo.setNotifPreAcesso(true);
        novo.setNotifConfirmacao(true);
        novo.setNotifLembrete(true);
        return usuarioDAO.inserir(novo);
    }

    public Usuario atualizarPerfil(
            int usuarioId,
            String nome,
            String telefone,
            String cidade,
            String clubeAssessoria,
            TamanhoCamiseta tamanhoCamiseta
    ) {
        Usuario atual = buscarPorId(usuarioId);
        if (nome == null || nome.trim().isEmpty()) {
            throw new RegraNegocioException("O nome não pode ficar em branco.");
        }
        atual.setNome(nome.trim());
        atual.setTelefone(telefone != null ? telefone.trim() : "");
        atual.setCidade(cidade != null ? cidade.trim() : "");
        atual.setClubeAssessoria(clubeAssessoria != null ? clubeAssessoria.trim() : "");
        if (tamanhoCamiseta != null) {
            atual.setTamanhoCamiseta(tamanhoCamiseta);
        }
        return usuarioDAO.atualizarPerfil(atual);
    }

    public Usuario atualizarConfigEmail(
            int usuarioId,
            String emailPrincipal,
            String emailNotificacoes,
            boolean notifPreAcesso,
            boolean notifConfirmacao,
            boolean notifLembrete
    ) {
        Usuario atual = buscarPorId(usuarioId);
        if (emailPrincipal == null || !emailPrincipal.contains("@")) {
            throw new RegraNegocioException("Informe um e-mail principal válido.");
        }
        String emailNorm = emailPrincipal.trim().toLowerCase();
        if (!emailNorm.equalsIgnoreCase(atual.getEmail()) && usuarioDAO.buscarPorEmail(emailNorm).isPresent()) {
            throw new RegraNegocioException("Esse e-mail já está em uso por outra conta.");
        }
        String notifNorm = (emailNotificacoes != null && emailNotificacoes.contains("@"))
                ? emailNotificacoes.trim().toLowerCase()
                : emailNorm;

        atual.setEmail(emailNorm);
        atual.setEmailNotificacoes(notifNorm);
        atual.setNotifPreAcesso(notifPreAcesso);
        atual.setNotifConfirmacao(notifConfirmacao);
        atual.setNotifLembrete(notifLembrete);
        return usuarioDAO.atualizarConfigEmail(atual);
    }

    public void alterarSenha(int usuarioId, String senhaAtual, String novaSenha) {
        Usuario atual = buscarPorId(usuarioId);
        if (senhaAtual == null || !atual.getSenha().equals(senhaAtual)) {
            throw new RegraNegocioException("Senha atual incorreta.");
        }
        if (novaSenha == null || novaSenha.length() < 4) {
            throw new RegraNegocioException("Nova senha deve ter pelo menos 4 caracteres.");
        }
        usuarioDAO.atualizarSenha(usuarioId, novaSenha);
    }
}
