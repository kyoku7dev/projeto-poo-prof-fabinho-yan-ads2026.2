package com.competicoes.model;

public interface Reservavel {
    boolean possuiVagasDisponiveis();
    int vagasRestantes();
    String obterTipoModalidade();
    String resumoAcesso();
}
