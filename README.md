# CALCULA-CR-API

Estrutura inicial do projeto da calculadora de CR usando JSP + Servlets.

## Stack base

- Java 17
- Maven (empacotamento WAR)
- Jakarta Servlet 6
- JSP
- PDFBox (dependencia pronta para leitura de PDF)

## Estrutura criada

- `src/main/java/br/edu/calculacr/controller`: servlets de calculo e upload de PDF
- `src/main/java/br/edu/calculacr/service`: regra de negocio para calculo do CR
- `src/main/java/br/edu/calculacr/model`: entidades base
- `src/main/webapp/index.jsp`: tela inicial JSP
- `src/main/webapp/assets`: CSS e JS do front
- `src/main/webapp/WEB-INF/web.xml`: mapeamento dos servlets

## Endpoints configurados

- `GET /` abre a pagina principal
- `POST /cr/calcular` calcula CR manualmente
- `POST /cr/upload-pdf` recebe PDF (placeholder para extracao automatica)

## Proximos passos sugeridos

1. Implementar extracao de disciplinas e notas no `PdfUploadServlet`.
2. Adicionar validacao de regra institucional (faixa de notas, reprovacoes etc.).
3. Criar testes unitarios para `CrCalculatorService`.
