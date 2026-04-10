package br.edu.calculacr.controller;

import br.edu.calculacr.model.Disciplina;
import br.edu.calculacr.model.DisciplinaExtraida;
import br.edu.calculacr.service.CrCalculatorService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@MultipartConfig
public class PdfUploadServlet extends HttpServlet {
    private static final Logger LOGGER = Logger.getLogger(PdfUploadServlet.class.getName());
    private static final Pattern LINHA_DISCIPLINA_PATTERN =
            Pattern.compile("^\\s*(\\d{4})\\s*/\\s*(\\d)\\s+([1-9][A-Z]{2,4})\\s+\\d+.*$");
    private static final Pattern NOTA_PATTERN =
            Pattern.compile("AV([12F])\\s*([0-9]+(?:[\\.,][0-9]+)?)");
    private final CrCalculatorService crCalculatorService = new CrCalculatorService();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        LOGGER.info("[PdfUploadServlet] Inicio do processamento de upload.");
        Part pdfPart = req.getPart("historicoPdf");

        if (pdfPart == null || pdfPart.getSize() == 0) {
            LOGGER.warning("[PdfUploadServlet] Upload invalido: part nula ou vazia.");
            req.setAttribute("erro", "Selecione um arquivo PDF para envio.");
            req.getRequestDispatcher("/index.jsp").forward(req, resp);
            return;
        }

        String fileName = pdfPart.getSubmittedFileName();
        String contentType = pdfPart.getContentType();
        LOGGER.info("[PdfUploadServlet] Arquivo recebido: nome=" + fileName
                + ", contentType=" + contentType + ", tamanho=" + pdfPart.getSize() + " bytes");
        boolean pdfValido = "application/pdf".equalsIgnoreCase(contentType)
                || (fileName != null && fileName.toLowerCase().endsWith(".pdf"));

        if (!pdfValido) {
            LOGGER.warning("[PdfUploadServlet] Arquivo rejeitado: tipo invalido.");
            req.setAttribute("erro", "Arquivo invalido. Envie um PDF.");
            req.getRequestDispatcher("/index.jsp").forward(req, resp);
            return;
        }

