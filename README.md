# ArenaPass — Sistema de Inscrição e Pré-Acesso em Competições

Projeto acadêmico de Programação Orientada a Objetos (POO) — ADS 2026.2 (Prof. Fabinho).

## Arquitetura

- **Backend (100% Java puro):** `com.sun.net.httpserver.HttpServer` + JDBC (`mysql-connector-java-5.1.49.jar`), estruturado em camadas (`model`, `exception`, `dao`, `service`, `http`, `config`, `util`).
- **Conceitos de POO aplicados:** abstração (`EntidadeBase`, `Competicao`), interfaces (`Reservavel`), herança e polimorfismo (`CompeticaoPresencial` e `CompeticaoOnline`), encapsulamento, enums de domínio e exceções personalizadas.
- **Banco de Dados:** MySQL local via script `database/schema.sql`.
- **Frontend:** HTML, CSS e JavaScript dinâmico servido diretamente pelo servidor Java em `http://localhost:8080`.

## Como executar localmente

1. **Banco de dados (MySQL Workbench):**
   - Abra o **MySQL Workbench** conectado ao seu servidor MySQL local.
   - Abra e execute o arquivo `database/schema.sql` para criar o banco `sistema_competicoes`, as tabelas e os dados iniciais.
   - Se o seu MySQL usar senha ou porta diferente de `3306`, edite `config/database.properties`.

2. **Compilar e rodar o sistema:**
   - Execute `run.bat` (ou execute `compile.bat` e depois `java -cp "out;lib\mysql-connector-java-5.1.49.jar" com.competicoes.Main`).
   - Acesse `http://localhost:8080` no navegador.
