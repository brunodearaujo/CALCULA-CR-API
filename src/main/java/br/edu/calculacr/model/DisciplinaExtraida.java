package br.edu.calculacr.model;

public class DisciplinaExtraida {
    private final String nome;
    private final String sigla;
    private final int cargaHoraria;
    private final double nota;

    public DisciplinaExtraida(String nome, String sigla, int cargaHoraria, double nota) {
        this.nome = nome;
        this.sigla = sigla;
        this.cargaHoraria = cargaHoraria;
        this.nota = nota;
    }

    public String getNome() {
        return nome;
    }

    public String getSigla() {
        return sigla;
    }

    public int getCargaHoraria() {
        return cargaHoraria;
    }

    public double getNota() {
        return nota;
    }
}
