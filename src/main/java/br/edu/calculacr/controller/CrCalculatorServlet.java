package br.edu.calculacr.controller;

import br.edu.calculacr.model.Disciplina;
import br.edu.calculacr.service.CrCalculatorService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CrCalculatorServlet extends HttpServlet {

    private final CrCalculatorService calculatorService = new CrCalculatorService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.getRequestDispatcher("/index.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String[] nomes = req.getParameterValues("disciplina");
        String[] notas = req.getParameterValues("nota");
        String[] cargas = req.getParameterValues("cargaHoraria");

        List<Disciplina> disciplinas = new ArrayList<>();

        try {
            if (nomes == null || notas == null || cargas == null) {
                throw new IllegalArgumentException("Preencha os campos para calcular o CR.");
            }

            int totalLinhas = Math.min(nomes.length, Math.min(notas.length, cargas.length));
            for (int i = 0; i < totalLinhas; i++) {
                String nome = nomes[i] == null ? "" : nomes[i].trim();
                String notaTexto = notas[i] == null ? "" : notas[i].trim().replace(",", ".");
                String cargaTexto = cargas[i] == null ? "" : cargas[i].trim();

                if (nome.isEmpty() && notaTexto.isEmpty() && cargaTexto.isEmpty()) {
                    continue;
                }

                if (nome.isEmpty() || notaTexto.isEmpty() || cargaTexto.isEmpty()) {
                    throw new IllegalArgumentException("Todas as colunas da disciplina devem ser preenchidas.");
                }

                double nota = Double.parseDouble(notaTexto);
                int cargaHoraria = Integer.parseInt(cargaTexto);

                disciplinas.add(new Disciplina(nome, nota, cargaHoraria));
            }

            double cr = calculatorService.calcularCr(disciplinas);
            Map<Integer, Double> crPorSemestre = calculatorService.calcularCrPorSemestre(disciplinas);

            req.setAttribute("resultadoCr", String.format("%.2f", cr));
            req.setAttribute("resultadoCrTotal", String.format("%.2f", cr));
            req.setAttribute("resultadoCrSemestres", formatarCrPorSemestre(crPorSemestre));
            req.setAttribute("disciplinas", disciplinas);
        } catch (NumberFormatException ex) {
            req.setAttribute("erro", "Use apenas numeros validos para nota e carga horaria.");
        } catch (IllegalArgumentException ex) {
            req.setAttribute("erro", ex.getMessage());
        }

        req.getRequestDispatcher("/index.jsp").forward(req, resp);
    }

    private Map<Integer, String> formatarCrPorSemestre(Map<Integer, Double> crPorSemestre) {
        Map<Integer, String> formatado = new LinkedHashMap<>();
        for (Map.Entry<Integer, Double> entry : crPorSemestre.entrySet()) {
            formatado.put(entry.getKey(), String.format("%.2f", entry.getValue()));
        }
        return formatado;
    }
}
