# BNF-Interpreter

**BNF-Interpreter** is a **Java-based programming language interpreter** built using **Backus–Naur Form (BNF)** grammar and a recursive descent parser.  
It features a **graphical interface** that visualizes **tokens, grammar productions, and the Abstract Syntax Tree (AST)** in real time, allowing users to both run programs and explore their structure.

---

## 🚀 Features

- Grammar defined using **Backus–Naur Form (BNF)**  
- Recursive descent parser  
- Lexer with **token tracing**  
- AST generation and **visualization panel**  
- Runtime evaluator with variable environment  
- Arithmetic expressions with correct **operator precedence**  
- `let` bindings and `print` statements  
- Interactive **Swing-based GUI**  
- Supports **comments** and multiline statements
  <img width="1624" height="680" alt="image" src="https://github.com/user-attachments/assets/c01d5ade-874e-4425-b57c-c43227ab949f" />
<img width="1616" height="846" alt="image" src="https://github.com/user-attachments/assets/1eb67d93-34ea-4aea-b046-13aa0cf998a8" />

---

## 📝 Language Grammar

See [`docs/grammar.bnf`](docs/grammar.bnf) for the full grammar definition.  

Example of the grammar:

```bnf
Stmt    ::= "let" ID "=" Expr
         | "print" Expr
         | Expr

Expr    ::= Term Expr'
Expr'   ::= "+" Term Expr'
         | "-" Term Expr'
         | ε

Term    ::= Factor Term'
Term'   ::= "*" Factor Term'
         | "/" Factor Term'
         | ε

Factor  ::= NUM
         | ID
         | "(" Expr ")"



