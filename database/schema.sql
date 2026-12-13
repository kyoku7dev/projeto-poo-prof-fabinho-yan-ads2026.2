DROP DATABASE IF EXISTS runpass;

CREATE DATABASE runpass
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE runpass;

CREATE TABLE usuarios (
  id INT AUTO_INCREMENT PRIMARY KEY,
  nome VARCHAR(120) NOT NULL,
  email VARCHAR(190) NOT NULL UNIQUE,
  senha VARCHAR(120) NOT NULL,
  papel ENUM('USUARIO', 'ADMINISTRADOR') NOT NULL DEFAULT 'USUARIO',
  telefone VARCHAR(40) NOT NULL DEFAULT '',
  cidade VARCHAR(100) NOT NULL DEFAULT '',
  clube_assessoria VARCHAR(120) NOT NULL DEFAULT '',
  tamanho_camiseta ENUM('PP', 'P', 'M', 'G', 'GG', 'XG') NOT NULL DEFAULT 'M',
  email_notificacoes VARCHAR(190) NOT NULL DEFAULT '',
  notif_pre_acesso TINYINT(1) NOT NULL DEFAULT 1,
  notif_confirmacao TINYINT(1) NOT NULL DEFAULT 1,
  notif_lembrete TINYINT(1) NOT NULL DEFAULT 1,
  criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE metodos_pagamento (
  id INT AUTO_INCREMENT PRIMARY KEY,
  usuario_id INT NOT NULL,
  tipo ENUM('PIX', 'CARTAO_CREDITO', 'BOLETO') NOT NULL,
  apelido VARCHAR(80) NOT NULL,
  titular VARCHAR(120) NOT NULL DEFAULT '',
  ultimos_digitos VARCHAR(8) NOT NULL DEFAULT '',
  bandeira VARCHAR(40) NOT NULL DEFAULT '',
  chave_pix VARCHAR(150) NOT NULL DEFAULT '',
  principal TINYINT(1) NOT NULL DEFAULT 0,
  criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_pagamento_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE competicoes (
  id INT AUTO_INCREMENT PRIMARY KEY,
  titulo VARCHAR(150) NOT NULL,
  distancia VARCHAR(40) NOT NULL,
  categoria VARCHAR(60) NOT NULL,
  tipo_modalidade ENUM('PRESENCIAL', 'ONLINE') NOT NULL,
  descricao TEXT NOT NULL,
  local_ou_plataforma VARCHAR(160) NOT NULL,
  detalhe_acesso VARCHAR(160) NOT NULL,
  cidade VARCHAR(100) NOT NULL DEFAULT '',
  data_evento DATETIME NOT NULL,
  inicio_pre_acesso DATETIME NOT NULL,
  fim_pre_acesso DATETIME NOT NULL,
  vagas_totais INT NOT NULL,
  vagas_reservadas INT NOT NULL DEFAULT 0,
  taxa_inscricao DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
  status ENUM('PRE_ACESSO', 'INSCRICOES_ABERTAS', 'LOTADA', 'ENCERRADA') NOT NULL DEFAULT 'PRE_ACESSO',
  organizador VARCHAR(120) NOT NULL,
  criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE lista_desejos (
  id INT AUTO_INCREMENT PRIMARY KEY,
  usuario_id INT NOT NULL,
  competicao_id INT NOT NULL,
  prioridade ENUM('ALTA', 'MEDIA', 'BAIXA') NOT NULL DEFAULT 'MEDIA',
  observacao VARCHAR(255) NOT NULL DEFAULT '',
  criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_desejo_usuario_comp (usuario_id, competicao_id),
  CONSTRAINT fk_desejo_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id) ON DELETE CASCADE,
  CONSTRAINT fk_desejo_competicao FOREIGN KEY (competicao_id) REFERENCES competicoes(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE inscricoes (
  id INT AUTO_INCREMENT PRIMARY KEY,
  usuario_id INT NOT NULL,
  competicao_id INT NOT NULL,
  tipo_reserva ENUM('PRE_ACESSO', 'DIRETA') NOT NULL,
  status ENUM('PRE_RESERVADA', 'CONFIRMADA', 'LISTA_ESPERA', 'CANCELADA') NOT NULL,
  codigo_reserva VARCHAR(40) NOT NULL UNIQUE,
  metodo_pagamento VARCHAR(120) NOT NULL DEFAULT 'A definir',
  status_pagamento ENUM('PENDENTE', 'PAGO', 'ISENTO') NOT NULL DEFAULT 'PENDENTE',
  observacao VARCHAR(255) NOT NULL DEFAULT '',
  expira_em DATETIME NULL,
  criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_inscricao_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id) ON DELETE CASCADE,
  CONSTRAINT fk_inscricao_competicao FOREIGN KEY (competicao_id) REFERENCES competicoes(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE logs_email (
  id INT AUTO_INCREMENT PRIMARY KEY,
  usuario_id INT NOT NULL,
  destinatario VARCHAR(190) NOT NULL,
  assunto VARCHAR(190) NOT NULL,
  mensagem TEXT NOT NULL,
  enviado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_email_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO usuarios (nome, email, senha, papel, telefone, cidade, clube_assessoria, tamanho_camiseta, email_notificacoes)
VALUES
  ('Administrador RunPass', 'admin@runpass.com.br', 'admin123', 'ADMINISTRADOR', '(11) 99999-0001', 'São Paulo - SP', 'Organização RunPass', 'G', 'admin@runpass.com.br'),
  ('Yan Corredor', 'yan@runpass.com.br', '123456', 'USUARIO', '(11) 98888-2026', 'São Paulo - SP', 'ADS Runners 2026.2', 'M', 'yan@runpass.com.br'),
  ('Marina Costa', 'marina@runpass.com.br', '123456', 'USUARIO', '(21) 97777-4321', 'Rio de Janeiro - RJ', 'Orla Pace Club', 'P', 'marina@runpass.com.br');

INSERT INTO metodos_pagamento (usuario_id, tipo, apelido, titular, ultimos_digitos, bandeira, chave_pix, principal)
VALUES
  (2, 'PIX', 'PIX Nubank Yan', 'Yan Corredor', '', '', 'yan@runpass.com.br', 1),
  (2, 'CARTAO_CREDITO', 'Visa Final 4821', 'YAN CORREDOR', '4821', 'Visa', '', 0),
  (3, 'CARTAO_CREDITO', 'Mastercard Final 9012', 'MARINA COSTA', '9012', 'Mastercard', '', 1);

INSERT INTO competicoes (
  titulo, distancia, categoria, tipo_modalidade, descricao, local_ou_plataforma, detalhe_acesso, cidade,
  data_evento, inicio_pre_acesso, fim_pre_acesso, vagas_totais, vagas_reservadas, taxa_inscricao, status, organizador
)
VALUES
  (
    'Meia Maratona Paulista 21K', '21K', 'RUA', 'PRESENCIAL',
    'Percurso rápido com largada no Pacaembu, hidratação a cada 3 km, medalha finisher e chip de cronometragem oficial.',
    'Praça Charles Miller - Pacaembu', 'Retirada de kit no Pavilhão Oeste', 'São Paulo - SP',
    '2027-02-14 06:30:00', '2026-12-10 08:00:00', '2026-12-28 23:59:00', 120, 48, 129.90, 'PRE_ACESSO', 'RunPass Eventos'
  ),
  (
    'Night Run Parque Ibirapuera 10K', '10K', 'NOTURNA', 'PRESENCIAL',
    'Corrida noturna com iluminação cênica, kit neon exclusivo, guarda-volumes e arena pós-prova com música.',
    'Parque Ibirapuera - Portão 10', 'Concentração a partir das 18h30', 'São Paulo - SP',
    '2027-01-23 20:00:00', '2026-12-12 08:00:00', '2026-12-30 23:59:00', 80, 31, 95.00, 'PRE_ACESSO', 'SP Night Sports'
  ),
  (
    'Trail Run Serra do Mar 15K', '15K', 'TRAIL', 'PRESENCIAL',
    'Trilha técnica em mata atlântica com altimetria acumulada de 640m e pontos de apoio completos.',
    'Parque Estadual Serra do Mar', 'Núcleo Caminhos do Mar - Km 42', 'São Bernardo - SP',
    '2027-03-07 07:00:00', '2026-12-01 09:00:00', '2026-12-12 23:59:00', 50, 29, 145.00, 'INSCRICOES_ABERTAS', 'Montanha Viva Brasil'
  ),
  (
    'Circuito Praias Cariocas 5K', '5K', 'RUA', 'PRESENCIAL',
    'Prova plana à beira-mar ideal para recorde pessoal e iniciantes na corrida de rua.',
    'Aterro do Flamengo - Monumento', 'Largada em ondas por pace', 'Rio de Janeiro - RJ',
    '2027-01-31 07:00:00', '2026-12-02 08:00:00', '2026-12-10 23:59:00', 100, 62, 79.90, 'INSCRICOES_ABERTAS', 'Rio Pace Produções'
  ),
  (
    'Desafio Universitário 5K Campus', '5K', 'UNIVERSITARIA', 'PRESENCIAL',
    'Etapa gratuita de integração acadêmica com classificação por curso e premiação para equipes.',
    'Campus Central - Pista Atlética', 'Apresentar documento estudantil', 'São Paulo - SP',
    '2027-01-17 08:00:00', '2026-12-05 08:00:00', '2026-12-12 22:00:00', 40, 40, 0.00, 'LOTADA', 'Atlética ADS 2026.2'
  ),
  (
    'Desafio Virtual RunPass 10K Brasil', '10K', 'VIRTUAL', 'ONLINE',
    'Corra onde estiver, sincronize seu GPS ou Strava na plataforma e receba sua medalha em casa.',
    'Aplicativo RunPass + Strava Sync', 'Envio de comprovante GPS até domingo', 'Todo o Brasil',
    '2027-02-01 23:59:00', '2026-12-13 00:00:00', '2027-01-10 23:59:00', 200, 37, 49.90, 'PRE_ACESSO', 'RunPass Digital'
  );

INSERT INTO lista_desejos (usuario_id, competicao_id, prioridade, observacao)
VALUES
  (2, 1, 'ALTA', 'Meta baixar de 1h45 nos 21K'),
  (2, 6, 'MEDIA', 'Treino longo no fim de semana');

INSERT INTO inscricoes (usuario_id, competicao_id, tipo_reserva, status, codigo_reserva, metodo_pagamento, status_pagamento, observacao, expira_em)
VALUES
  (2, 4, 'DIRETA', 'CONFIRMADA', 'RP-2026-481029', 'PIX Nubank Yan', 'PAGO', 'Pelotão sub-25min', NULL),
  (2, 2, 'PRE_ACESSO', 'PRE_RESERVADA', 'PRE-2026-773190', 'A definir', 'PENDENTE', 'Pré-reserva garantida', '2026-12-20 23:59:00');

INSERT INTO logs_email (usuario_id, destinatario, assunto, mensagem)
VALUES
  (2, 'yan@runpass.com.br', 'Confirmação de inscrição RP-2026-481029', 'Sua vaga na prova Circuito Praias Cariocas 5K foi confirmada via PIX Nubank Yan.');
