CREATE DATABASE IF NOT EXISTS sistema_competicoes
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE sistema_competicoes;

CREATE TABLE IF NOT EXISTS usuarios (
  id INT AUTO_INCREMENT PRIMARY KEY,
  nome VARCHAR(120) NOT NULL,
  email VARCHAR(190) NOT NULL UNIQUE,
  organizacao VARCHAR(120) NOT NULL,
  nivel_acesso ENUM('PARTICIPANTE', 'VIP_PRE_ACESSO', 'ORGANIZADOR') NOT NULL DEFAULT 'PARTICIPANTE',
  criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS competicoes (
  id INT AUTO_INCREMENT PRIMARY KEY,
  titulo VARCHAR(150) NOT NULL,
  categoria VARCHAR(60) NOT NULL,
  tipo_modalidade ENUM('PRESENCIAL', 'ONLINE') NOT NULL,
  descricao TEXT NOT NULL,
  local_ou_plataforma VARCHAR(160) NOT NULL,
  detalhe_acesso VARCHAR(160) NOT NULL,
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

CREATE TABLE IF NOT EXISTS lista_desejos (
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

CREATE TABLE IF NOT EXISTS inscricoes (
  id INT AUTO_INCREMENT PRIMARY KEY,
  usuario_id INT NOT NULL,
  competicao_id INT NOT NULL,
  tipo_reserva ENUM('PRE_ACESSO', 'DIRETA') NOT NULL,
  status ENUM('PRE_RESERVADA', 'CONFIRMADA', 'LISTA_ESPERA', 'CANCELADA') NOT NULL,
  codigo_reserva VARCHAR(40) NOT NULL UNIQUE,
  observacao VARCHAR(255) NOT NULL DEFAULT '',
  expira_em DATETIME NULL,
  criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_inscricao_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id) ON DELETE CASCADE,
  CONSTRAINT fk_inscricao_competicao FOREIGN KEY (competicao_id) REFERENCES competicoes(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO usuarios (nome, email, organizacao, nivel_acesso)
SELECT 'Yan ADS', 'yan@faculdade.edu.br', 'ADS 2026.2', 'VIP_PRE_ACESSO'
WHERE NOT EXISTS (SELECT 1 FROM usuarios WHERE email = 'yan@faculdade.edu.br');

INSERT INTO usuarios (nome, email, organizacao, nivel_acesso)
SELECT 'Prof. Fabinho', 'fabinho@faculdade.edu.br', 'Coordenação ADS', 'ORGANIZADOR'
WHERE NOT EXISTS (SELECT 1 FROM usuarios WHERE email = 'fabinho@faculdade.edu.br');

INSERT INTO usuarios (nome, email, organizacao, nivel_acesso)
SELECT 'Marina Silva', 'marina@faculdade.edu.br', 'Engenharia de Software', 'PARTICIPANTE'
WHERE NOT EXISTS (SELECT 1 FROM usuarios WHERE email = 'marina@faculdade.edu.br');

INSERT INTO competicoes (
  titulo, categoria, tipo_modalidade, descricao, local_ou_plataforma, detalhe_acesso,
  data_evento, inicio_pre_acesso, fim_pre_acesso, vagas_totais, vagas_reservadas, taxa_inscricao, status, organizador
)
SELECT
  'Maratona Nacional de POO & Algoritmos',
  'PROGRAMACAO',
  'PRESENCIAL',
  'Desafio intensivo de arquitetura orientada a objetos, estruturas de dados e resolução de problemas em tempo real.',
  'Auditório Central - Campus Tecnológico',
  'Bloco B, Sala 204',
  '2026-12-28 09:00:00',
  '2026-12-10 08:00:00',
  '2026-12-22 23:59:00',
  40,
  12,
  0.00,
  'PRE_ACESSO',
  'Liga Acadêmica de Computação'
WHERE NOT EXISTS (SELECT 1 FROM competicoes WHERE titulo = 'Maratona Nacional de POO & Algoritmos');

INSERT INTO competicoes (
  titulo, categoria, tipo_modalidade, descricao, local_ou_plataforma, detalhe_acesso,
  data_evento, inicio_pre_acesso, fim_pre_acesso, vagas_totais, vagas_reservadas, taxa_inscricao, status, organizador
)
SELECT
  'Copa CyberArena Valorant Universitária',
  'ESPORTS',
  'ONLINE',
  'Torneio eliminatório 5v5 com transmissão ao vivo, chaveamento dinâmico e premiação para as melhores equipes.',
  'Discord Oficial + Riot Tournament Realm',
  'Servidor São Paulo (BR1)',
  '2027-01-15 19:00:00',
  '2026-12-12 10:00:00',
  '2026-12-29 23:59:00',
  16,
  6,
  35.00,
  'PRE_ACESSO',
  'Atlética Tech E-Sports'
WHERE NOT EXISTS (SELECT 1 FROM competicoes WHERE titulo = 'Copa CyberArena Valorant Universitária');

INSERT INTO competicoes (
  titulo, categoria, tipo_modalidade, descricao, local_ou_plataforma, detalhe_acesso,
  data_evento, inicio_pre_acesso, fim_pre_acesso, vagas_totais, vagas_reservadas, taxa_inscricao, status, organizador
)
SELECT
  'Hackathon Cidades Inteligentes 2026',
  'HACKATHON',
  'PRESENCIAL',
  '48 horas desenvolvendo soluções urbanas sustentáveis com mentoria de engenheiros e banca avaliadora.',
  'Hub de Inovação Metropolitana',
  'Av. Paulista, 1400 - 4º Andar',
  '2027-01-24 08:30:00',
  '2026-12-01 09:00:00',
  '2026-12-11 23:59:00',
  30,
  18,
  20.00,
  'INSCRICOES_ABERTAS',
  'InovaLab Brasil'
WHERE NOT EXISTS (SELECT 1 FROM competicoes WHERE titulo = 'Hackathon Cidades Inteligentes 2026');

INSERT INTO competicoes (
  titulo, categoria, tipo_modalidade, descricao, local_ou_plataforma, detalhe_acesso,
  data_evento, inicio_pre_acesso, fim_pre_acesso, vagas_totais, vagas_reservadas, taxa_inscricao, status, organizador
)
SELECT
  'Grand Prix de Robótica Autônoma',
  'ROBOTICA',
  'PRESENCIAL',
  'Competição de seguidores de linha, sumô autônomo e visão computacional embarcada.',
  'Ginásio Poliesportivo Engenharia',
  'Pista Principal - Setor Norte',
  '2027-02-07 10:00:00',
  '2026-12-05 08:00:00',
  '2026-12-12 20:00:00',
  20,
  20,
  50.00,
  'LOTADA',
  'Núcleo de Mecatrônica'
WHERE NOT EXISTS (SELECT 1 FROM competicoes WHERE titulo = 'Grand Prix de Robótica Autônoma');

INSERT INTO competicoes (
  titulo, categoria, tipo_modalidade, descricao, local_ou_plataforma, detalhe_acesso,
  data_evento, inicio_pre_acesso, fim_pre_acesso, vagas_totais, vagas_reservadas, taxa_inscricao, status, organizador
)
SELECT
  'Torneio Relâmpago de Xadrez Digital',
  'XADREZ',
  'ONLINE',
  'Sistema suíço em 7 rodadas com ritmo 5+3, ranking automático e certificado digital.',
  'Lichess Arena Privada',
  'Sala Verificada #ADS2026',
  '2027-01-10 16:00:00',
  '2026-12-08 12:00:00',
  '2026-12-20 23:59:00',
  64,
  21,
  0.00,
  'INSCRICOES_ABERTAS',
  'Clube de Estratégia Acadêmica'
WHERE NOT EXISTS (SELECT 1 FROM competicoes WHERE titulo = 'Torneio Relâmpago de Xadrez Digital');

INSERT INTO competicoes (
  titulo, categoria, tipo_modalidade, descricao, local_ou_plataforma, detalhe_acesso,
  data_evento, inicio_pre_acesso, fim_pre_acesso, vagas_totais, vagas_reservadas, taxa_inscricao, status, organizador
)
SELECT
  'Desafio Cloud & Java Backend Summit',
  'PROGRAMACAO',
  'ONLINE',
  'Batalha prática de APIs REST em Java puro, persistência SQL e otimização de consultas.',
  'Plataforma CodeStage Live',
  'Sala Java-Summit-01',
  '2027-02-20 14:00:00',
  '2026-12-13 00:00:00',
  '2027-01-05 23:59:00',
  25,
  4,
  15.00,
  'PRE_ACESSO',
  'Comunidade Java ADS'
WHERE NOT EXISTS (SELECT 1 FROM competicoes WHERE titulo = 'Desafio Cloud & Java Backend Summit');

INSERT INTO lista_desejos (usuario_id, competicao_id, prioridade, observacao)
SELECT 1, 1, 'ALTA', 'Foco total para treinar POO e algoritmos'
WHERE NOT EXISTS (SELECT 1 FROM lista_desejos WHERE usuario_id = 1 AND competicao_id = 1);

INSERT INTO lista_desejos (usuario_id, competicao_id, prioridade, observacao)
SELECT 1, 6, 'MEDIA', 'Excelente para praticar Java puro com MySQL'
WHERE NOT EXISTS (SELECT 1 FROM lista_desejos WHERE usuario_id = 1 AND competicao_id = 6);

INSERT INTO inscricoes (usuario_id, competicao_id, tipo_reserva, status, codigo_reserva, observacao, expira_em)
SELECT 1, 3, 'DIRETA', 'CONFIRMADA', 'INS-2026-1001', 'Equipe formada com 3 integrantes', NULL
WHERE NOT EXISTS (SELECT 1 FROM inscricoes WHERE codigo_reserva = 'INS-2026-1001');
