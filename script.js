function adicionarLinha() {
  let tabela = document
    .getElementById("tabela")
    .getElementsByTagName("tbody")[0];

  let novaLinha = tabela.insertRow();

  novaLinha.innerHTML = `
    <td><input type="text" placeholder="Disciplina"></td>
    <td><input type="number" step="0.1" placeholder="Nota"></td>
    <td><input type="number" placeholder="Horas"></td>
    <td><button onclick="removerLinha(this)">X</button></td>
  `;
}

function removerLinha(botao) {
  let linha = botao.parentNode.parentNode;
  linha.remove();
}

function calcular() {
  let linhas = document.querySelectorAll("#tabela tbody tr");

  let soma = 0;
  let totalHoras = 0;

  linhas.forEach((linha) => {
    let nota = parseFloat(linha.cells[1].children[0].value);
    let horas = parseFloat(linha.cells[2].children[0].value);

    if (!isNaN(nota) && !isNaN(horas)) {
      soma += nota * horas;
      totalHoras += horas;
    }
  });

  let cr = totalHoras > 0 ? (soma / totalHoras).toFixed(2) : null;

  if (cr) {
    localStorage.setItem("cr", cr);
    location.reload();
  } else {
    alert("Preencha os dados corretamente");
  }
}

window.onload = function () {
  let cr = localStorage.getItem("cr");

  if (cr) {
    document.body.innerHTML = `
      <div style="text-align:center; margin-top:150px; font-family: Arial;">
        <h1 style="color:#3b5b86;">Seu CR é:</h1>
        <h2 style="font-size:50px; color:#1e3a8a;">${cr}</h2>
        <button onclick="voltar()">Calcular novamente</button>
      </div>
    `;
  }
};

function voltar() {
  localStorage.removeItem("cr");
  location.reload();
}

let dropArea = document.getElementById("drop-area");
let input = document.getElementById("pdfInput");

if (dropArea) {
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

    let file = e.dataTransfer.files[0];
    processarPDF(file);
  });
}

if (input) {
  input.addEventListener("change", () => {
    processarPDF(input.files[0]);
  });
}

function processarPDF(file) {
  if (!file || file.type !== "application/pdf") {
    alert("Envie um PDF válido");
    return;
  }

  alert("PDF recebido: " + file.name);
}
