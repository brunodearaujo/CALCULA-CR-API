<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.List" %>
<%@ page import="java.util.Map" %>
<%@ page import="br.edu.calculacr.model.DisciplinaExtraida" %>
<!doctype html>
<html lang="pt-BR">
<head>
    <meta charset="UTF-8"/>
    <meta name="viewport" content="width=device-width, initial-scale=1.0"/>
    <title>Calculadora de CR</title>
    <link href="${pageContext.request.contextPath}/assets/css/style.css" rel="stylesheet"/>
    <script src="${pageContext.request.contextPath}/assets/js/app.js" defer></script>
</head>
<body>
<%
    List<DisciplinaExtraida> disciplinasExtraidas =
            (List<DisciplinaExtraida>) request.getAttribute("disciplinasExtraidas");
    Map<Integer, String> resultadoCrSemestres =
            (Map<Integer, String>) request.getAttribute("resultadoCrSemestres");
%>
<div class="topo">
    <h1>Calculadora de CR</h1>
    <p>Informe suas disciplinas manualmente ou envie um PDF do historico.</p>
</div>

<div class="card">
    <h2>Leitura por PDF (estrutura inicial)</h2>
    <form action="${pageContext.request.contextPath}/cr/upload-pdf" method="post" enctype="multipart/form-data">
        <div class="upload-container">
            <input type="file" id="pdfInput" name="historicoPdf" accept="application/pdf" hidden/>
            <div class="drop-area" id="drop-area">
                <p>Arraste seu historico em PDF aqui</p>
                <p>ou</p>
                <button type="button" id="btnSelecionarPdf">Selecionar PDF</button>
                <button type="submit">Enviar PDF</button>
            </div>
        </div>
    </form>
</div>

<% if (request.getAttribute("resultadoCrTotal") != null || request.getAttribute("resultadoCr") != null) { %>
<div class="resultado" id="resultado-cr">
    <h2>CR calculado</h2>
    <p>
        <strong>Total: <%= request.getAttribute("resultadoCrTotal") != null
                ? request.getAttribute("resultadoCrTotal")
                : request.getAttribute("resultadoCr") %></strong>
    </p>
    <% if (resultadoCrSemestres != null && !resultadoCrSemestres.isEmpty()) { %>
    <div class="resultado-semestres">
        <% for (Map.Entry<Integer, String> entry : resultadoCrSemestres.entrySet()) { %>
        <span><strong><%= entry.getKey() %>o semestre:</strong> <%= entry.getValue() %></span>
        <% } %>
    </div>
    <% } %>
</div>
<% } %>

<div class="card">
    <h2>Calculo manual</h2>
    <form action="${pageContext.request.contextPath}/cr/calcular" method="post">
        <table id="tabela">
            <thead>
            <tr>
                <th>Sigla</th>
                <th>Nota</th>
                <th>Carga Horaria</th>
                <th></th>
            </tr>
            </thead>
            <tbody>
            <% if (disciplinasExtraidas != null && !disciplinasExtraidas.isEmpty()) { %>
                <% for (DisciplinaExtraida disciplina : disciplinasExtraidas) { %>
            <tr>
                <td>
                    <input type="text" name="disciplina" value="<%= disciplina.getSigla() %>" placeholder="Sigla"/>
                </td>
                <td>
                    <input type="number" name="nota" step="0.01" min="0" max="10"
                           value="<%= String.format(java.util.Locale.US, "%.2f", disciplina.getNota()) %>"
                           placeholder="Nota"/>
                </td>
                <td>
                    <input type="number" name="cargaHoraria" min="1" value="<%= disciplina.getCargaHoraria() %>"
                           placeholder="Horas"/>
                </td>
                <td><button type="button" onclick="removerLinha(this)">X</button></td>
            </tr>
                <% } %>
            <% } else { %>
            <tr>
                <td><input type="text" name="disciplina" placeholder="Sigla"/></td>
                <td><input type="number" name="nota" step="0.01" min="0" max="10" placeholder="Nota"/></td>
                <td><input type="number" name="cargaHoraria" min="1" placeholder="Horas"/></td>
                <td><button type="button" onclick="removerLinha(this)">X</button></td>
            </tr>
            <% } %>
            </tbody>
        </table>
        <div class="actions">
            <button type="button" onclick="adicionarLinha()">Adicionar Disciplina</button>
            <button type="button" onclick="limparDisciplinas()">Limpar Disciplinas</button>
            <button type="submit">Calcular CR</button>
        </div>
    </form>
</div>

<% if (request.getAttribute("erro") != null) { %>
<div class="feedback feedback-error"><%= request.getAttribute("erro") %></div>
<% } %>

<% if (request.getAttribute("mensagemPdf") != null) { %>
<div class="feedback feedback-ok"><%= request.getAttribute("mensagemPdf") %></div>
<% } %>
</body>
</html>
