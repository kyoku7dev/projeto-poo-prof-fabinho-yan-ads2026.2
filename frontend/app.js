const state = {
  usuario: null,
  competicoes: [],
  desejos: [],
  inscricoes: [],
  pagamentos: [],
  emails: [],
  filtros: {
    categoria: 'TODAS',
    modalidade: 'TODAS',
    status: 'TODOS',
    distancia: 'TODAS',
    busca: ''
  },
  viewAtual: 'corridas'
};

function el(id) {
  return document.getElementById(id);
}

async function api(url, options = {}) {
  const token = localStorage.getItem('runpass.token');
  const config = {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...(options.headers || {})
    }
  };
  const resposta = await fetch(url, config);
  const texto = await resposta.text();
  let dados = {};
  if (texto) {
    try {
      dados = JSON.parse(texto);
    } catch (e) {
      dados = {};
    }
  }
  if (!resposta.ok) {
    throw new Error(dados.erro || 'Falha na comunicação com o servidor.');
  }
  return dados;
}

function escapeHtml(valor) {
  const div = document.createElement('div');
  div.textContent = valor == null ? '' : String(valor);
  return div.innerHTML;
}

function escapeAttr(valor) {
  return escapeHtml(valor).replace(/"/g, '&quot;').replace(/'/g, '&#39;');
}

function showToast(mensagem, tipo = 'success') {
  const toast = document.createElement('div');
  toast.className = `toast ${tipo}`;
  toast.textContent = mensagem;
  el('toastContainer').appendChild(toast);
  setTimeout(() => toast.remove(), 4200);
}

function formatarData(valor) {
  if (!valor) return 'A definir';
  const data = new Date(valor);
  if (Number.isNaN(data.getTime())) return String(valor);
  return data.toLocaleString('pt-BR', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  });
}

function formatarDataCurta(valor) {
  if (!valor) return '—';
  const data = new Date(valor);
  if (Number.isNaN(data.getTime())) return String(valor);
  return data.toLocaleDateString('pt-BR', { day: '2-digit', month: 'short', year: 'numeric' });
}

function formatarMoeda(valor) {
  const numero = Number(valor || 0);
  if (numero <= 0) return 'Gratuito';
  return numero.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });
}

function valorInputData(valor) {
  if (!valor) return '';
  return String(valor).slice(0, 16);
}

function dataLocalInput(data) {
  const pad = (n) => String(n).padStart(2, '0');
  return `${data.getFullYear()}-${pad(data.getMonth() + 1)}-${pad(data.getDate())}T${pad(data.getHours())}:${pad(data.getMinutes())}`;
}

function statusCorrida(status) {
  const mapa = {
    PRE_ACESSO: { label: 'Pré-acesso', cls: 'status-pre' },
    INSCRICOES_ABERTAS: { label: 'Inscrições abertas', cls: 'status-open' },
    LOTADA: { label: 'Lotada', cls: 'status-full' },
    ENCERRADA: { label: 'Encerrada', cls: 'status-closed' }
  };
  return mapa[status] || { label: status, cls: 'status-closed' };
}

function statusInscricao(status) {
  const mapa = {
    PRE_RESERVADA: { label: 'Pré-reserva', cls: 'status-pre' },
    CONFIRMADA: { label: 'Confirmada', cls: 'status-open' },
    LISTA_ESPERA: { label: 'Lista de espera', cls: 'status-wait' },
    CANCELADA: { label: 'Cancelada', cls: 'status-cancel' }
  };
  return mapa[status] || { label: status, cls: 'status-closed' };
}

function statusPagamento(status) {
  const mapa = {
    PENDENTE: { label: 'Pagamento pendente', cls: 'status-pre' },
    PAGO: { label: 'Pago', cls: 'status-open' },
    ISENTO: { label: 'Isento', cls: 'status-closed' }
  };
  return mapa[status] || { label: status, cls: 'status-closed' };
}

function rotuloPrioridade(prioridade) {
  return prioridade === 'ALTA' ? 'Alta' : prioridade === 'BAIXA' ? 'Baixa' : 'Média';
}

function rotuloPagamento(tipo) {
  if (tipo === 'PIX') return 'PIX';
  if (tipo === 'CARTAO_CREDITO') return 'Cartão de crédito';
  return 'Boleto';
}

function atualizarSessao() {
  if (!state.usuario) return;
  el('sessionName').textContent = state.usuario.nome;
  el('sessionRole').textContent = state.usuario.administrador ? 'Organizador' : 'Corredor';
  el('navAdmin').hidden = !state.usuario.administrador;
  document.querySelectorAll('[data-view="desejos"], [data-view="inscricoes"]').forEach((botao) => {
    botao.hidden = state.usuario.administrador;
  });
  el('perfilPapel').textContent = state.usuario.administrador ? 'ORGANIZADOR' : 'CORREDOR';
  el('perfilId').textContent = `#${String(state.usuario.id).padStart(3, '0')}`;
}

function irPara(view) {
  state.viewAtual = view;
  document.querySelectorAll('.nav-btn').forEach((btn) => {
    btn.classList.toggle('active', btn.dataset.view === view);
  });
  document.querySelectorAll('.view').forEach((secao) => {
    secao.classList.toggle('active', secao.id === `view-${view}`);
  });
  window.scrollTo({ top: 0, behavior: 'smooth' });
}

async function verificarBanco() {
  try {
    const res = await api('/api/health');
    el('authDbState').textContent = res.bancoConectado ? 'MySQL conectado' : 'MySQL indisponível';
    el('footerDb').textContent = res.bancoConectado ? 'MYSQL — ONLINE' : 'MYSQL — OFFLINE';
    return Boolean(res.bancoConectado);
  } catch (e) {
    el('authDbState').textContent = 'MySQL indisponível';
    el('footerDb').textContent = 'MYSQL — OFFLINE';
    return false;
  }
}

async function entrarComo(usuario, token) {
  state.usuario = usuario;
  if (token) localStorage.setItem('runpass.token', token);
  el('authView').hidden = true;
  el('appView').hidden = false;
  atualizarSessao();
  irPara(usuario.administrador ? 'admin' : 'corridas');
  await carregarDados();
  await carregarConta();
}

async function sair() {
  try { await api('/api/auth/logout', { method: 'POST', body: '{}' }); } catch (e) { }
  localStorage.removeItem('runpass.token');
  state.usuario = null;
  state.competicoes = [];
  state.desejos = [];
  state.inscricoes = [];
  state.pagamentos = [];
  state.emails = [];
  el('appView').hidden = true;
  el('authView').hidden = false;
  el('loginSenha').value = '';
  irPara('corridas');
}

async function carregarDados() {
  if (!state.usuario) return;
  const params = new URLSearchParams();
  params.set('usuarioId', String(state.usuario.id));
  if (state.filtros.categoria !== 'TODAS') params.set('categoria', state.filtros.categoria);
  if (state.filtros.modalidade !== 'TODAS') params.set('modalidade', state.filtros.modalidade);
  if (state.filtros.status !== 'TODOS') params.set('status', state.filtros.status);
  if (state.filtros.distancia !== 'TODAS') params.set('distancia', state.filtros.distancia);
  if (state.filtros.busca.trim()) params.set('busca', state.filtros.busca.trim());

  const [competicoes, desejos, inscricoes] = await Promise.all([
    api(`/api/competicoes?${params.toString()}`),
    api(`/api/desejos?usuarioId=${state.usuario.id}`),
    api(`/api/inscricoes?usuarioId=${state.usuario.id}`)
  ]);

  state.competicoes = competicoes;
  state.desejos = desejos;
  state.inscricoes = inscricoes;
  renderTudo();
}

