const state = {
  usuarios: [],
  usuarioAtualId: null,
  competicoes: [],
  desejos: [],
  inscricoes: [],
  filtroCategoria: 'TODAS',
  filtroModalidade: 'TODAS',
  filtroStatus: 'TODOS',
  busca: '',
  abaAtiva: 'explorar'
};

const el = {
  dbPill: document.getElementById('dbStatusPill'),
  dbText: document.getElementById('dbStatusText'),
  usuarioSelect: document.getElementById('usuarioSelect'),
  userAccessBadge: document.getElementById('userAccessBadge'),
  kpiTotal: document.getElementById('kpiTotal'),
  kpiPreAcesso: document.getElementById('kpiPreAcesso'),
  kpiDesejos: document.getElementById('kpiDesejos'),
  kpiPasses: document.getElementById('kpiPasses'),
  countExplorar: document.getElementById('countExplorar'),
  countDesejos: document.getElementById('countDesejos'),
  countReservas: document.getElementById('countReservas'),
  buscaInput: document.getElementById('buscaInput'),
  filtroModalidade: document.getElementById('filtroModalidade'),
  filtroStatus: document.getElementById('filtroStatus'),
  gridCompeticoes: document.getElementById('gridCompeticoes'),
  gridDesejos: document.getElementById('gridDesejos'),
  gridReservas: document.getElementById('gridReservas'),
  modalBackdrop: document.getElementById('modalBackdrop'),
  modalTitle: document.getElementById('modalTitle'),
  modalBody: document.getElementById('modalBody'),
  toastContainer: document.getElementById('toastContainer')
};

async function api(url, options = {}) {
  const response = await fetch(url, {
    headers: { 'Content-Type': 'application/json' },
    ...options
  });
  const data = await response.json().catch(() => ({}));
  if (!response.ok) {
    throw new Error(data.erro || 'Erro ao comunicar com o servidor Java.');
  }
  return data;
}

function showToast(message, type = 'success') {
  const toast = document.createElement('div');
  toast.className = `toast ${type}`;
  toast.textContent = message;
  el.toastContainer.appendChild(toast);
  setTimeout(() => toast.remove(), 4000);
}

function escapeHtml(text) {
  const div = document.createElement('div');
  div.textContent = text == null ? '' : String(text);
  return div.innerHTML;
}

function formatDate(iso) {
  if (!iso) return 'A definir';
  const dt = new Date(iso);
  if (Number.isNaN(dt.getTime())) return iso;
  return dt.toLocaleString('pt-BR', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  });
}

function formatCurrency(val) {
  const num = Number(val || 0);
  if (num <= 0) return 'Gratuito';
  return num.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });
}

function getUsuarioAtual() {
  return state.usuarios.find((u) => u.id === state.usuarioAtualId) || null;
}

function formatStatusCompeticao(status) {
  switch (status) {
    case 'PRE_ACESSO':
      return { label: 'Pré-Acesso', cls: 'badge-pre' };
    case 'INSCRICOES_ABERTAS':
      return { label: 'Abertas', cls: 'badge-open' };
    case 'LOTADA':
      return { label: 'Lotada', cls: 'badge-full' };
    default:
      return { label: status, cls: 'badge-mod' };
  }
}

function formatStatusInscricao(status) {
  switch (status) {
    case 'PRE_RESERVADA':
      return { label: 'Pré-Reserva Garantida', cls: 'badge-pre' };
    case 'CONFIRMADA':
      return { label: 'Inscrição Confirmada', cls: 'badge-open' };
    case 'LISTA_ESPERA':
      return { label: 'Lista de Espera', cls: 'badge-cat' };
    case 'CANCELADA':
      return { label: 'Cancelada', cls: 'badge-full' };
    default:
      return { label: status, cls: 'badge-mod' };
  }
}

async function verificarHealth() {
  try {
    const res = await api('/api/health');
    if (res.bancoConectado) {
      el.dbPill.className = 'db-pill online';
      el.dbText.textContent = 'MySQL Conectado';
      return true;
    }
  } catch (err) {
  }
  el.dbPill.className = 'db-pill offline';
  el.dbText.textContent = 'Aguardando MySQL';
  return false;
}

