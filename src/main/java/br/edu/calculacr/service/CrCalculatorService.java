package br.edu.calculacr.service;

import br.edu.calculacr.model.Disciplina;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CrCalculatorService {
    private static final Pattern SEMESTRE_SIGLA_PATTERN = Pattern.compile("^(\\d+).*$");

    public double calcularCr(List<Disciplina> disciplinas) {
        if (disciplinas == null || disciplinas.isEmpty()) {
            throw new IllegalArgumentException("Informe ao menos uma disciplina.");
        }

        double somaPonderada = 0.0;
        int cargaTotal = 0;

        for (Disciplina disciplina : disciplinas) {
            if (disciplina.getCargaHoraria() <= 0) {
                throw new IllegalArgumentException("A carga horaria deve ser maior que zero.");
            }
            somaPonderada += disciplina.getNota() * disciplina.getCargaHoraria();
            cargaTotal += disciplina.getCargaHoraria();
        }

        if (cargaTotal == 0) {
            throw new IllegalArgumentException("Carga horaria total invalida.");
        }

        return somaPonderada / cargaTotal;
    }

    public Map<Integer, Double> calcularCrPorSemestre(List<Disciplina> disciplinas) {
        if (disciplinas == null || disciplinas.isEmpty()) {
            return new LinkedHashMap<>();
        }

        Map<Integer, Double> somaPonderadaPorSemestre = new TreeMap<>();
        Map<Integer, Integer> cargaTotalPorSemestre = new TreeMap<>();

        for (Disciplina disciplina : disciplinas) {
            Integer semestre = extrairSemestre(disciplina.getNome());
            if (semestre == null || disciplina.getCargaHoraria() <= 0) {
                continue;
            }

            somaPonderadaPorSemestre.merge(
                    semestre,
                    disciplina.getNota() * disciplina.getCargaHoraria(),
                    Double::sum
            );
            cargaTotalPorSemestre.merge(semestre, disciplina.getCargaHoraria(), Integer::sum);
        }

        Map<Integer, Double> resultado = new LinkedHashMap<>();
        for (Map.Entry<Integer, Double> entry : somaPonderadaPorSemestre.entrySet()) {
            Integer semestre = entry.getKey();
            int cargaTotal = cargaTotalPorSemestre.getOrDefault(semestre, 0);
            if (cargaTotal > 0) {
                resultado.put(semestre, entry.getValue() / cargaTotal);
            }
        }
        return resultado;
    }

    private Integer extrairSemestre(String sigla) {
        if (sigla == null || sigla.isBlank()) {
            return null;
        }
        Matcher matcher = SEMESTRE_SIGLA_PATTERN.matcher(sigla.trim().toUpperCase());
        if (!matcher.matches()) {
            return null;
        }
        return Integer.parseInt(matcher.group(1));
    }
}
