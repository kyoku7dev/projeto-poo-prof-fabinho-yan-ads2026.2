# RunPass — Inscrições e pré-acesso em corridas

Projeto acadêmico de Programação Orientada a Objetos — ADS 2026.2 (Prof. Fabinho).

Sistema local de inscrição em corridas com dois perfis de acesso: **corredor** (visualiza provas, monta lista de desejadas, reserva pré-acesso e confirma inscrição) e **organizador** (publica e edita corridas, acompanha ocupação, consulta inscritos e cancela vagas).

## O que o sistema faz

### Área do corredor
- Login e cadastro com e-mail e senha.
- Catálogo de corridas com busca, filtros por categoria, modalidade, status e distância.
- Lista de desejadas com prioridade (alta, média, baixa) e observações pessoais.
- Reserva de pré-acesso com prazo de 3 dias ou inscrição direta com vaga confirmada.
- Lista de espera automática quando a prova está lotada.
- Confirmação da pré-reserva com cobrança na forma de pagamento escolhida.
- Cancelamento devolvendo a vaga ao sistema.
- Perfil com telefone, cidade, clube, tamanho de camiseta e troca de senha.
- Configuração de e-mail principal, e-mail de notificações e preferências de aviso.
- Cadastro de PIX, cartão de crédito e boleto, com forma principal.
- Histórico de e-mails disparados pelo sistema.

### Área do organizador
- Painel com provas publicadas, vagas reservadas, receita potencial e ocupação média.
- Cadastro e edição de corridas com vagas, taxa, datas, período de pré-acesso e modalidade.
- Exclusão de corridas.
- Consulta de inscritos por prova com status de inscrição e pagamento.
- Cancelamento de inscrições em nome do participante.
- Acesso restrito validado no backend para todas as operações de administração.

## Contas de demonstração

| Perfil | E-mail | Senha |
| --- | --- | --- |
| Organizador | `admin@runpass.com.br` | `admin123` |
| Corredor | `yan@runpass.com.br` | `123456` |
| Corredor | `fabinho@runpass.com.br` | `123456` |

O cadastro público cria apenas contas de corredor. O perfil de organizador é definido no banco de dados.

## Arquitetura

- **Backend Spring Boot:** Spring MVC atende as requisições HTTP, e JDBC mantém a persistência no MySQL.
- **Organização em camadas:** `model`, `exception`, `dao`, `service`, `http`, `config` e `util`.
- **POO aplicada:** abstração (`EntidadeBase`, `Competicao`), interface (`Reservavel`), herança e polimorfismo (`CompeticaoPresencial` e `CompeticaoOnline`), encapsulamento, enums de domínio e exceções personalizadas.
- **Regras de negócio:** validações, controle de vagas, lista de espera, permissões de organizador e geração de códigos de reserva.
- **Persistência:** MySQL 8 com transações, `SELECT ... FOR UPDATE` e `ON DELETE CASCADE`.
- **Frontend:** HTML, CSS e JavaScript servidos pelo próprio servidor Java, com visual editorial inspirado em pôsteres de corrida.

## Banco de dados

O script `database/schema.sql` cria o banco `runpass` com as tabelas:

- `usuarios`
- `metodos_pagamento`
- `competicoes`
- `lista_desejos`
- `inscricoes`
- `logs_email`

O script também insere três contas, formas de pagamento, seis corridas, desejos, inscrições e um e-mail de exemplo.

## Como executar

### Opção rápida no Windows

1. Confirme que o MySQL está em execução e que o banco `runpass` foi criado com `database/schema.sql`.
2. Tenha o JDK 21 instalado e acesso à internet na primeira execução. O Maven Wrapper baixa o Maven automaticamente.
3. Dê duplo clique em `run.bat`. O script compila o projeto com o Maven Wrapper, abre o navegador e inicia o Spring Boot em `http://localhost:8080`.

Se o MySQL usa senha no root, ajuste `config/database.properties` antes de executar o projeto.

### Passo a passo manual

1. Abra o MySQL Workbench e conecte em `127.0.0.1:3306`.
2. Execute `database/schema.sql` por completo. Isso recria o banco `runpass` com os dados iniciais.
3. Se o seu MySQL usar outra porta, usuário ou senha, ajuste `config/database.properties`.
4. Compile com `compile.bat` e inicie com `run.bat`, ou execute os comandos equivalentes:

```bat
mvnw.cmd -DskipTests package
  java -jar target\runpass-1.0.0-exec.jar
```

5. Acesse `http://localhost:8080`. A porta pode ser alterada em `config/database.properties`.

## Configuração

`config/database.properties`:

```properties
db.host=localhost
db.port=3306
db.name=runpass
db.user=root
db.password=
server.port=8080
```

Também é possível usar as variáveis de ambiente `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` e `SERVER_PORT`.

## E-mails pelo Gmail

As confirmações usam Gmail SMTP. Gere uma senha de app na conta Google e configure estas variáveis de ambiente antes de iniciar o `run.bat`:

```powershell
$env:GMAIL_SMTP_USERNAME = "seu-email@gmail.com"
$env:GMAIL_SMTP_APP_PASSWORD = "sua-senha-de-app"
.\run.bat
```

O host `smtp.gmail.com` e a porta `587` já estão configurados como padrão. O histórico em `logs_email` só é salvo depois que o Gmail aceita o envio. Cada mensagem monta os dados a partir da inscrição correspondente: código, nome e distância da corrida, data, local ou plataforma, cidade, taxa e método/status de pagamento.

## Requisitos

- JDK 21
- Maven Wrapper (incluído no projeto)
- MySQL Server 8.4
- Driver JDBC do MySQL gerenciado pelo Maven
- MySQL Workbench para inspecionar o banco

## Observações do projeto

- O sistema roda apenas localmente, sem deploy.
- As senhas são armazenadas em texto simples por se tratar de um trabalho acadêmico local. Em produção seria usado hash com salt.
- O código-fonte foi escrito sem comentários, conforme combinado para a entrega da faculdade.
- Repositório: https://github.com/kyoku7dev/projeto-poo-prof-fabinho-yan-ads2026.2
- Utilização do Open Code para commits automáticos!