async function carregarUsuarios() {
  state.usuarios = await api('/api/usuarios');
  if (!state.usuarioAtualId && state.usuarios.length > 0) {
    state.usuarioAtualId = state.usuarios[0].id;
  }
  renderUsuariosSelect();
}

function renderUsuariosSelect() {
  el.usuarioSelect.innerHTML = '';
  state.usuarios.forEach((u) => {
    const opt = document.createElement('option');
    opt.value = u.id;
    opt.textContent = `${u.nome} (${u.nivelAcesso})`;
    if (u.id === state.usuarioAtualId) {
      opt.selected = true;
    }
    el.usuarioSelect.appendChild(opt);
  });

  const atual = getUsuarioAtual();
  if (atual) {
    const modo = atual.podeAcessarPreVenda
      ? 'Pré-Acesso VIP Liberado (Reserva + Confirmação Imediata)'
      : 'Participante Padrão (Pré-Reserva no Pré-Acesso)';
    el.userAccessBadge.textContent = `${atual.nome} • ${atual.organizacao} • ${modo}`;
  }
}

async function carregarTudo() {
  const params = new URLSearchParams();
  if (state.usuarioAtualId) params.set('usuarioId', state.usuarioAtualId);
  if (state.filtroCategoria !== 'TODAS') params.set('categoria', state.filtroCategoria);
  if (state.filtroModalidade !== 'TODAS') params.set('modalidade', state.filtroModalidade);
  if (state.filtroStatus !== 'TODOS') params.set('status', state.filtroStatus);
  if (state.busca.trim()) params.set('busca', state.busca.trim());

  const [competicoes, desejos, inscricoes] = await Promise.all([
    api(`/api/competicoes?${params.toString()}`),
    state.usuarioAtualId ? api(`/api/desejos?usuarioId=${state.usuarioAtualId}`) : Promise.resolve([]),
    state.usuarioAtualId ? api(`/api/inscricoes?usuarioId=${state.usuarioAtualId}`) : Promise.resolve([])
  ]);

  state.competicoes = competicoes;
  state.desejos = desejos;
  state.inscricoes = inscricoes;

  atualizarKpis();
  renderCompeticoes();
  renderDesejos();
  renderReservas();
}

function atualizarKpis() {
  const preAcessoCount = state.competicoes.filter((c) => c.status === 'PRE_ACESSO').length;
  const ativosCount = state.inscricoes.filter((i) => i.status !== 'CANCELADA').length;

  el.kpiTotal.textContent = state.competicoes.length;
  el.kpiPreAcesso.textContent = preAcessoCount;
  el.kpiDesejos.textContent = state.desejos.length;
  el.kpiPasses.textContent = ativosCount;

  el.countExplorar.textContent = state.competicoes.length;
  el.countDesejos.textContent = state.desejos.length;
  el.countReservas.textContent = state.inscricoes.length;
}

