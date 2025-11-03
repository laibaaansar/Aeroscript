# AeroScript – Drone Control Language

**Course:** IN2031 – Designing Reliable Distributed Systems
**Institution:** University of Oslo
**Semester:** Autumn 2025

## Overview

AeroScript is a domain-specific programming language (DSL) designed for controlling autonomous drones.
The language supports modular behavior, actions, and event-driven reactions through a custom syntax.
The project was developed incrementally over four mandatory assignments, each building upon the previous to create a fully functional interpreted language with a static type system.

## Project Development

- **Oblig 1:** Defined the core language structure and grammar using ANTLR, including tokens and parsing rules.
- **Oblig 2:** Implemented the Abstract Syntax Tree (AST) and constructed the internal data representation for parsed programs.
- **Oblig 3:** Developed the interpreter, allowing AeroScript programs to be executed according to their defined modes, actions, and reactions.
- **Oblig 4:** Implemented a static type-checking system ensuring that expressions and statements conform to AeroScript’s typing rules before execution.

## Technical Implementation

The AeroScript project is implemented in **Java** and uses the following technologies:

- **ANTLR 4** for grammar parsing and AST generation.
- **Gradle** as the build and dependency management tool.
- **JUnit 5** for automated testing.

## Execution

To compile and run an AeroScript program:

```bash
./gradlew build
java -jar aeroscript.jar <path-to-file.aero>

```

Type checking is automatically performed prior to interpretation. If a program violates any typing rule, execution is halted, and an appropriate error message is displayed.

## Testing

All core functionalities are tested using JUnit. Tests include both valid and invalid AeroScript programs to ensure correctness of parsing, interpretation, and type checking.
To execute tests:

```bash
./gradlew test

```

## Author

Developed by Laiba Ambreen Ansar, Insaaf Mahmuud
Department of Informatics, University of Oslo
Course: IN2031 – Designing Reliable Distributed Systems

---