async function carregarConta() {
  if (!state.usuario) return;
  const [usuario, pagamentos, emails] = await Promise.all([
    api(`/api/usuarios/buscar?usuarioId=${state.usuario.id}`),
    api(`/api/pagamentos?usuarioId=${state.usuario.id}`),
    api(`/api/emails?usuarioId=${state.usuario.id}`)
  ]);
  state.usuario = usuario;
  state.pagamentos = pagamentos;
  state.emails = emails;
  atualizarSessao();
  preencherPerfil();
  renderPagamentos();
  renderEmails();
}

function renderTudo() {
  renderKpis();
  renderCorridas();
  renderDesejos();
  renderInscricoes();
  if (state.usuario && state.usuario.administrador) {
    renderAdmin();
  }
}

function renderKpis() {
  const preAcesso = state.competicoes.filter((c) => c.status === 'PRE_ACESSO').length;
  const ativas = state.inscricoes.filter((i) => i.status !== 'CANCELADA').length;
  el('kpiCorridas').textContent = state.competicoes.length;
  el('kpiPreAcesso').textContent = preAcesso;
  el('kpiDesejos').textContent = state.desejos.length;
  el('kpiInscricoes').textContent = ativas;
  el('countCorridas').textContent = state.competicoes.length;
  el('countDesejos').textContent = state.desejos.length;
  el('countInscricoes').textContent = ativas;
}

function renderCorridas() {
  const grid = el('gridCorridas');
  if (state.competicoes.length === 0) {
    grid.innerHTML = `
      <div class="empty-block">
        <strong>Nenhuma prova nesse filtro</strong>
        <span>Troque a categoria, a distância ou limpe a busca para ver o calendário completo.</span>
      </div>
    `;
    return;
  }

  grid.innerHTML = state.competicoes.map((c, indice) => {
    const status = statusCorrida(c.status);
    const pct = Math.min(100, Math.round((c.vagasReservadas / Math.max(1, c.vagasTotais)) * 100));
    const cheia = pct >= 100 || !c.possuiVagas;
    const countdown = c.status === 'PRE_ACESSO' && c.fimPreAcesso
      ? `<div class="countdown" data-countdown="${escapeAttr(c.fimPreAcesso)}">Calculando janela...</div>`
      : '';
    const wish = state.usuario && !state.usuario.administrador
      ? `<button class="wish-btn ${c.naListaDesejos ? 'on' : ''}" type="button" title="${c.naListaDesejos ? 'Remover das desejadas' : 'Salvar nas desejadas'}" onclick="alternarDesejo(${c.id}, ${c.naListaDesejos ? 'true' : 'false'})">${c.naListaDesejos ? '♥' : '♡'}</button>`
      : '';
    const ativa = c.inscricaoAtiva;
    let acoes = '';

    if (state.usuario && state.usuario.administrador) {
      acoes = `
        <button class="btn btn-line btn-sm" onclick="abrirInscritos(${c.id})" type="button">Inscritos</button>
        <button class="btn btn-ink btn-sm" onclick="abrirEditarCorrida(${c.id})" type="button">Editar</button>
      `;
    } else if (ativa) {
      acoes = `<button class="btn btn-success btn-sm" onclick="irPara('inscricoes')" type="button">${escapeHtml(statusInscricao(ativa.status).label)} · ${escapeHtml(ativa.codigoReserva)}</button>`;
    } else if (cheia) {
      acoes = `<button class="btn btn-line btn-sm" onclick="abrirReserva(${c.id}, 'PRE_ACESSO')" type="button">Entrar na lista de espera</button>`;
    } else {
      acoes = `
        <button class="btn btn-accent btn-sm" onclick="abrirReserva(${c.id}, 'PRE_ACESSO')" type="button">Pré-acesso</button>
        <button class="btn btn-ink btn-sm" onclick="abrirReserva(${c.id}, 'DIRETA')" type="button">Inscrever-se</button>
      `;
    }

    return `
      <article class="race-card">
        <div class="race-top">
          <span class="race-index">PROVA ${String(indice + 1).padStart(2, '0')}</span>
          <div class="race-top-right">
            <span class="status-tag ${status.cls}">${escapeHtml(status.label)}</span>
            ${wish}
          </div>
        </div>
        <div class="race-main">
          <div class="race-copy">
            <h3 class="race-title">${escapeHtml(c.titulo)}</h3>
            <p class="race-desc">${escapeHtml(c.descricao)}</p>
          </div>
          <div class="race-distance">${escapeHtml(c.distancia)}</div>
        </div>
        <div class="race-meta">
          <div class="meta-row"><span>Acesso</span><strong>${escapeHtml(c.localOuPlataforma)}</strong></div>
          <div class="meta-row"><span>Data</span><strong>${escapeHtml(formatarData(c.dataEvento))}</strong></div>
          <div class="meta-row"><span>Taxa</span><strong>${escapeHtml(formatarMoeda(c.taxaInscricao))}</strong></div>
        </div>
        ${countdown}
        <div class="capacity">
          <div class="capacity-head">
            <span>${c.vagasReservadas}/${c.vagasTotais} vagas</span>
            <span>${c.vagasRestantes} livres</span>
          </div>
          <div class="cap-track"><div class="cap-fill ${pct >= 90 ? 'warn' : ''}" style="width:${pct}%"></div></div>
        </div>
        <div class="race-actions">
          ${acoes}
          <button class="btn btn-line btn-sm" onclick="abrirDetalhes(${c.id})" type="button">Detalhes</button>
        </div>
      </article>
    `;
  }).join('');

  atualizarCountdowns();
}