function renderCompeticoes() {
  if (state.competicoes.length === 0) {
    el.gridCompeticoes.innerHTML = `
      <div class="empty-state">
        <strong>Nenhuma competição encontrada</strong>
        Ajuste os filtros acima ou cadastre uma nova competição no botão "+ Nova Competição".
      </div>
    `;
    return;
  }

  el.gridCompeticoes.innerHTML = state.competicoes.map((c) => {
    const statusInfo = formatStatusCompeticao(c.status);
    const pct = Math.min(100, Math.round((c.vagasReservadas / Math.max(1, c.vagasTotais)) * 100));
    const fillClass = pct >= 100 ? 'full' : pct >= 75 ? 'warn' : '';
    const ativa = c.inscricaoAtiva;
    const wishClass = c.naListaDesejos ? 'active' : '';
    const wishIcon = c.naListaDesejos ? '&#9829;' : '&#9825;';
    const countdownHtml = c.status === 'PRE_ACESSO' && c.fimPreAcesso
      ? `<div class="countdown-chip" data-countdown="${escapeHtml(c.fimPreAcesso)}">Calculando janela de pré-acesso...</div>`
      : '';

    let actionButtons = '';
    if (ativa) {
      const insInfo = formatStatusInscricao(ativa.status);
      actionButtons = `
        <button class="btn btn-success btn-sm" onclick="irParaReservas()" type="button">
          ${escapeHtml(insInfo.label)} (${escapeHtml(ativa.codigoReserva)})
        </button>
      `;
    } else if (c.status === 'LOTADA' || !c.possuiVagas) {
      actionButtons = `
        <button class="btn btn-ghost btn-sm" onclick="abrirModalReserva(${c.id}, 'PRE_ACESSO')" type="button">
          Entrar na Lista de Espera
        </button>
      `;
    } else {
      actionButtons = `
        <button class="btn btn-accent btn-sm" onclick="abrirModalReserva(${c.id}, 'PRE_ACESSO')" type="button">
          Reservar Pré-Acesso
        </button>
        <button class="btn btn-primary btn-sm" onclick="abrirModalReserva(${c.id}, 'DIRETA')" type="button">
          Já Reservar Vaga
        </button>
      `;
    }

    return `
      <article class="comp-card">
        <div class="comp-top">
          <div class="badges-row">
            <span class="badge ${statusInfo.cls}">${escapeHtml(statusInfo.label)}</span>
            <span class="badge badge-cat">${escapeHtml(c.categoria)}</span>
            <span class="badge badge-mod">${escapeHtml(c.modalidade)}</span>
          </div>
          <button
            class="wish-toggle ${wishClass}"
            title="${c.naListaDesejos ? 'Gerenciar nos desejados' : 'Adicionar às competições desejadas'}"
            onclick="toggleDesejo(${c.id}, ${Boolean(c.naListaDesejos)})"
            type="button"
          >${wishIcon}</button>
        </div>

        <h3 class="comp-title">${escapeHtml(c.titulo)}</h3>
        <p class="comp-desc">${escapeHtml(c.descricao)}</p>

        <div class="comp-meta">
          <div class="meta-line"><span>Acesso</span><strong>${escapeHtml(c.localOuPlataforma)}</strong></div>
          <div class="meta-line"><span>Data</span><strong>${escapeHtml(formatDate(c.dataEvento))}</strong></div>
          <div class="meta-line"><span>Taxa</span><strong>${escapeHtml(formatCurrency(c.taxaInscricao))}</strong></div>
        </div>

        ${countdownHtml}

        <div class="capacity-box">
          <div class="capacity-header">
            <span>Vagas ocupadas: ${c.vagasReservadas}/${c.vagasTotais}</span>
            <span>${c.vagasRestantes} restantes</span>
          </div>
          <div class="progress-track">
            <div class="progress-fill ${fillClass}" style="width: ${pct}%"></div>
          </div>
        </div>

        <div class="card-actions">
          ${actionButtons}
          <button class="btn btn-ghost btn-sm" onclick="abrirDetalhes(${c.id})" type="button">Detalhes</button>
        </div>
      </article>
    `;
  }).join('');

  atualizarCountdowns();
}