        byte[] pdfBytes = pdfPart.getInputStream().readAllBytes();
        LOGGER.info("[PdfUploadServlet] Bytes carregados em memoria: " + pdfBytes.length);
        String textoPdf;
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            textoPdf = stripper.getText(document);
            LOGGER.info("[PdfUploadServlet] PDF lido com sucesso. Paginas=" + document.getNumberOfPages()
                    + ", tamanhoTexto=" + textoPdf.length());
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "[PdfUploadServlet] Erro ao abrir/extrair texto do PDF.", ex);
            req.setAttribute("erro", "Nao foi possivel ler o PDF enviado.");
            req.getRequestDispatcher("/index.jsp").forward(req, resp);
            return;
        }

        if (!isLegivel(textoPdf)) {
            LOGGER.warning("[PdfUploadServlet] PDF nao legivel para extracao de texto.");
            req.setAttribute("erro", "PDF nao legivel. Envie o PDF original gerado pelo Coruja.");
            req.getRequestDispatcher("/index.jsp").forward(req, resp);
            return;
        }

        if (!isCompativelComRelatorio(textoPdf)) {
            LOGGER.warning("[PdfUploadServlet] PDF legivel, mas incompativel com layout esperado do Coruja.");
            req.setAttribute("erro",
                    "Formato de PDF incompativel. Envie o PDF original do Coruja com texto selecionavel.");
            req.getRequestDispatcher("/index.jsp").forward(req, resp);
            return;
        }

        Map<String, MateriaCatalogo> catalogo = carregarCatalogoMaterias();
        LOGGER.info("[PdfUploadServlet] Catalogo carregado. Total de materias no CSV: " + catalogo.size());
        List<DisciplinaExtraida> disciplinasExtraidas = extrairDisciplinas(textoPdf, catalogo);
        LOGGER.info("[PdfUploadServlet] Disciplinas extraidas do PDF: " + disciplinasExtraidas.size());

        if (disciplinasExtraidas.isEmpty()) {
            LOGGER.warning("[PdfUploadServlet] Nenhuma disciplina valida encontrada apos parser.");
            req.setAttribute("erro",
                    "Nao foi possivel identificar disciplinas no formato esperado. Envie o PDF original do Coruja.");
            req.getRequestDispatcher("/index.jsp").forward(req, resp);
            return;
        }

        req.setAttribute("disciplinasExtraidas", disciplinasExtraidas);
        try {
            List<Disciplina> disciplinasParaCalculo = new ArrayList<>();
            for (DisciplinaExtraida disciplina : disciplinasExtraidas) {
                disciplinasParaCalculo.add(new Disciplina(
                        disciplina.getSigla(),
                        disciplina.getNota(),
                        disciplina.getCargaHoraria()
                ));
            }

            double crCalculado = crCalculatorService.calcularCr(disciplinasParaCalculo);
            Map<Integer, Double> crPorSemestre = crCalculatorService.calcularCrPorSemestre(disciplinasParaCalculo);
            req.setAttribute("resultadoCr", String.format("%.2f", crCalculado));
            req.setAttribute("resultadoCrTotal", String.format("%.2f", crCalculado));
            req.setAttribute("resultadoCrSemestres", formatarCrPorSemestre(crPorSemestre));
            LOGGER.info("[PdfUploadServlet] CR calculado automaticamente: " + crCalculado);
        } catch (Exception ex) {
            LOGGER.log(Level.WARNING, "[PdfUploadServlet] Falha ao calcular CR automaticamente apos upload.", ex);
            req.setAttribute("erro", "Nao foi possivel calcular automaticamente o CR. Revise os dados e tente novamente.");
        }

        req.setAttribute("mensagemPdf", "PDF lido com sucesso. " + disciplinasExtraidas.size()
                + " disciplinas preencheram a tabela automaticamente e o CR foi calculado.");
        LOGGER.info("[PdfUploadServlet] Processamento finalizado com sucesso.");
        req.getRequestDispatcher("/index.jsp").forward(req, resp);
    }

    private Map<Integer, String> formatarCrPorSemestre(Map<Integer, Double> crPorSemestre) {
        Map<Integer, String> formatado = new LinkedHashMap<>();
        for (Map.Entry<Integer, Double> entry : crPorSemestre.entrySet()) {
            formatado.put(entry.getKey(), String.format("%.2f", entry.getValue()));
        }
        return formatado;
    }

    private boolean isLegivel(String textoPdf) {
        if (textoPdf == null || textoPdf.isBlank()) {
            LOGGER.warning("[PdfUploadServlet] isLegivel=false: texto nulo ou vazio.");
            return false;
        }
        long caracteresLegiveis = textoPdf.chars()
                .filter(Character::isLetterOrDigit)
                .count();
        LOGGER.info("[PdfUploadServlet] Caracteres alfanumericos detectados: " + caracteresLegiveis);
        return caracteresLegiveis >= 80;
    }

    private boolean isCompativelComRelatorio(String textoPdf) {
        String normalizado = normalizar(textoPdf);
        boolean possuiCabecalho = normalizado.contains("relatorio de notas")
                && normalizado.matches("(?s).*ano\\s*/\\s*periodo.*")
                && normalizado.contains("disciplina");
        if (!possuiCabecalho) {
            LOGGER.warning("[PdfUploadServlet] isCompativel=false: cabecalho esperado nao encontrado.");
            return false;
        }

        int linhasCompativeis = 0;
        String[] linhas = textoPdf.split("\\R");
        for (String linha : linhas) {
            Matcher matcher = LINHA_DISCIPLINA_PATTERN.matcher(linha);
            if (matcher.matches()) {
                linhasCompativeis++;
                if (linhasCompativeis >= 2) {
                    LOGGER.info("[PdfUploadServlet] Linhas compativeis encontradas: " + linhasCompativeis);
                    return true;
                }
            }
        }
        LOGGER.warning("[PdfUploadServlet] isCompativel=false: nao encontrou linhas de disciplina suficientes.");
        return false;
    }

    private List<DisciplinaExtraida> extrairDisciplinas(String textoPdf, Map<String, MateriaCatalogo> catalogo) {
        Map<String, RegistroNotas> notasPorSigla = new HashMap<>();
        String[] linhas = textoPdf.split("\\R");
        String siglaAtual = null;

        for (String linha : linhas) {
            Matcher inicioDisciplina = LINHA_DISCIPLINA_PATTERN.matcher(linha);
            if (inicioDisciplina.matches()) {
                siglaAtual = inicioDisciplina.group(3).toUpperCase(Locale.ROOT);
                notasPorSigla.putIfAbsent(siglaAtual, new RegistroNotas(siglaAtual));
                LOGGER.info("[PdfUploadServlet] Disciplina detectada: " + siglaAtual);
            }

            if (siglaAtual != null) {
                Matcher notasMatcher = NOTA_PATTERN.matcher(linha);
                while (notasMatcher.find()) {
                    RegistroNotas registro = notasPorSigla.get(siglaAtual);
                    if (registro != null) {
                        String tipo = notasMatcher.group(1).toUpperCase(Locale.ROOT);
                        double valor = parseNota(notasMatcher.group(2));
                        registro.registrarNota(tipo, valor);
                        LOGGER.info("[PdfUploadServlet] Nota lida: sigla=" + siglaAtual
                                + ", tipo=AV" + tipo + ", valor=" + valor);
                    }
                }
            }
        }

        Map<String, DisciplinaExtraida> porSigla = new LinkedHashMap<>();
        for (RegistroNotas registro : notasPorSigla.values()) {
            Double notaFinal = registro.calcularNotaFinal();
            if (notaFinal == null) {
                LOGGER.info("[PdfUploadServlet] Ignorada sem nota final: " + registro.sigla);
                continue;
            }

            MateriaCatalogo materia = catalogo.get(registro.sigla);
            if (materia == null) {
                LOGGER.warning("[PdfUploadServlet] Sigla nao encontrada no catalogo: " + registro.sigla);
                continue;
            }

            DisciplinaExtraida nova = new DisciplinaExtraida(
                    materia.nome,
                    registro.sigla,
                    materia.cargaHoraria,
                    notaFinal
            );

            DisciplinaExtraida existente = porSigla.get(registro.sigla);
            if (existente == null || nova.getNota() > existente.getNota()) {
                porSigla.put(registro.sigla, nova);
                LOGGER.info("[PdfUploadServlet] Registro consolidado: " + registro.sigla
                        + ", notaFinal=" + nova.getNota() + ", carga=" + nova.getCargaHoraria());
            }
        }

        List<DisciplinaExtraida> resultado = new ArrayList<>(porSigla.values());
        resultado.sort(Comparator.comparing(DisciplinaExtraida::getSigla));
        LOGGER.info("[PdfUploadServlet] Total apos consolidacao por sigla: " + resultado.size());
        return resultado;
    }

    private double parseNota(String textoNota) {
        String normalizado = textoNota.replace(",", ".").trim();
        return Double.parseDouble(normalizado);
    }

    private Map<String, MateriaCatalogo> carregarCatalogoMaterias() {
        Map<String, MateriaCatalogo> catalogo = new HashMap<>();
        try (InputStream inputStream = getClass().getClassLoader().getResourceAsStream("materias_faeterj_ads.csv")) {
            if (inputStream == null) {
                LOGGER.severe("[PdfUploadServlet] ERRO: materias_faeterj_ads.csv nao encontrado no classpath.");
                return catalogo;
            }

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                String linha;
                boolean primeiraLinha = true;
                while ((linha = reader.readLine()) != null) {
                    if (primeiraLinha) {
                        primeiraLinha = false;
                        continue;
                    }
                    String[] colunas = linha.split(",", -1);
                    if (colunas.length < 3) {
                        continue;
                    }
                    String nome = colunas[0].trim();
                    String sigla = colunas[1].trim().toUpperCase(Locale.ROOT);
                    int cargaHoraria = Integer.parseInt(colunas[2].trim());
                    catalogo.put(sigla, new MateriaCatalogo(sigla, nome, cargaHoraria));
                }
            }
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "[PdfUploadServlet] Erro ao carregar catalogo de materias.", ex);
            return new HashMap<>();
        }
        return catalogo;
    }

    private String normalizar(String texto) {
        String semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return semAcento.toLowerCase(Locale.ROOT);
    }

    private static class MateriaCatalogo {
        private final String sigla;
        private final String nome;
        private final int cargaHoraria;

        private MateriaCatalogo(String sigla, String nome, int cargaHoraria) {
            this.sigla = sigla;
            this.nome = nome;
            this.cargaHoraria = cargaHoraria;
        }
    }

    private static class RegistroNotas {
        private final String sigla;
        private Double av1;
        private Double av2;
        private Double avf;

        private RegistroNotas(String sigla) {
            this.sigla = sigla;
        }

        private void registrarNota(String tipo, double valor) {
            switch (tipo) {
                case "1":
                    av1 = valor;
                    break;
                case "2":
                    av2 = valor;
                    break;
                case "F":
                    avf = valor;
                    break;
                default:
                    break;
            }
        }

        private Double calcularNotaFinal() {
            if (av2 == null && avf == null) {
                return null;
            }
            if (avf != null) {
                return avf;
            }
            if (av1 != null && av2 != null) {
                return (av1 + av2) / 2.0;
            }
            return av2;
        }
    }
}