function renderDesejos() {
  const grid = el('gridDesejos');
  if (state.desejos.length === 0) {
    grid.innerHTML = `
      <div class="empty-block">
        <strong>Sua lista está vazia</strong>
        <span>Use o coração nos cards de corrida para montar seu calendário pessoal.</span>
      </div>
    `;
    return;
  }

  grid.innerHTML = state.desejos.map((d) => {
    const c = d.competicao;
    if (!c) return '';
    const status = statusCorrida(c.status);
    const pct = Math.min(100, Math.round((c.vagasReservadas / Math.max(1, c.vagasTotais)) * 100));
    return `
      <article class="race-card">
        <div class="race-top">
          <span class="wish-priority ${d.prioridade.toLowerCase()}">Prioridade ${escapeHtml(rotuloPrioridade(d.prioridade))}</span>
          <div class="race-top-right">
            <span class="status-tag ${status.cls}">${escapeHtml(status.label)}</span>
          </div>
        </div>
        <div class="race-main">
          <div class="race-copy">
            <h3 class="race-title">${escapeHtml(c.titulo)}</h3>
            <p class="race-desc">${escapeHtml(c.descricao)}</p>
          </div>
          <div class="race-distance">${escapeHtml(c.distancia)}</div>
        </div>
        ${d.observacao ? `<div class="wish-note">${escapeHtml(d.observacao)}</div>` : ''}
        <div class="race-meta">
          <div class="meta-row"><span>Data</span><strong>${escapeHtml(formatarData(c.dataEvento))}</strong></div>
          <div class="meta-row"><span>Local</span><strong>${escapeHtml(c.localOuPlataforma)}</strong></div>
          <div class="meta-row"><span>Vagas</span><strong>${c.vagasRestantes} de ${c.vagasTotais}</strong></div>
          <div class="meta-row"><span>Taxa</span><strong>${escapeHtml(formatarMoeda(c.taxaInscricao))}</strong></div>
        </div>
        <div class="capacity">
          <div class="cap-track"><div class="cap-fill ${pct >= 90 ? 'warn' : ''}" style="width:${pct}%"></div></div>
        </div>
        <div class="race-actions">
          <button class="btn btn-accent btn-sm" onclick="abrirReserva(${c.id}, 'PRE_ACESSO')" type="button">Reservar pré-acesso</button>
          <button class="btn btn-ink btn-sm" onclick="abrirReserva(${c.id}, 'DIRETA')" type="button">Inscrever-se</button>
          <button class="btn btn-danger btn-sm" onclick="removerDesejo(${c.id})" type="button">Remover</button>
        </div>
      </article>
    `;
  }).join('');
}

function renderInscricoes() {
  const grid = el('gridInscricoes');
  if (state.inscricoes.length === 0) {
    grid.innerHTML = `
      <div class="empty-block">
        <strong>Nenhuma inscrição ainda</strong>
        <span>Escolha uma prova e garanta sua vaga pelo pré-acesso ou pela inscrição direta.</span>
      </div>
    `;
    return;
  }

  grid.innerHTML = state.inscricoes.map((ins) => {
    const c = ins.competicao || {};
    const status = statusInscricao(ins.status);
    const pgto = statusPagamento(ins.statusPagamento);
    const podeConfirmar = ins.status === 'PRE_RESERVADA';
    const podeCancelar = ins.status !== 'CANCELADA';
    return `
      <article class="ticket">
        <div class="ticket-head">
          <div>
            <span class="status-tag ${status.cls}">${escapeHtml(status.label)}</span>
            <h3 class="ticket-title">${escapeHtml(c.titulo || 'Prova removida')}</h3>
          </div>
          <span class="tag-role">${ins.tipoReserva === 'DIRETA' ? 'Direta' : 'Pré-acesso'}</span>
        </div>
        <div class="ticket-perf"></div>
        <div class="ticket-body">
          <div class="ticket-code">${escapeHtml(ins.codigoReserva)}</div>
          <div class="ticket-meta">
            <div class="meta-row"><span>Data da prova</span><strong>${escapeHtml(formatarData(c.dataEvento))}</strong></div>
            <div class="meta-row"><span>Acesso</span><strong>${escapeHtml(c.localOuPlataforma || '—')}</strong></div>
            <div class="meta-row"><span>Pagamento</span><strong>${escapeHtml(ins.metodoPagamento)}</strong></div>
            <div class="meta-row"><span>Situação</span><strong>${escapeHtml(pgto.label)}</strong></div>
            ${ins.expiraEm ? `<div class="meta-row"><span>Confirmar até</span><strong>${escapeHtml(formatarData(ins.expiraEm))}</strong></div>` : ''}
            ${ins.observacao ? `<div class="meta-row"><span>Observação</span><strong>${escapeHtml(ins.observacao)}</strong></div>` : ''}
          </div>
        </div>
        <div class="ticket-actions">
          ${podeConfirmar ? `<button class="btn btn-success btn-sm" onclick="abrirConfirmacao(${ins.id})" type="button">Confirmar vaga</button>` : ''}
          ${podeCancelar ? `<button class="btn btn-danger btn-sm" onclick="cancelarInscricao(${ins.id})" type="button">Cancelar</button>` : ''}
        </div>
      </article>
    `;
  }).join('');
}

function atualizarCountdowns() {
  const agora = Date.now();
  document.querySelectorAll('[data-countdown]').forEach((node) => {
    const alvo = new Date(node.getAttribute('data-countdown')).getTime();
    const diff = alvo - agora;
    if (Number.isNaN(alvo) || diff <= 0) {
      node.textContent = 'Janela de pré-acesso encerrada';
      return;
    }
    const dias = Math.floor(diff / 86400000);
    const horas = Math.floor((diff % 86400000) / 3600000);
    const mins = Math.floor((diff % 3600000) / 60000);
    const segs = Math.floor((diff % 60000) / 1000);
    node.textContent = `Pré-acesso fecha em ${dias}d ${String(horas).padStart(2, '0')}h ${String(mins).padStart(2, '0')}m ${String(segs).padStart(2, '0')}s`;
  });
}

function abrirModal(titulo, corpo, kicker = 'RUNPASS') {
  el('modalKicker').textContent = kicker;
  el('modalTitle').textContent = titulo;
  el('modalBody').innerHTML = corpo;
  el('modalBackdrop').classList.add('open');
  document.body.style.overflow = 'hidden';
}

function fecharModal() {
  el('modalBackdrop').classList.remove('open');
  document.body.style.overflow = '';
}

function detalhesCorrida(c) {
  const status = statusCorrida(c.status);
  return `
    <div class="race-top" style="padding:0 0 10px;border-bottom:1.5px solid var(--ink);margin-bottom:12px;">
      <span class="status-tag ${status.cls}">${escapeHtml(status.label)}</span>
      <span class="tag-role">${escapeHtml(c.categoria)} · ${escapeHtml(c.modalidade)}</span>
    </div>
    <p>${escapeHtml(c.descricao)}</p>
    <div class="race-meta">
      <div class="meta-row"><span>Distância</span><strong>${escapeHtml(c.distancia)}</strong></div>
      <div class="meta-row"><span>Organizador</span><strong>${escapeHtml(c.organizador)}</strong></div>
      <div class="meta-row"><span>Acesso</span><strong>${escapeHtml(c.resumoAcesso)}</strong></div>
      <div class="meta-row"><span>Data da prova</span><strong>${escapeHtml(formatarData(c.dataEvento))}</strong></div>
      <div class="meta-row"><span>Início do pré-acesso</span><strong>${escapeHtml(formatarData(c.inicioPreAcesso))}</strong></div>
      <div class="meta-row"><span>Fim do pré-acesso</span><strong>${escapeHtml(formatarData(c.fimPreAcesso))}</strong></div>
      <div class="meta-row"><span>Vagas</span><strong>${c.vagasReservadas} ocupadas · ${c.vagasRestantes} livres de ${c.vagasTotais}</strong></div>
      <div class="meta-row"><span>Taxa</span><strong>${escapeHtml(formatarMoeda(c.taxaInscricao))}</strong></div>
    </div>
  `;
}

window.abrirDetalhes = function (competicaoId) {
  const c = state.competicoes.find((item) => item.id === competicaoId);
  if (!c) return;
  abrirModal(c.titulo, detalhesCorrida(c), 'FICHA DA PROVA');
};

window.irPara = irPara;

