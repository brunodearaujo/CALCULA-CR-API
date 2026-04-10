package br.edu.calculacr.model;

public class Disciplina {
    private final String nome;
    private final double nota;
    private final int cargaHoraria;

    public Disciplina(String nome, double nota, int cargaHoraria) {
        this.nome = nome;
        this.nota = nota;
        this.cargaHoraria = cargaHoraria;
    }

    public String getNome() {
        return nome;
    }

    public double getNota() {
        return nota;
    }

    public int getCargaHoraria() {
        return cargaHoraria;
    }
}