function renderDesejos() {
  if (state.desejos.length === 0) {
    el.gridDesejos.innerHTML = `
      <div class="empty-state">
        <strong>Sua lista de desejadas está vazia</strong>
        Clique no coração em qualquer competição para listar suas competições desejadas e definir prioridades.
      </div>
    `;
    return;
  }

  el.gridDesejos.innerHTML = state.desejos.map((d) => {
    const c = d.competicao;
    const statusInfo = formatStatusCompeticao(c.status);
    return `
      <article class="comp-card">
        <div class="comp-top">
          <div class="badges-row">
            <span class="badge badge-cat">Prioridade ${escapeHtml(d.prioridade)}</span>
            <span class="badge ${statusInfo.cls}">${escapeHtml(statusInfo.label)}</span>
          </div>
          <button class="btn btn-danger btn-sm" onclick="removerDesejo(${c.id})" type="button">Remover</button>
        </div>

        <h3 class="comp-title">${escapeHtml(c.titulo)}</h3>
        <p class="comp-desc">${escapeHtml(d.observacao || c.descricao)}</p>

        <div class="comp-meta">
          <div class="meta-line"><span>Modalidade</span><strong>${escapeHtml(c.resumoAcesso)}</strong></div>
          <div class="meta-line"><span>Data</span><strong>${escapeHtml(formatDate(c.dataEvento))}</strong></div>
          <div class="meta-line"><span>Vagas restantes</span><strong>${c.vagasRestantes} de ${c.vagasTotais}</strong></div>
        </div>

        <div class="card-actions">
          <button class="btn btn-accent btn-sm" onclick="abrirModalReserva(${c.id}, 'PRE_ACESSO')" type="button">
            Reservar Pré-Acesso
          </button>
          <button class="btn btn-primary btn-sm" onclick="abrirModalReserva(${c.id}, 'DIRETA')" type="button">
            Já Reservar
          </button>
        </div>
      </article>
    `;
  }).join('');
}