function listaPagamentosHtml() {
  if (state.pagamentos.length === 0) {
    return '';
  }
  return `
    <div class="pick-list">
      ${state.pagamentos.map((p) => `
        <label class="pick-item">
          <input type="radio" name="pagamentoEscolhido" value="${p.id}" ${p.principal ? 'checked' : ''}>
          <span>
            <strong>${escapeHtml(p.resumo)}</strong>
            <span>${escapeHtml(rotuloPagamento(p.tipo))}${p.principal ? ' · principal' : ''}</span>
          </span>
        </label>
      `).join('')}
    </div>
  `;
}

window.abrirReserva = function (competicaoId, tipoInicial) {
  const c = state.competicoes.find((item) => item.id === competicaoId)
    || state.desejos.map((d) => d.competicao).find((item) => item && item.id === competicaoId);
  if (!c) return;

  const paga = Number(c.taxaInscricao) > 0;
  const cheia = !c.possuiVagas;
  const semPagamento = paga && state.pagamentos.length === 0;
  const avisoPagamento = semPagamento
    ? `<div class="notice">Você ainda não cadastrou uma forma de pagamento. <a onclick="fecharModal(); irPara('perfil');">Cadastrar no perfil</a> para confirmar provas pagas. A pré-reserva pode ser feita agora e paga depois.</div>`
    : '';

  const tipoSelect = cheia
    ? `<input type="hidden" id="reservaTipo" value="PRE_ACESSO"><p class="danger-text">Prova lotada. Sua solicitação entrará na lista de espera.</p>`
    : `<div class="field">
        <label for="reservaTipo">Como deseja reservar</label>
        <select id="reservaTipo" onchange="atualizarFormReserva(${paga ? 'true' : 'false'})">
          <option value="PRE_ACESSO" ${tipoInicial === 'PRE_ACESSO' ? 'selected' : ''}>Pré-acesso — seguro a vaga por 3 dias</option>
          <option value="DIRETA" ${tipoInicial === 'DIRETA' ? 'selected' : ''}>Inscrição direta — vaga confirmada agora</option>
        </select>
      </div>`;

  abrirModal('Garantir vaga', `
    <div class="race-meta">
      <div class="meta-row"><span>Prova</span><strong>${escapeHtml(c.titulo)}</strong></div>
      <div class="meta-row"><span>Data</span><strong>${escapeHtml(formatarData(c.dataEvento))}</strong></div>
      <div class="meta-row"><span>Vagas livres</span><strong>${c.vagasRestantes} de ${c.vagasTotais}</strong></div>
      <div class="meta-row"><span>Taxa</span><strong>${escapeHtml(formatarMoeda(c.taxaInscricao))}</strong></div>
    </div>
    <form class="modal-form" id="formReserva">
      ${tipoSelect}
      <div id="reservaPagamentoBloco">
        <span class="mini-title">Forma de pagamento</span>
        ${avisoPagamento}
        ${listaPagamentosHtml()}
      </div>
      <div class="field">
        <label for="reservaObs">Observação ou nome da equipe</label>
        <input id="reservaObs" type="text" placeholder="Opcional">
      </div>
      <button class="btn btn-accent" type="submit" id="btnReservaSubmit">${tipoInicial === 'DIRETA' ? 'Confirmar inscrição' : 'Reservar pré-acesso'}</button>
    </form>
  `, 'RESERVA DE VAGA');

  atualizarFormReserva(paga);

  el('formReserva').onsubmit = async (evento) => {
    evento.preventDefault();
    const tipo = el('reservaTipo').value;
    const escolhido = document.querySelector('input[name="pagamentoEscolhido"]:checked');
    const metodoId = escolhido ? Number(escolhido.value) : 0;
    if (tipo === 'DIRETA' && paga && !metodoId) {
      showToast('Cadastre uma forma de pagamento no perfil para inscrição direta.', 'error');
      return;
    }
    try {
      const criada = await api('/api/inscricoes/reservar', {
        method: 'POST',
        body: JSON.stringify({
          usuarioId: state.usuario.id,
          competicaoId,
          tipoReserva: tipo,
          metodoPagamentoId: metodoId,
          observacao: el('reservaObs').value
        })
      });
      fecharModal();
      showToast(`Reserva registrada: ${criada.codigoReserva}`);
      await carregarDados();
      irPara('inscricoes');
    } catch (erro) {
      showToast(erro.message, 'error');
    }
  };
};

window.atualizarFormReserva = function (paga) {
  const tipo = el('reservaTipo');
  const bloco = el('reservaPagamentoBloco');
  const botao = el('btnReservaSubmit');
  if (!tipo || !bloco || !botao) return;
  const direta = tipo.value === 'DIRETA';
  bloco.hidden = !(direta && paga);
  botao.textContent = direta ? 'Confirmar inscrição' : 'Reservar pré-acesso';
};

window.abrirConfirmacao = function (inscricaoId) {
  const ins = state.inscricoes.find((item) => item.id === inscricaoId);
  if (!ins) return;
  const c = ins.competicao || {};
  const paga = Number(c.taxaInscricao) > 0;
  const semPagamento = paga && state.pagamentos.length === 0;

  abrirModal('Confirmar vaga', `
    <div class="race-meta">
      <div class="meta-row"><span>Prova</span><strong>${escapeHtml(c.titulo || '—')}</strong></div>
      <div class="meta-row"><span>Código</span><strong>${escapeHtml(ins.codigoReserva)}</strong></div>
      <div class="meta-row"><span>Taxa</span><strong>${escapeHtml(formatarMoeda(c.taxaInscricao))}</strong></div>
    </div>
    ${semPagamento
      ? `<div class="notice">Cadastre uma forma de pagamento para concluir. <a onclick="fecharModal(); irPara('perfil');">Abrir perfil</a></div>`
      : paga
        ? `<span class="mini-title">Cobrar em</span>${listaPagamentosHtml()}`
        : `<p>Sua prova é gratuita. A confirmação é imediata.</p>`}
    <div class="inline-actions">
      <button class="btn btn-success" id="btnConfirmarVaga" type="button">Confirmar definitivamente</button>
      <button class="btn btn-line" type="button" onclick="fecharModal()">Voltar</button>
    </div>
  `, 'PRÉ-RESERVA');

  el('btnConfirmarVaga').onclick = async () => {
    const escolhido = document.querySelector('input[name="pagamentoEscolhido"]:checked');
    const metodoId = escolhido ? Number(escolhido.value) : 0;
    if (paga && !metodoId) {
      showToast('Escolha ou cadastre uma forma de pagamento.', 'error');
      return;
    }
    try {
      const confirmada = await api('/api/inscricoes/confirmar', {
        method: 'POST',
        body: JSON.stringify({ inscricaoId, usuarioId: state.usuario.id, metodoPagamentoId: metodoId })
      });
      fecharModal();
      showToast(`Vaga confirmada: ${confirmada.codigoReserva}`);
      await carregarDados();
    } catch (erro) {
      showToast(erro.message, 'error');
    }
  };
};

window.cancelarInscricao = async function (inscricaoId) {
  if (!window.confirm('Cancelar esta inscrição? A vaga volta para o sistema.')) return;
  try {
    await api('/api/inscricoes/cancelar', {
      method: 'POST',
      body: JSON.stringify({ inscricaoId, usuarioId: state.usuario.id })
    });
    showToast('Inscrição cancelada e vaga devolvida.');
    await carregarDados();
  } catch (erro) {
    showToast(erro.message, 'error');
  }
};

