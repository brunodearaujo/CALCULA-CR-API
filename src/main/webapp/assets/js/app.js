const STORAGE_KEY_DISCIPLINAS = "calculaCr.disciplinas";

function escaparHtml(valor) {
    return String(valor)
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll("\"", "&quot;")
        .replaceAll("'", "&#39;");
}

function criarLinhaDisciplina(dados = {}) {
    const disciplina = escaparHtml(dados.disciplina || "");
    const nota = escaparHtml(dados.nota || "");
    const cargaHoraria = escaparHtml(dados.cargaHoraria || "");
    return `
      <td><input type="text" name="disciplina" placeholder="Sigla" value="${disciplina}"></td>
      <td><input type="number" name="nota" step="0.01" min="0" max="10" placeholder="Nota" value="${nota}"></td>
      <td><input type="number" name="cargaHoraria" min="1" placeholder="Horas" value="${cargaHoraria}"></td>
      <td><button type="button" onclick="removerLinha(this)">X</button></td>
    `;
}

function obterTabelaCorpo() {
    const tabela = document.getElementById("tabela");
    if (!tabela) {
        return null;
    }
    return tabela.getElementsByTagName("tbody")[0];
}

function lerDisciplinasDaTabela() {
    const tbody = obterTabelaCorpo();
    if (!tbody) {
        return [];
    }
    const linhas = Array.from(tbody.querySelectorAll("tr"));
    const disciplinas = linhas.map((linha) => {
        const disciplina = linha.querySelector('input[name="disciplina"]')?.value?.trim() || "";
        const nota = linha.querySelector('input[name="nota"]')?.value?.trim() || "";
        const cargaHoraria = linha.querySelector('input[name="cargaHoraria"]')?.value?.trim() || "";
        return { disciplina, nota, cargaHoraria };
    });

    return disciplinas.filter((d) => d.disciplina || d.nota || d.cargaHoraria);
}

function salvarDisciplinasNoStorage() {
    const disciplinas = lerDisciplinasDaTabela();
    if (!disciplinas.length) {
        localStorage.removeItem(STORAGE_KEY_DISCIPLINAS);
        return;
    }
    localStorage.setItem(STORAGE_KEY_DISCIPLINAS, JSON.stringify(disciplinas));
}

function carregarDisciplinasDoStorage() {
    const raw = localStorage.getItem(STORAGE_KEY_DISCIPLINAS);
    if (!raw) {
        return [];
    }
    try {
        const dados = JSON.parse(raw);
        if (!Array.isArray(dados)) {
            return [];
        }
        return dados.filter((d) => d && (d.disciplina || d.nota || d.cargaHoraria));
    } catch (e) {
        return [];
    }
}

function renderizarDisciplinasNaTabela(lista) {
    const tbody = obterTabelaCorpo();
    if (!tbody) {
        return;
    }
    tbody.innerHTML = "";
    if (!lista.length) {
        const linha = tbody.insertRow();
        linha.innerHTML = criarLinhaDisciplina();
        return;
    }
    lista.forEach((disciplina) => {
        const linha = tbody.insertRow();
        linha.innerHTML = criarLinhaDisciplina(disciplina);
    });
}

function mesclarDisciplinas(listaA, listaB) {
    const mapa = new Map();
    [...listaA, ...listaB].forEach((item) => {
        const chave = `${item.disciplina}|${item.nota}|${item.cargaHoraria}`;
        if (!mapa.has(chave)) {
            mapa.set(chave, item);
        }
    });
    return Array.from(mapa.values());
}

function inicializarPersistenciaDisciplinas() {
    const tbody = obterTabelaCorpo();
    if (!tbody) {
        return;
    }

    const disciplinasAtuais = lerDisciplinasDaTabela();
    const disciplinasSalvas = carregarDisciplinasDoStorage();

    if (!disciplinasAtuais.length && disciplinasSalvas.length) {
        renderizarDisciplinasNaTabela(disciplinasSalvas);
    } else if (disciplinasAtuais.length && disciplinasSalvas.length) {
        const combinadas = mesclarDisciplinas(disciplinasSalvas, disciplinasAtuais);
        renderizarDisciplinasNaTabela(combinadas);
    }

    salvarDisciplinasNoStorage();

    tbody.addEventListener("input", (e) => {
        if (e.target && e.target.matches("input")) {
            salvarDisciplinasNoStorage();
        }
    });
}

function adicionarLinha() {
    const tabela = obterTabelaCorpo();
    if (!tabela) {
        return;
    }
    const novaLinha = tabela.insertRow();
    novaLinha.innerHTML = criarLinhaDisciplina();
    salvarDisciplinasNoStorage();
}

function removerLinha(botao) {
    const linha = botao.parentNode.parentNode;
    linha.remove();
    salvarDisciplinasNoStorage();
}

function limparDisciplinas() {
    renderizarDisciplinasNaTabela([]);
    localStorage.removeItem(STORAGE_KEY_DISCIPLINAS);
    const resultado = document.getElementById("resultado-cr");
    if (resultado) {
        resultado.style.display = "none";
    }
}

const dropArea = document.getElementById("drop-area");
const input = document.getElementById("pdfInput");
const botaoSelecionar = document.getElementById("btnSelecionarPdf");

function formatarTamanhoArquivo(bytes) {
    if (bytes < 1024) {
        return `${bytes} B`;
    }
    if (bytes < 1024 * 1024) {
        return `${(bytes / 1024).toFixed(1)} KB`;
    }
    return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

function renderizarArquivoSelecionado(file) {
    if (!dropArea) {
        return;
    }
    const tamanhoFormatado = formatarTamanhoArquivo(file.size);
    dropArea.innerHTML = `
      <div class="file-summary">
        <p><strong>Arquivo:</strong> ${file.name}</p>
        <p><strong>Peso:</strong> ${tamanhoFormatado}</p>
      </div>
      <div class="file-actions">
        <button type="button" id="btnTrocarPdf">Trocar arquivo</button>
        <button type="submit">Enviar PDF</button>
      </div>
    `;
}

if (dropArea) {
    dropArea.addEventListener("click", (e) => {
        if (!input) {
            return;
        }
        if (e.target && (e.target.id === "btnSelecionarPdf" || e.target.id === "btnTrocarPdf")) {
            input.click();
        }
    });

    if (botaoSelecionar && input) {
        botaoSelecionar.addEventListener("click", () => input.click());
    }

    dropArea.addEventListener("dragover", (e) => {
        e.preventDefault();
        dropArea.classList.add("dragover");
    });

    dropArea.addEventListener("dragleave", () => {
        dropArea.classList.remove("dragover");
    });

    dropArea.addEventListener("drop", (e) => {
        e.preventDefault();
        dropArea.classList.remove("dragover");
        const file = e.dataTransfer.files[0];
        if (input && file) {
            const dataTransfer = new DataTransfer();
            dataTransfer.items.add(file);
            input.files = dataTransfer.files;
            renderizarArquivoSelecionado(file);
        }
    });
}

if (input) {
    input.addEventListener("change", () => {
        const file = input.files && input.files[0];
        if (file) {
            renderizarArquivoSelecionado(file);
        }
    });
}

window.addEventListener("DOMContentLoaded", () => {
    inicializarPersistenciaDisciplinas();

    const formularios = document.querySelectorAll("form");
    formularios.forEach((form) => {
        form.addEventListener("submit", () => {
            salvarDisciplinasNoStorage();
        });
    });
});
