package com.competicoes.exception;

public class RecursoNaoEncontradoException extends RegraNegocioException {
    public RecursoNaoEncontradoException(String mensagem) {
        super(mensagem, 404);
    }
}