window.alternarDesejo = function (competicaoId, jaSalvo) {
  if (jaSalvo) {
    removerDesejo(competicaoId);
    return;
  }
  const c = state.competicoes.find((item) => item.id === competicaoId);
  abrirModal('Salvar nas desejadas', `
    <p>${escapeHtml(c ? c.titulo : '')}</p>
    <form class="modal-form" id="formDesejo">
      <div class="field">
        <label for="desejoPrioridade">Prioridade</label>
        <select id="desejoPrioridade">
          <option value="ALTA">Alta</option>
          <option value="MEDIA" selected>Média</option>
          <option value="BAIXA">Baixa</option>
        </select>
      </div>
      <div class="field">
        <label for="desejoObs">Observação</label>
        <input id="desejoObs" type="text" placeholder="Meta de tempo, equipe, transporte...">
      </div>
      <button class="btn btn-ink" type="submit">Adicionar à lista</button>
    </form>
  `, 'PLANEJAMENTO');

  el('formDesejo').onsubmit = async (evento) => {
    evento.preventDefault();
    try {
      await api('/api/desejos', {
        method: 'POST',
        body: JSON.stringify({
          usuarioId: state.usuario.id,
          competicaoId,
          prioridade: el('desejoPrioridade').value,
          observacao: el('desejoObs').value
        })
      });
      fecharModal();
      showToast('Prova adicionada à sua lista.');
      await carregarDados();
    } catch (erro) {
      showToast(erro.message, 'error');
    }
  };
};

window.removerDesejo = async function (competicaoId) {
  try {
    await api(`/api/desejos?usuarioId=${state.usuario.id}&competicaoId=${competicaoId}`, { method: 'DELETE' });
    showToast('Prova removida da lista.');
    await carregarDados();
  } catch (erro) {
    showToast(erro.message, 'error');
  }
};

function preencherPerfil() {
  const u = state.usuario;
  if (!u) return;
  el('perfilNome').value = u.nome || '';
  el('perfilEmail').value = u.email || '';
  el('perfilTelefone').value = u.telefone || '';
  el('perfilCidade').value = u.cidade || '';
  el('perfilClube').value = u.clubeAssessoria || '';
  el('perfilCamiseta').value = u.tamanhoCamiseta || 'M';
  el('emailPrincipal').value = u.email || '';
  el('emailNotificacoes').value = u.emailNotificacoes || '';
  el('notifPreAcesso').checked = Boolean(u.notifPreAcesso);
  el('notifConfirmacao').checked = Boolean(u.notifConfirmacao);
  el('notifLembrete').checked = Boolean(u.notifLembrete);
}

function renderEmails() {
  const lista = el('emailLogList');
  if (state.emails.length === 0) {
    lista.innerHTML = '<div class="pay-empty">Nenhum envio registrado ainda.</div>';
    return;
  }
  lista.innerHTML = state.emails.map((mail) => `
    <div class="mail-item">
      <strong>${escapeHtml(mail.assunto)}</strong>
      <span>${escapeHtml(formatarData(mail.enviadoEm))} → ${escapeHtml(mail.destinatario)}</span>
    </div>
  `).join('');
}

function renderPagamentos() {
  const lista = el('pagamentosList');
  if (state.pagamentos.length === 0) {
    lista.innerHTML = '<div class="pay-empty">Nenhuma forma cadastrada. Necessária apenas para provas pagas.</div>';
    return;
  }
  lista.innerHTML = state.pagamentos.map((p) => `
    <div class="pay-item ${p.principal ? 'principal' : ''}">
      <div class="pay-info">
        <strong>${escapeHtml(p.resumo)}</strong>
        <span>${escapeHtml(rotuloPagamento(p.tipo))}${p.principal ? ' · principal' : ''}</span>
      </div>
      <div class="pay-actions">
        ${p.principal ? '' : `<button class="btn btn-line btn-sm" onclick="definirPrincipal(${p.id})" type="button">Principal</button>`}
        <button class="btn btn-danger btn-sm" onclick="removerPagamento(${p.id})" type="button">Remover</button>
      </div>
    </div>
  `).join('');
}

window.definirPrincipal = async function (metodoId) {
  try {
    await api('/api/pagamentos/principal', {
      method: 'POST',
      body: JSON.stringify({ usuarioId: state.usuario.id, metodoId })
    });
    showToast('Forma principal atualizada.');
    await carregarConta();
  } catch (erro) {
    showToast(erro.message, 'error');
  }
};

window.removerPagamento = async function (metodoId) {
  if (!window.confirm('Remover esta forma de pagamento?')) return;
  try {
    await api(`/api/pagamentos?usuarioId=${state.usuario.id}&metodoId=${metodoId}`, { method: 'DELETE' });
    showToast('Forma de pagamento removida.');
    await carregarConta();
  } catch (erro) {
    showToast(erro.message, 'error');
  }
};

window.atualizarCamposPagamento = function () {
  const tipo = el('pagTipo').value;
  el('pagCamposCartao').hidden = tipo !== 'CARTAO_CREDITO';
  el('pagCamposPix').hidden = tipo !== 'PIX';
  el('pagCamposBoleto').hidden = tipo !== 'BOLETO';
};

function abrirNovoPagamento() {
  abrirModal('Nova forma de pagamento', `
    <form class="modal-form" id="formPagamento">
      <div class="field">
        <label for="pagTipo">Tipo</label>
        <select id="pagTipo" onchange="atualizarCamposPagamento()">
          <option value="PIX">PIX</option>
          <option value="CARTAO_CREDITO">Cartão de crédito</option>
          <option value="BOLETO">Boleto</option>
        </select>
      </div>
      <div class="field">
        <label for="pagApelido">Apelido</label>
        <input id="pagApelido" type="text" required placeholder="Ex.: PIX Nubank">
      </div>
      <div id="pagCamposCartao" hidden>
        <div class="field">
          <label for="pagNumero">Número do cartão</label>
          <input id="pagNumero" type="text" inputmode="numeric" placeholder="0000 0000 0000 0000">
        </div>
        <div class="form-row">
          <div class="field">
            <label for="pagBandeira">Bandeira</label>
            <select id="pagBandeira">
              <option value="Visa">Visa</option>
              <option value="Mastercard">Mastercard</option>
              <option value="Elo">Elo</option>
              <option value="American Express">American Express</option>
            </select>
          </div>
          <div class="field">
            <label for="pagTitular">Titular</label>
            <input id="pagTitular" type="text" placeholder="Como está no cartão">
          </div>
        </div>
      </div>
      <div id="pagCamposPix" hidden>
        <div class="field">
          <label for="pagChavePix">Chave PIX</label>
          <input id="pagChavePix" type="text" placeholder="E-mail, telefone ou chave aleatória">
        </div>
      </div>
      <div id="pagCamposBoleto" hidden>
        <p class="danger-text">O boleto será emitido no momento da confirmação da vaga.</p>
      </div>
      <label class="switch-line">
        <input id="pagPrincipal" type="checkbox">
        <span>Definir como forma principal</span>
      </label>
      <button class="btn btn-ink" type="submit">Salvar forma de pagamento</button>
    </form>
  `, 'PAGAMENTO');

  atualizarCamposPagamento();

  el('formPagamento').onsubmit = async (evento) => {
    evento.preventDefault();
    const tipo = el('pagTipo').value;
    try {
      await api('/api/pagamentos', {
        method: 'POST',
        body: JSON.stringify({
          usuarioId: state.usuario.id,
          tipo,
          apelido: el('pagApelido').value,
          numeroCartao: tipo === 'CARTAO_CREDITO' ? el('pagNumero').value : '',
          bandeira: tipo === 'CARTAO_CREDITO' ? el('pagBandeira').value : '',
          titular: tipo === 'CARTAO_CREDITO' ? el('pagTitular').value : '',
          chavePix: tipo === 'PIX' ? el('pagChavePix').value : '',
          principal: el('pagPrincipal').checked
        })
      });
      fecharModal();
      showToast('Forma de pagamento adicionada.');
      await carregarConta();
    } catch (erro) {
      showToast(erro.message, 'error');
    }
  };
}

