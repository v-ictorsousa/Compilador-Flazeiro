# Compilador-Flazeiro (CP5)

Implementação do front-end do compilador Flazeiro em Java, desenvolvida para a disciplina de Construção de Compiladores na FACOM/UFU.

## Visão geral

O projeto reúne as etapas de análise e verificação estática do front-end:

- Scanner léxico e parser recursivo descendente LL(1)
- Tabela de símbolos e verificação semântica/de tipos (`Checker`)
- Visitantes sobre a AST (`ImpressoraArvore` e `Reimpressora`)
- Ponto de entrada em `Main`
- Suíte de testes automatizados em `VerificadorTest` (104 casos comparando `test/programas/` e `test/esperado/`)

## Estrutura do repositório

- `src/` — Código-fonte em Java (análise léxica, sintática, AST, visitantes, verificador e `Main`)
- `test/programas/` — Programas de entrada utilizados nos testes
- `test/esperado/` — Saídas esperadas para comparação automática
- `ast-design.md` — Documentação do desenho da AST
- `gramatica-first-follow.md` — Gramática e conjuntos FIRST/FOLLOW
- `log-uso-ia.md` — Registro de uso de IA no desenvolvimento
- `.gitignore` — Regras para ignorar artefatos de build e arquivos locais de IDE

## Como executar

1. Abra o projeto no IntelliJ IDEA (com JDK configurado).
2. Execute `VerificadorTest` para rodar os 104 casos de teste.
3. Para testar um arquivo específico via `Main`, informe o caminho do programa (por exemplo, `test/programas/dec01_int_double.txt`).

## Autores

Victor de Sousa Moura e Luiz Henrique — Ciência da Computação (UFU) — GitHub: `v-ictorsousa`