function renderReservas() {
  if (state.inscricoes.length === 0) {
    el.gridReservas.innerHTML = `
      <div class="empty-state">
        <strong>Nenhuma reserva registrada ainda</strong>
        Escolha uma competição para reservar seu pré-acesso ou confirmar sua inscrição imediata.
      </div>
    `;
    return;
  }

  el.gridReservas.innerHTML = state.inscricoes.map((ins) => {
    const c = ins.competicao;
    const statusInfo = formatStatusInscricao(ins.status);
    const podeConfirmar = ins.status === 'PRE_RESERVADA';
    const podeCancelar = ins.status !== 'CANCELADA';

    return `
      <article class="ticket-card">
        <div class="ticket-head">
          <div>
            <span class="badge ${statusInfo.cls}">${escapeHtml(statusInfo.label)}</span>
            <h3 class="comp-title" style="margin-top: 8px;">${escapeHtml(c.titulo)}</h3>
          </div>
          <span class="badge badge-mod">${escapeHtml(ins.tipoReserva)}</span>
        </div>

        <div class="ticket-divider"></div>

        <div class="ticket-body">
          <div class="ticket-code">${escapeHtml(ins.codigoReserva)}</div>

          <div class="comp-meta">
            <div class="meta-line"><span>Acesso</span><strong>${escapeHtml(c.resumoAcesso)}</strong></div>
            <div class="meta-line"><span>Evento</span><strong>${escapeHtml(formatDate(c.dataEvento))}</strong></div>
            <div class="meta-line"><span>Registrado em</span><strong>${escapeHtml(formatDate(ins.criadoEm))}</strong></div>
            ${ins.expiraEm ? `<div class="meta-line"><span>Confirmar até</span><strong>${escapeHtml(formatDate(ins.expiraEm))}</strong></div>` : ''}
            ${ins.observacao ? `<div class="meta-line"><span>Obs.</span><strong>${escapeHtml(ins.observacao)}</strong></div>` : ''}
          </div>

          <div class="card-actions">
            ${podeConfirmar ? `<button class="btn btn-success btn-sm" onclick="confirmarReserva(${ins.id})" type="button">Confirmar Vaga</button>` : ''}
            ${podeCancelar ? `<button class="btn btn-danger btn-sm" onclick="cancelarReserva(${ins.id})" type="button">Cancelar</button>` : ''}
          </div>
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
    node.textContent = `Pré-acesso encerra em ${dias}d ${String(horas).padStart(2, '0')}h ${String(mins).padStart(2, '0')}m ${String(segs).padStart(2, '0')}s`;
  });
}

function abrirModal(titulo, html) {
  el.modalTitle.textContent = titulo;
  el.modalBody.innerHTML = html;
  el.modalBackdrop.classList.add('open');
}

function fecharModal() {
  el.modalBackdrop.classList.remove('open');
}

window.irParaReservas = function () {
  ativarAba('reservas');
};

window.toggleDesejo = function (competicaoId, jaEstaNaLista) {
  if (jaEstaNaLista) {
    removerDesejo(competicaoId);
    return;
  }
  const c = state.competicoes.find((item) => item.id === competicaoId);
  abrirModal(`Salvar em Desejadas`, `
    <p style="color: var(--text-muted); font-size: 0.9rem;">
      Competição: <strong style="color: var(--text);">${escapeHtml(c ? c.titulo : '')}</strong>
    </p>
    <form id="formDesejo" style="display: grid; gap: 12px;">
      <div class="form-field">
        <label for="desejoPrioridade">Prioridade</label>
        <select id="desejoPrioridade">
          <option value="ALTA">Alta Prioridade</option>
          <option value="MEDIA" selected>Média Prioridade</option>
          <option value="BAIXA">Baixa Prioridade</option>
        </select>
      </div>
      <div class="form-field">
        <label for="desejoObs">Observação pessoal</label>
        <input id="desejoObs" type="text" placeholder="Ex.: Montar equipe com colegas da turma">
      </div>
      <button class="btn btn-primary" type="submit">Adicionar à Lista de Desejadas</button>
    </form>
  `);

  document.getElementById('formDesejo').onsubmit = async (e) => {
    e.preventDefault();
    try {
      await api('/api/desejos', {
        method: 'POST',
        body: JSON.stringify({
          usuarioId: state.usuarioAtualId,
          competicaoId,
          prioridade: document.getElementById('desejoPrioridade').value,
          observacao: document.getElementById('desejoObs').value
        })
      });
      fecharModal();
      showToast('Competição adicionada à sua lista de desejadas.');
      await carregarTudo();
    } catch (err) {
      showToast(err.message, 'error');
    }
  };
};

window.removerDesejo = async function (competicaoId) {
  try {
    await api(`/api/desejos?usuarioId=${state.usuarioAtualId}&competicaoId=${competicaoId}`, {
      method: 'DELETE'
    });
    showToast('Competição removida da lista de desejadas.');
    await carregarTudo();
  } catch (err) {
    showToast(err.message, 'error');
  }
};

window.abrirModalReserva = function (competicaoId, tipoInicial) {
  const c = state.competicoes.find((item) => item.id === competicaoId)
    || (state.desejos.find((d) => d.competicaoId === competicaoId) || {}).competicao;
  if (!c) return;

  abrirModal('Reservar Vaga na Competição', `
    <div class="comp-meta">
      <div class="meta-line"><span>Competição</span><strong>${escapeHtml(c.titulo)}</strong></div>
      <div class="meta-line"><span>Acesso</span><strong>${escapeHtml(c.resumoAcesso)}</strong></div>
      <div class="meta-line"><span>Vagas restantes</span><strong>${c.vagasRestantes} de ${c.vagasTotais}</strong></div>
      <div class="meta-line"><span>Taxa</span><strong>${escapeHtml(formatCurrency(c.taxaInscricao))}</strong></div>
    </div>
    <form id="formReserva" style="display: grid; gap: 12px;">
      <div class="form-field">
        <label for="reservaTipo">Modalidade de Reserva</label>
        <select id="reservaTipo">
          <option value="PRE_ACESSO" ${tipoInicial === 'PRE_ACESSO' ? 'selected' : ''}>Pré-Acesso (Pré-reserva com prazo de confirmação)</option>
          <option value="DIRETA" ${tipoInicial === 'DIRETA' ? 'selected' : ''}>Já Reservar / Confirmação Direta</option>
        </select>
      </div>
      <div class="form-field">
        <label for="reservaObs">Observação / Nome da Equipe (opcional)</label>
        <input id="reservaObs" type="text" placeholder="Ex.: Participação individual ou equipe ADS-2026">
      </div>
      <button class="btn btn-primary" type="submit">Confirmar Solicitação</button>
    </form>
  `);

  document.getElementById('formReserva').onsubmit = async (e) => {
    e.preventDefault();
    try {
      const criada = await api('/api/inscricoes/reservar', {
        method: 'POST',
        body: JSON.stringify({
          usuarioId: state.usuarioAtualId,
          competicaoId,
          tipoReserva: document.getElementById('reservaTipo').value,
          observacao: document.getElementById('reservaObs').value
        })
      });
      fecharModal();
      showToast(`Solicitação registrada! Código: ${criada.codigoReserva}`);
      await carregarTudo();
      ativarAba('reservas');
    } catch (err) {
      showToast(err.message, 'error');
    }
  };
};

window.confirmarReserva = async function (inscricaoId) {
  try {
    const res = await api('/api/inscricoes/confirmar', {
      method: 'POST',
      body: JSON.stringify({ inscricaoId, usuarioId: state.usuarioAtualId })
    });
    showToast(`Vaga confirmada definitivamente (${res.codigoReserva}).`);
    await carregarTudo();
  } catch (err) {
    showToast(err.message, 'error');
  }
};

window.cancelarReserva = async function (inscricaoId) {
  try {
    await api('/api/inscricoes/cancelar', {
      method: 'POST',
      body: JSON.stringify({ inscricaoId, usuarioId: state.usuarioAtualId })
    });
    showToast('Reserva cancelada e vaga devolvida ao sistema.');
    await carregarTudo();
  } catch (err) {
    showToast(err.message, 'error');
  }
};

window.abrirDetalhes = function (competicaoId) {
  const c = state.competicoes.find((item) => item.id === competicaoId);
  if (!c) return;
  const statusInfo = formatStatusCompeticao(c.status);
  abrirModal(c.titulo, `
    <div class="badges-row">
      <span class="badge ${statusInfo.cls}">${escapeHtml(statusInfo.label)}</span>
      <span class="badge badge-cat">${escapeHtml(c.categoria)}</span>
      <span class="badge badge-mod">${escapeHtml(c.modalidade)}</span>
    </div>
    <p style="color: #cbd5e1; font-size: 0.94rem;">${escapeHtml(c.descricao)}</p>
    <div class="comp-meta">
      <div class="meta-line"><span>Organizador</span><strong>${escapeHtml(c.organizador)}</strong></div>
      <div class="meta-line"><span>Acesso</span><strong>${escapeHtml(c.resumoAcesso)}</strong></div>
      <div class="meta-line"><span>Início Pré-Acesso</span><strong>${escapeHtml(formatDate(c.inicioPreAcesso))}</strong></div>
      <div class="meta-line"><span>Fim Pré-Acesso</span><strong>${escapeHtml(formatDate(c.fimPreAcesso))}</strong></div>
      <div class="meta-line"><span>Data do Evento</span><strong>${escapeHtml(formatDate(c.dataEvento))}</strong></div>
      <div class="meta-line"><span>Vagas</span><strong>${c.vagasRestantes} livres de ${c.vagasTotais}</strong></div>
      <div class="meta-line"><span>Taxa</span><strong>${escapeHtml(formatCurrency(c.taxaInscricao))}</strong></div>
    </div>
  `);
};

function abrirModalNovoUsuario() {
  abrirModal('Cadastrar Novo Participante', `
    <form id="formUsuario" style="display: grid; gap: 12px;">
      <div class="form-field">
        <label for="usrNome">Nome completo</label>
        <input id="usrNome" type="text" required placeholder="Ex.: João Pedro">
      </div>
      <div class="form-field">
        <label for="usrEmail">E-mail</label>
        <input id="usrEmail" type="email" required placeholder="joao@faculdade.edu.br">
      </div>
      <div class="form-row">
        <div class="form-field">
          <label for="usrOrg">Turma / Equipe</label>
          <input id="usrOrg" type="text" placeholder="ADS 2026.2">
        </div>
        <div class="form-field">
          <label for="usrNivel">Nível de Acesso</label>
          <select id="usrNivel">
            <option value="VIP_PRE_ACESSO">VIP Pré-Acesso</option>
            <option value="PARTICIPANTE">Participante Padrão</option>
            <option value="ORGANIZADOR">Organizador</option>
          </select>
        </div>
      </div>
      <button class="btn btn-primary" type="submit">Criar e Selecionar Perfil</button>
    </form>
  `);

  document.getElementById('formUsuario').onsubmit = async (e) => {
    e.preventDefault();
    try {
      const criado = await api('/api/usuarios', {
        method: 'POST',
        body: JSON.stringify({
          nome: document.getElementById('usrNome').value,
          email: document.getElementById('usrEmail').value,
          organizacao: document.getElementById('usrOrg').value,
          nivelAcesso: document.getElementById('usrNivel').value
        })
      });
      state.usuarioAtualId = criado.id;
      fecharModal();
      showToast(`Perfil ${criado.nome} criado e selecionado.`);
      await carregarUsuarios();
      await carregarTudo();
    } catch (err) {
      showToast(err.message, 'error');
    }
  };
}

function abrirModalNovaCompeticao() {
  const agoraMais30 = new Date(Date.now() + 30 * 86400000).toISOString().slice(0, 16);
  const agora = new Date().toISOString().slice(0, 16);
  const fimPre = new Date(Date.now() + 14 * 86400000).toISOString().slice(0, 16);

  abrirModal('Cadastrar Nova Competição', `
    <form id="formCompeticao" style="display: grid; gap: 12px;">
      <div class="form-field">
        <label for="compTitulo">Título</label>
        <input id="compTitulo" type="text" required placeholder="Ex.: Torneio Acadêmico de Java POO">
      </div>
      <div class="form-row">
        <div class="form-field">
          <label for="compCategoria">Categoria</label>
          <select id="compCategoria">
            <option value="PROGRAMACAO">Programação</option>
            <option value="ESPORTS">E-Sports</option>
            <option value="HACKATHON">Hackathon</option>
            <option value="ROBOTICA">Robótica</option>
            <option value="XADREZ">Xadrez</option>
          </select>
        </div>
        <div class="form-field">
          <label for="compModalidade">Modalidade</label>
          <select id="compModalidade">
            <option value="PRESENCIAL">Presencial</option>
            <option value="ONLINE">Online</option>
          </select>
        </div>
      </div>
      <div class="form-row">
        <div class="form-field">
          <label for="compLocal">Local ou Plataforma</label>
          <input id="compLocal" type="text" required placeholder="Auditório / Discord">
        </div>
        <div class="form-field">
          <label for="compDetalhe">Sala / Servidor</label>
          <input id="compDetalhe" type="text" required placeholder="Lab 03 / Servidor BR">
        </div>
      </div>
      <div class="form-field">
        <label for="compDesc">Descrição</label>
        <textarea id="compDesc" rows="2" required placeholder="Resumo das regras e objetivos..."></textarea>
      </div>
      <div class="form-row">
        <div class="form-field">
          <label for="compData">Data do Evento</label>
          <input id="compData" type="datetime-local" value="${agoraMais30}" required>
        </div>
        <div class="form-field">
          <label for="compStatus">Fase Atual</label>
          <select id="compStatus">
            <option value="PRE_ACESSO">Pré-Acesso</option>
            <option value="INSCRICOES_ABERTAS">Inscrições Abertas</option>
          </select>
        </div>
      </div>
      <div class="form-row">
        <div class="form-field">
          <label for="compInicioPre">Início Pré-Acesso</label>
          <input id="compInicioPre" type="datetime-local" value="${agora}">
        </div>
        <div class="form-field">
          <label for="compFimPre">Fim Pré-Acesso</label>
          <input id="compFimPre" type="datetime-local" value="${fimPre}">
        </div>
      </div>
      <div class="form-row">
        <div class="form-field">
          <label for="compVagas">Vagas Totais</label>
          <input id="compVagas" type="number" min="1" value="30" required>
        </div>
        <div class="form-field">
          <label for="compTaxa">Taxa (R$)</label>
          <input id="compTaxa" type="number" min="0" step="0.01" value="0.00">
        </div>
      </div>
      <div class="form-field">
        <label for="compOrg">Organizador</label>
        <input id="compOrg" type="text" value="Coordenação ADS 2026.2">
      </div>
      <button class="btn btn-primary" type="submit">Publicar Competição</button>
    </form>
  `);

  document.getElementById('formCompeticao').onsubmit = async (e) => {
    e.preventDefault();
    try {
      await api('/api/competicoes', {
        method: 'POST',
        body: JSON.stringify({
          titulo: document.getElementById('compTitulo').value,
          categoria: document.getElementById('compCategoria').value,
          modalidade: document.getElementById('compModalidade').value,
          localOuPlataforma: document.getElementById('compLocal').value,
          detalheAcesso: document.getElementById('compDetalhe').value,
          descricao: document.getElementById('compDesc').value,
          dataEvento: document.getElementById('compData').value,
          inicioPreAcesso: document.getElementById('compInicioPre').value,
          fimPreAcesso: document.getElementById('compFimPre').value,
          vagasTotais: Number(document.getElementById('compVagas').value),
          taxaInscricao: Number(document.getElementById('compTaxa').value),
          status: document.getElementById('compStatus').value,
          organizador: document.getElementById('compOrg').value
        })
      });
      fecharModal();
      showToast('Nova competição publicada no MySQL.');
      await carregarTudo();
    } catch (err) {
      showToast(err.message, 'error');
    }
  };
}

function ativarAba(nome) {
  state.abaAtiva = nome;
  document.querySelectorAll('.tab-btn').forEach((btn) => {
    btn.classList.toggle('active', btn.dataset.tab === nome);
  });
  document.querySelectorAll('.tab-panel').forEach((panel) => {
    panel.classList.toggle('active', panel.id === `panel-${nome}`);
  });
}

function registrarEventos() {
  document.querySelectorAll('.tab-btn').forEach((btn) => {
    btn.addEventListener('click', () => ativarAba(btn.dataset.tab));
  });

  document.querySelectorAll('.chip').forEach((chip) => {
    chip.addEventListener('click', () => {
      document.querySelectorAll('.chip').forEach((c) => c.classList.remove('active'));
      chip.classList.add('active');
      state.filtroCategoria = chip.dataset.cat;
      carregarTudo().catch((err) => showToast(err.message, 'error'));
    });
  });

  el.usuarioSelect.addEventListener('change', (e) => {
    state.usuarioAtualId = Number(e.target.value);
    renderUsuariosSelect();
    carregarTudo().catch((err) => showToast(err.message, 'error'));
  });

  el.filtroModalidade.addEventListener('change', (e) => {
    state.filtroModalidade = e.target.value;
    carregarTudo().catch((err) => showToast(err.message, 'error'));
  });

  el.filtroStatus.addEventListener('change', (e) => {
    state.filtroStatus = e.target.value;
    carregarTudo().catch((err) => showToast(err.message, 'error'));
  });

  let buscaTimer;
  el.buscaInput.addEventListener('input', (e) => {
    clearTimeout(buscaTimer);
    buscaTimer = setTimeout(() => {
      state.busca = e.target.value;
      carregarTudo().catch((err) => showToast(err.message, 'error'));
    }, 250);
  });

  document.getElementById('btnNovoUsuario').addEventListener('click', abrirModalNovoUsuario);
  document.getElementById('btnNovaCompeticao').addEventListener('click', abrirModalNovaCompeticao);
  document.getElementById('modalClose').addEventListener('click', fecharModal);
  el.modalBackdrop.addEventListener('click', (e) => {
    if (e.target === el.modalBackdrop) fecharModal();
  });

  setInterval(atualizarCountdowns, 1000);
}

async function iniciar() {
  registrarEventos();
  const dbOk = await verificarHealth();
  if (!dbOk) {
    showToast('MySQL indisponível. Inicie o MySQL e importe database/schema.sql.', 'error');
    el.gridCompeticoes.innerHTML = `
      <div class="empty-state">
        <strong>Banco de dados MySQL não conectado</strong>
        Abra o MySQL Workbench, execute o script <code>database/schema.sql</code>, configure <code>config/database.properties</code> e recarregue esta página.
      </div>
    `;
    return;
  }
  try {
    await carregarUsuarios();
    await carregarTudo();
  } catch (err) {
    showToast(err.message, 'error');
  }
}

iniciar();