function renderAdmin() {
  const competicoes = state.competicoes;
  const reservas = competicoes.reduce((soma, c) => soma + c.vagasReservadas, 0);
  const vagas = competicoes.reduce((soma, c) => soma + c.vagasTotais, 0);
  const receita = competicoes.reduce((soma, c) => soma + (c.vagasReservadas * Number(c.taxaInscricao)), 0);
  const ocupacao = vagas > 0 ? Math.round((reservas / vagas) * 100) : 0;

  el('admCorridas').textContent = competicoes.length;
  el('admReservas').textContent = reservas;
  el('admReceita').textContent = receita.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL', maximumFractionDigits: 0 });
  el('admOcupacao').textContent = `${ocupacao}%`;

  const corpo = el('adminTableBody');
  if (competicoes.length === 0) {
    corpo.innerHTML = '<tr><td colspan="6"><div class="pay-empty">Nenhuma corrida publicada.</div></td></tr>';
    return;
  }

  corpo.innerHTML = competicoes.map((c) => {
    const status = statusCorrida(c.status);
    const pct = Math.min(100, Math.round((c.vagasReservadas / Math.max(1, c.vagasTotais)) * 100));
    return `
      <tr>
        <td>
          <div class="row-title">${escapeHtml(c.titulo)}</div>
          <div class="row-sub">${escapeHtml(c.distancia)} · ${escapeHtml(c.categoria)} · ${escapeHtml(c.cidade || c.localOuPlataforma)}</div>
        </td>
        <td>${escapeHtml(formatarDataCurta(c.dataEvento))}</td>
        <td><span class="status-tag ${status.cls}">${escapeHtml(status.label)}</span></td>
        <td class="occ-cell">
          <div class="row-sub">${c.vagasReservadas}/${c.vagasTotais}</div>
          <div class="cap-track"><div class="cap-fill ${pct >= 90 ? 'warn' : ''}" style="width:${pct}%"></div></div>
        </td>
        <td>${escapeHtml(formatarMoeda(c.taxaInscricao))}</td>
        <td>
          <div class="table-actions">
            <button class="btn btn-line btn-sm" onclick="abrirInscritos(${c.id})" type="button">Inscritos</button>
            <button class="btn btn-line btn-sm" onclick="abrirEditarCorrida(${c.id})" type="button">Editar</button>
            <button class="btn btn-danger btn-sm" onclick="excluirCorrida(${c.id})" type="button">Excluir</button>
          </div>
        </td>
      </tr>
    `;
  }).join('');
}

window.abrirInscritos = async function (competicaoId) {
  try {
    const lista = await api(`/api/inscricoes/competicao?adminUsuarioId=${state.usuario.id}&competicaoId=${competicaoId}`);
    const c = state.competicoes.find((item) => item.id === competicaoId);
    const ativos = lista.filter((i) => i.status !== 'CANCELADA');
    const conteudo = lista.length === 0
      ? '<div class="pay-empty">Nenhuma inscrição registrada nesta prova.</div>'
      : `<div class="row-sub" style="margin-bottom:10px;">${ativos.length} ativas de ${lista.length} registros</div>` +
        lista.map((ins) => {
          const st = statusInscricao(ins.status);
          const pg = statusPagamento(ins.statusPagamento);
          return `
            <div class="pay-item" style="align-items:flex-start;">
              <div class="pay-info">
                <strong>${escapeHtml(ins.nomeParticipante || 'Participante')}</strong>
                <span>${escapeHtml(ins.emailParticipante || '')}</span>
                <div style="margin-top:5px;display:flex;gap:5px;flex-wrap:wrap;">
                  <span class="status-tag ${st.cls}">${escapeHtml(st.label)}</span>
                  <span class="status-tag ${pg.cls}">${escapeHtml(pg.label)}</span>
                </div>
                <div class="row-sub" style="margin-top:6px;">${escapeHtml(ins.codigoReserva)} · ${escapeHtml(ins.metodoPagamento)}</div>
              </div>
              ${ins.status === 'CANCELADA' ? '' : `<button class="btn btn-danger btn-sm" onclick="cancelarInscrito(${ins.id}, ${competicaoId})" type="button">Cancelar</button>`}
            </div>
          `;
        }).join('');
    abrirModal(c ? `Inscritos — ${c.titulo}` : 'Inscritos', conteudo, 'ORGANIZAÇÃO');
  } catch (erro) {
    showToast(erro.message, 'error');
  }
};

window.cancelarInscrito = async function (inscricaoId, competicaoId) {
  if (!window.confirm('Cancelar a inscrição deste participante?')) return;
  try {
    await api('/api/inscricoes/cancelar', {
      method: 'POST',
      body: JSON.stringify({ inscricaoId, usuarioId: state.usuario.id })
    });
    showToast('Inscrição cancelada pelo organizador.');
    await carregarDados();
    await abrirInscritos(competicaoId);
  } catch (erro) {
    showToast(erro.message, 'error');
  }
};

