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

<img width="1629" height="661" alt="image" src="https://github.com/user-attachments/assets/245453f6-4a8d-4dbd-b4b4-a5c328c1a0f6" />
<img width="1622" height="864" alt="image" src="https://github.com/user-attachments/assets/de916df5-9bef-4209-8686-7363727f0552" />
<img width="1615" height="752" alt="image" src="https://github.com/user-attachments/assets/b660a391-930a-4429-9ce4-4eee62b889db" />
<img width="1620" height="772" alt="image" src="https://github.com/user-attachments/assets/ff3ff10f-8efa-4a1c-b51c-b6c0edebe0b3" />
