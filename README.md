# Analisador Léxico — Compiladores (SENAI-Fatesg 5º Período)

## Integrantes do Grupo

- Christian Amsberg
- Lucas Valadares


## Como Executar

### Opção 1 — JAR executável (mais fácil)
```bash
java -jar AnalisadorLexico.jar
```

### Opção 2 — Compilar do zero (no IntelliJ ou terminal)
```bash
# Compilar
javac -d out src/lexer/*.java

# Executar
java -cp out lexer.LexerGUI
```

### Opção 3 — IntelliJ IDEA
1. Abra a pasta `src/` como projeto
2. Configure o SDK (Java 11+)
3. Execute `LexerGUI.java` (contém o `main`)

---

## Estrutura do Projeto

```
src/lexer/
  ├── TokenType.java   — Enum com todos os tipos de tokens
  ├── Token.java       — Classe que representa um token
  ├── Lexer.java       — O analisador léxico (motor)
  └── LexerGUI.java    — Interface gráfica Swing
```

---

## Conceitos do PDF implementados

| Conceito (PDF)                        | Implementação                          |
|---------------------------------------|----------------------------------------|
| "Lê da esquerda para a direita"       | `Lexer.tokenize()` percorre `pos++`    |
| "Agrupa em tokens"                    | Cada método `read*()` retorna um Token |
| "Identificador, Inteiro, Relação"     | `TokenType.IDENTIFIER/INTEGER/RELATIONAL_OP` |
| "!epa não é lexema válido em C"       | Caracteres inválidos → `TokenType.ERROR` |
| "Expressões Regulares para lexemas"   | Regras ER embutidas em cada `read*()`  |
| "Relação entre lexemas = Sintático"   | Lexer só identifica tokens; não valida estrutura |
| "Detecta e reporta erros léxicos"     | `errors` list + painel vermelho na GUI |

---

## Tipos de Tokens Reconhecidos

| Tipo              | Exemplo               | Expressão Regular          |
|-------------------|-----------------------|----------------------------|
| Palavra Reservada | `if`, `int`, `while`  | lista fixa de keywords     |
| Identificador     | `x1`, `nome`          | `[a-zA-Z_][a-zA-Z0-9_]*`  |
| Inteiro           | `23`, `100`           | `[0-9]+`                   |
| Real              | `3.14`                | `[0-9]+\.[0-9]+`           |
| Operador Relacional | `>=`, `==`, `!=`    | `(>=\|<=\|==\|!=\|<\|>)`  |
| Atribuição        | `=`                   | `=`                        |
| Operador Aritmético | `+`, `-`, `*`, `/`  | `[+\-*/]`                  |
| Delimitador       | `;`, `(`, `{`         | `[();,{}\[\]]`             |
| String            | `"hello"`             | `"[^"]*"`                  |
| Comentário        | `// ...`, `/* ... */` | —                          |
| **ERRO Léxico**   | `!epa`                | qualquer coisa inválida    |
