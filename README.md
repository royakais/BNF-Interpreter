# BNF-Interpreter

BNF-Interpreter is a custom programming language interpreter built in Java using a **BNF-defined grammar** and a recursive descent parser.  
The project includes a graphical interface that visualizes tokens, grammar productions, and the Abstract Syntax Tree (AST) in real time.

## Features
- Grammar defined using Backus–Naur Form (BNF)
- Recursive descent parser
- Lexer with token tracing
- AST generation and visualization
- Runtime evaluator with variable environment
- Arithmetic expressions with precedence
- `let` bindings and `print` statements
- Interactive Swing-based GUI

## Language Grammar
See [`docs/grammar.bnf`](docs/grammar.bnf)

## Example Program
```txt
let x = 5 + 3 * 2
let y = (x + 1) * 2
print y
x + y * 2
