package com.competicoes.model;

import java.time.LocalDateTime;

public abstract class EntidadeBase {
    private int id;
    private LocalDateTime criadoEm;

    protected EntidadeBase() {
        this.criadoEm = LocalDateTime.now();
    }

    protected EntidadeBase(int id, LocalDateTime criadoEm) {
        this.id = id;
        this.criadoEm = criadoEm != null ? criadoEm : LocalDateTime.now();
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public void setCriadoEm(LocalDateTime criadoEm) {
        this.criadoEm = criadoEm;
    }
}