function abrirFormCorrida(c) {
  const agora = new Date();
  const daqui30 = new Date(Date.now() + 30 * 86400000);
  const daqui14 = new Date(Date.now() + 14 * 86400000);
  const padrao = {
    titulo: '',
    distancia: '5K',
    categoria: 'RUA',
    modalidade: 'PRESENCIAL',
    descricao: '',
    localOuPlataforma: '',
    detalheAcesso: '',
    cidade: 'São Paulo - SP',
    dataEvento: dataLocalInput(daqui30),
    inicioPreAcesso: dataLocalInput(agora),
    fimPreAcesso: dataLocalInput(daqui14),
    vagasTotais: 100,
    taxaInscricao: 0,
    status: 'PRE_ACESSO',
    organizador: 'RunPass Eventos'
  };
  const d = c ? {
    titulo: c.titulo,
    distancia: c.distancia,
    categoria: c.categoria,
    modalidade: c.modalidade,
    descricao: c.descricao,
    localOuPlataforma: c.localOuPlataforma,
    detalheAcesso: c.detalheAcesso,
    cidade: c.cidade,
    dataEvento: valorInputData(c.dataEvento),
    inicioPreAcesso: valorInputData(c.inicioPreAcesso),
    fimPreAcesso: valorInputData(c.fimPreAcesso),
    vagasTotais: c.vagasTotais,
    taxaInscricao: Number(c.taxaInscricao || 0),
    status: c.status,
    organizador: c.organizador
  } : padrao;

  abrirModal(c ? 'Editar corrida' : 'Publicar corrida', `
    <form class="modal-form" id="formCorrida">
      <div class="field">
        <label for="compTitulo">Título da prova</label>
        <input id="compTitulo" type="text" required value="${escapeAttr(d.titulo)}" placeholder="Ex.: Night Run Ibirapuera 10K">
      </div>
      <div class="form-row">
        <div class="field">
          <label for="compDistancia">Distância</label>
          <select id="compDistancia">
            ${['5K', '10K', '15K', '21K', '42K'].map((x) => `<option value="${x}" ${d.distancia === x ? 'selected' : ''}>${x}</option>`).join('')}
          </select>
        </div>
        <div class="field">
          <label for="compCategoria">Categoria</label>
          <select id="compCategoria">
            ${[['RUA', 'Rua'], ['TRAIL', 'Trail'], ['NOTURNA', 'Noturna'], ['VIRTUAL', 'Virtual'], ['UNIVERSITARIA', 'Universitária']].map(([v, t]) => `<option value="${v}" ${d.categoria === v ? 'selected' : ''}>${t}</option>`).join('')}
          </select>
        </div>
      </div>
      <div class="form-row">
        <div class="field">
          <label for="compModalidade">Modalidade</label>
          <select id="compModalidade">
            <option value="PRESENCIAL" ${d.modalidade === 'PRESENCIAL' ? 'selected' : ''}>Presencial</option>
            <option value="ONLINE" ${d.modalidade === 'ONLINE' ? 'selected' : ''}>Online</option>
          </select>
        </div>
        <div class="field">
          <label for="compStatus">Fase</label>
          <select id="compStatus">
            <option value="PRE_ACESSO" ${d.status === 'PRE_ACESSO' ? 'selected' : ''}>Pré-acesso</option>
            <option value="INSCRICOES_ABERTAS" ${d.status === 'INSCRICOES_ABERTAS' ? 'selected' : ''}>Inscrições abertas</option>
            <option value="LOTADA" ${d.status === 'LOTADA' ? 'selected' : ''}>Lotada</option>
            <option value="ENCERRADA" ${d.status === 'ENCERRADA' ? 'selected' : ''}>Encerrada</option>
          </select>
        </div>
      </div>
      <div class="field">
        <label for="compDesc">Descrição</label>
        <textarea id="compDesc" required placeholder="Percurso, kit, hidratação, premiação...">${escapeHtml(d.descricao)}</textarea>
      </div>
      <div class="form-row">
        <div class="field">
          <label for="compLocal">Local ou plataforma</label>
          <input id="compLocal" type="text" required value="${escapeAttr(d.localOuPlataforma)}" placeholder="Parque Ibirapuera">
        </div>
        <div class="field">
          <label for="compDetalhe">Detalhe de acesso</label>
          <input id="compDetalhe" type="text" required value="${escapeAttr(d.detalheAcesso)}" placeholder="Portão 10">
        </div>
      </div>
      <div class="form-row">
        <div class="field">
          <label for="compCidade">Cidade</label>
          <input id="compCidade" type="text" value="${escapeAttr(d.cidade)}">
        </div>
        <div class="field">
          <label for="compOrganizador">Organizador</label>
          <input id="compOrganizador" type="text" value="${escapeAttr(d.organizador)}">
        </div>
      </div>
      <div class="form-row">
        <div class="field">
          <label for="compData">Data da prova</label>
          <input id="compData" type="datetime-local" required value="${escapeAttr(d.dataEvento)}">
        </div>
        <div class="field">
          <label for="compTaxa">Taxa (R$)</label>
          <input id="compTaxa" type="number" min="0" step="0.01" value="${escapeAttr(d.taxaInscricao)}">
        </div>
      </div>
      <div class="form-row">
        <div class="field">
          <label for="compInicioPre">Início do pré-acesso</label>
          <input id="compInicioPre" type="datetime-local" value="${escapeAttr(d.inicioPreAcesso)}">
        </div>
        <div class="field">
          <label for="compFimPre">Fim do pré-acesso</label>
          <input id="compFimPre" type="datetime-local" value="${escapeAttr(d.fimPreAcesso)}">
        </div>
      </div>
      <div class="field">
        <label for="compVagas">Vagas totais</label>
        <input id="compVagas" type="number" min="1" required value="${escapeAttr(d.vagasTotais)}">
      </div>
      <button class="btn btn-accent" type="submit">${c ? 'Salvar alterações' : 'Publicar corrida'}</button>
    </form>
  `, c ? 'EDITAR PROVA' : 'ORGANIZAÇÃO');

  el('formCorrida').onsubmit = async (evento) => {
    evento.preventDefault();
    const corpo = {
      adminUsuarioId: state.usuario.id,
      competicaoId: c ? c.id : 0,
      titulo: el('compTitulo').value,
      distancia: el('compDistancia').value,
      categoria: el('compCategoria').value,
      modalidade: el('compModalidade').value,
      descricao: el('compDesc').value,
      localOuPlataforma: el('compLocal').value,
      detalheAcesso: el('compDetalhe').value,
      cidade: el('compCidade').value,
      organizador: el('compOrganizador').value,
      dataEvento: el('compData').value,
      inicioPreAcesso: el('compInicioPre').value,
      fimPreAcesso: el('compFimPre').value,
      vagasTotais: Number(el('compVagas').value),
      taxaInscricao: Number(el('compTaxa').value),
      status: el('compStatus').value
    };
    try {
      await api(c ? '/api/competicoes/atualizar' : '/api/competicoes', {
        method: 'POST',
        body: JSON.stringify(corpo)
      });
      fecharModal();
      showToast(c ? 'Corrida atualizada.' : 'Corrida publicada.');
      await carregarDados();
    } catch (erro) {
      showToast(erro.message, 'error');
    }
  };
}

window.abrirEditarCorrida = function (competicaoId) {
  const c = state.competicoes.find((item) => item.id === competicaoId);
  if (!c) return;
  abrirFormCorrida(c);
};

function abrirNovaCorrida() {
  abrirFormCorrida(null);
}

window.excluirCorrida = async function (competicaoId) {
  const c = state.competicoes.find((item) => item.id === competicaoId);
  if (!c) return;
  if (!window.confirm(`Excluir a corrida "${c.titulo}"? Todas as inscrições serão removidas.`)) return;
  try {
    await api(`/api/competicoes?adminUsuarioId=${state.usuario.id}&competicaoId=${competicaoId}`, { method: 'DELETE' });
    showToast('Corrida excluída.');
    await carregarDados();
  } catch (erro) {
    showToast(erro.message, 'error');
  }
};

