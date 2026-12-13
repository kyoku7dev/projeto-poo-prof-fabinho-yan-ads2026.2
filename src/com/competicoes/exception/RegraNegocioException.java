package com.competicoes.exception;

public class RegraNegocioException extends RuntimeException {
    private final int statusHttp;

    public RegraNegocioException(String mensagem) {
        super(mensagem);
        this.statusHttp = 400;
    }

    public RegraNegocioException(String mensagem, int statusHttp) {
        super(mensagem);
        this.statusHttp = statusHttp;
    }

    public int getStatusHttp() {
        return statusHttp;
    }
}