function registrarEventos() {
  document.querySelectorAll('.auth-tab').forEach((botao) => {
    botao.addEventListener('click', () => {
      document.querySelectorAll('.auth-tab').forEach((b) => b.classList.toggle('active', b === botao));
      const login = botao.dataset.authtab === 'login';
      el('loginForm').hidden = !login;
      el('registerForm').hidden = login;
    });
  });

  document.querySelectorAll('.demo-btn').forEach((botao) => {
    botao.addEventListener('click', () => {
      if (botao.dataset.demo === 'admin') {
        el('loginEmail').value = 'admin@runpass.com.br';
        el('loginSenha').value = 'admin123';
        el('demoHint').textContent = 'Organizador: admin@runpass.com.br / admin123';
      } else {
        el('loginEmail').value = 'yan@runpass.com.br';
        el('loginSenha').value = '123456';
        el('demoHint').textContent = 'Corredor: yan@runpass.com.br / 123456';
      }
    });
  });

  el('loginForm').addEventListener('submit', async (evento) => {
    evento.preventDefault();
    try {
      const sessao = await api('/api/auth/login', {
        method: 'POST',
        body: JSON.stringify({ email: el('loginEmail').value, senha: el('loginSenha').value })
      });
      const usuario = sessao.usuario;
      showToast(`Bem-vindo, ${usuario.nome}.`);
      await entrarComo(usuario, sessao.token);
    } catch (erro) {
      showToast(erro.message, 'error');
    }
  });

  el('registerForm').addEventListener('submit', async (evento) => {
    evento.preventDefault();
    try {
      await api('/api/usuarios', {
        method: 'POST',
        body: JSON.stringify({
          nome: el('regNome').value,
          email: el('regEmail').value,
          senha: el('regSenha').value,
          telefone: el('regTelefone').value,
          cidade: el('regCidade').value,
          clubeAssessoria: el('regClube').value,
          tamanhoCamiseta: el('regCamiseta').value
        })
      });
      const sessao = await api('/api/auth/login', {
        method: 'POST',
        body: JSON.stringify({ email: el('regEmail').value, senha: el('regSenha').value })
      });
      showToast('Conta criada. Bom treino!');
      await entrarComo(sessao.usuario, sessao.token);
    } catch (erro) {
      showToast(erro.message, 'error');
    }
  });

  document.querySelectorAll('.nav-btn').forEach((botao) => {
    botao.addEventListener('click', () => irPara(botao.dataset.view));
  });

  el('btnSair').addEventListener('click', sair);

  document.querySelectorAll('.chip').forEach((chip) => {
    chip.addEventListener('click', () => {
      document.querySelectorAll('.chip').forEach((c) => c.classList.toggle('active', c === chip));
      state.filtros.categoria = chip.dataset.cat;
      carregarDados().catch((erro) => showToast(erro.message, 'error'));
    });
  });

  el('filtroModalidade').addEventListener('change', (evento) => {
    state.filtros.modalidade = evento.target.value;
    carregarDados().catch((erro) => showToast(erro.message, 'error'));
  });

  el('filtroStatus').addEventListener('change', (evento) => {
    state.filtros.status = evento.target.value;
    carregarDados().catch((erro) => showToast(erro.message, 'error'));
  });

  el('filtroDistancia').addEventListener('change', (evento) => {
    state.filtros.distancia = evento.target.value;
    carregarDados().catch((erro) => showToast(erro.message, 'error'));
  });

  let timerBusca;
  el('buscaInput').addEventListener('input', (evento) => {
    clearTimeout(timerBusca);
    timerBusca = setTimeout(() => {
      state.filtros.busca = evento.target.value;
      carregarDados().catch((erro) => showToast(erro.message, 'error'));
    }, 260);
  });

  el('btnLimparFiltros').addEventListener('click', () => {
    state.filtros = { categoria: 'TODAS', modalidade: 'TODAS', status: 'TODOS', distancia: 'TODAS', busca: '' };
    el('buscaInput').value = '';
    el('filtroModalidade').value = 'TODAS';
    el('filtroStatus').value = 'TODOS';
    el('filtroDistancia').value = 'TODAS';
    document.querySelectorAll('.chip').forEach((c) => c.classList.toggle('active', c.dataset.cat === 'TODAS'));
    carregarDados().catch((erro) => showToast(erro.message, 'error'));
  });

  el('formPerfil').addEventListener('submit', async (evento) => {
    evento.preventDefault();
    try {
      const atualizado = await api('/api/usuarios/perfil', {
        method: 'POST',
        body: JSON.stringify({
          usuarioId: state.usuario.id,
          nome: el('perfilNome').value,
          telefone: el('perfilTelefone').value,
          cidade: el('perfilCidade').value,
          clubeAssessoria: el('perfilClube').value,
          tamanhoCamiseta: el('perfilCamiseta').value
        })
      });
      state.usuario = atualizado;
      preencherPerfil();
      atualizarSessao();
      showToast('Dados pessoais atualizados.');
    } catch (erro) {
      showToast(erro.message, 'error');
    }
  });

  el('formEmail').addEventListener('submit', async (evento) => {
    evento.preventDefault();
    try {
      const atualizado = await api('/api/usuarios/email', {
        method: 'POST',
        body: JSON.stringify({
          usuarioId: state.usuario.id,
          emailPrincipal: el('emailPrincipal').value,
          emailNotificacoes: el('emailNotificacoes').value,
          notifPreAcesso: el('notifPreAcesso').checked,
          notifConfirmacao: el('notifConfirmacao').checked,
          notifLembrete: el('notifLembrete').checked
        })
      });
      state.usuario = atualizado;
      preencherPerfil();
      atualizarSessao();
      showToast('Configurações de e-mail salvas.');
    } catch (erro) {
      showToast(erro.message, 'error');
    }
  });

  el('btnTesteEmail').addEventListener('click', async () => {
    try {
      const enviado = await api('/api/emails/teste', {
        method: 'POST',
        body: JSON.stringify({ usuarioId: state.usuario.id })
      });
      state.emails.unshift(enviado);
      renderEmails();
      showToast(`E-mail de teste registrado para ${enviado.destinatario}.`);
    } catch (erro) {
      showToast(erro.message, 'error');
    }
  });

  el('formSenha').addEventListener('submit', async (evento) => {
    evento.preventDefault();
    try {
      await api('/api/usuarios/senha', {
        method: 'POST',
        body: JSON.stringify({
          usuarioId: state.usuario.id,
          senhaAtual: el('senhaAtual').value,
          novaSenha: el('novaSenha').value
        })
      });
      el('senhaAtual').value = '';
      el('novaSenha').value = '';
      showToast('Senha alterada.');
    } catch (erro) {
      showToast(erro.message, 'error');
    }
  });

  el('btnNovoPagamento').addEventListener('click', abrirNovoPagamento);
  el('btnNovaCorrida').addEventListener('click', abrirNovaCorrida);
  el('modalClose').addEventListener('click', fecharModal);
  el('modalBackdrop').addEventListener('click', (evento) => {
    if (evento.target === el('modalBackdrop')) fecharModal();
  });

  document.addEventListener('keydown', (evento) => {
    if (evento.key === 'Escape') fecharModal();
  });

  setInterval(atualizarCountdowns, 1000);
}

async function iniciar() {
  registrarEventos();
  const banco = await verificarBanco();
  if (!banco) {
    showToast('MySQL desconectado. Inicie o servidor e importe database/schema.sql.', 'error');
    return;
  }
  const token = localStorage.getItem('runpass.token');
  if (!token) return;
  try {
    const usuario = await api('/api/auth/sessao');
    await entrarComo(usuario, token);
  } catch (erro) {
    localStorage.removeItem('runpass.token');
  }
}

iniciar();
