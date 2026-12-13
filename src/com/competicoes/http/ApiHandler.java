package com.competicoes.http;

import com.competicoes.dao.ConexaoMySQL;
import com.competicoes.exception.PersistenciaException;
import com.competicoes.exception.RegraNegocioException;
import com.competicoes.model.Competicao;
import com.competicoes.model.Inscricao;
import com.competicoes.model.ItemListaDesejos;
import com.competicoes.model.MetodoPagamento;
import com.competicoes.model.NotificacaoEmail;
import com.competicoes.model.PrioridadeDesejo;
import com.competicoes.model.StatusCompeticao;
import com.competicoes.model.StatusInscricao;
import com.competicoes.model.TamanhoCamiseta;
import com.competicoes.model.TipoPagamento;
import com.competicoes.model.TipoReserva;
import com.competicoes.model.Usuario;
import com.competicoes.service.CompeticaoService;
import com.competicoes.service.InscricaoService;
import com.competicoes.service.ListaDesejosService;
import com.competicoes.service.LogEmailService;
import com.competicoes.service.MetodoPagamentoService;
import com.competicoes.service.UsuarioService;
import com.competicoes.util.JsonUtil;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.concurrent.ConcurrentHashMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ApiHandler implements HttpHandler {
    private final UsuarioService usuarioService;
    private final CompeticaoService competicaoService;
    private final ListaDesejosService listaDesejosService;
    private final InscricaoService inscricaoService;
    private final MetodoPagamentoService metodoPagamentoService;
    private final LogEmailService logEmailService;
    private final Map<String, Integer> sessoes = new ConcurrentHashMap<>();
    private final ThreadLocal<Usuario> usuarioDaRequisicao = new ThreadLocal<>();
    private final SecureRandom geradorSeguro = new SecureRandom();

    public ApiHandler(
            UsuarioService usuarioService,
            CompeticaoService competicaoService,
            ListaDesejosService listaDesejosService,
            InscricaoService inscricaoService,
            MetodoPagamentoService metodoPagamentoService,
            LogEmailService logEmailService
    ) {
        this.usuarioService = usuarioService;
        this.competicaoService = competicaoService;
        this.listaDesejosService = listaDesejosService;
        this.inscricaoService = inscricaoService;
        this.metodoPagamentoService = metodoPagamentoService;
        this.logEmailService = logEmailService;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        adicionarHeadersCors(exchange.getResponseHeaders());
        String method = exchange.getRequestMethod().toUpperCase();
        if ("OPTIONS".equals(method)) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        String path = exchange.getRequestURI().getPath();
        Map<String, String> query = parseQuery(exchange.getRequestURI().getRawQuery());

        try {
            if (!"GET".equals(method) || !"/api/health".equals(path)) {
                if (!("POST".equals(method) && ("/api/auth/login".equals(path) || "/api/usuarios".equals(path)))) {
                    usuarioDaRequisicao.set(autenticarRequisicao(exchange));
                }
            }
            if ("GET".equals(method) && "/api/health".equals(path)) {
                responderHealth(exchange);
                return;
            }
            if ("POST".equals(method) && "/api/auth/login".equals(path)) {
                login(exchange);
                return;
            }
            if ("GET".equals(method) && "/api/auth/sessao".equals(path)) {
                enviarJson(exchange, 200, usuarioParaMapa(usuarioDaRequisicao.get()));
                return;
            }
            if ("POST".equals(method) && "/api/auth/logout".equals(path)) {
                encerrarSessao(exchange);
                return;
            }
            if ("GET".equals(method) && "/api/usuarios".equals(path)) {
                exigirAdministrador();
                List<Map<String, Object>> payload = new ArrayList<>();
                for (Usuario u : usuarioService.listarTodos()) {
                    payload.add(usuarioParaMapa(u));
                }
                enviarJson(exchange, 200, payload);
                return;
            }
            if ("GET".equals(method) && "/api/usuarios/buscar".equals(path)) {
                int usuarioId = exigirIntQuery(query, "usuarioId");
                exigirMesmoUsuarioOuAdministrador(usuarioId);
                enviarJson(exchange, 200, usuarioParaMapa(usuarioService.buscarPorId(usuarioId)));
                return;
            }
            if ("POST".equals(method) && "/api/usuarios".equals(path)) {
                cadastrarUsuario(exchange);
                return;
            }
            if ("POST".equals(method) && "/api/usuarios/perfil".equals(path)) {
                atualizarPerfil(exchange);
                return;
            }
            if ("POST".equals(method) && "/api/usuarios/email".equals(path)) {
                atualizarEmail(exchange);
                return;
            }
            if ("POST".equals(method) && "/api/usuarios/senha".equals(path)) {
                alterarSenha(exchange);
                return;
            }
            if ("GET".equals(method) && "/api/emails".equals(path)) {
                listarEmails(exchange, query);
                return;
            }
            if ("POST".equals(method) && "/api/emails/teste".equals(path)) {
                testarEmail(exchange);
                return;
            }
            if ("GET".equals(method) && "/api/pagamentos".equals(path)) {
                listarPagamentos(exchange, query);
                return;
            }
            if ("POST".equals(method) && "/api/pagamentos".equals(path)) {
                criarPagamento(exchange);
                return;
            }
            if ("POST".equals(method) && "/api/pagamentos/principal".equals(path)) {
                definirPagamentoPrincipal(exchange);
                return;
            }
            if ("DELETE".equals(method) && "/api/pagamentos".equals(path)) {
                removerPagamento(exchange, query);
                return;
            }
            if ("GET".equals(method) && "/api/competicoes".equals(path)) {
                listarCompeticoes(exchange, query);
                return;
            }
            if ("POST".equals(method) && "/api/competicoes".equals(path)) {
                criarCompeticao(exchange);
                return;
            }
            if ("POST".equals(method) && "/api/competicoes/atualizar".equals(path)) {
                atualizarCompeticao(exchange);
                return;
            }
            if ("DELETE".equals(method) && "/api/competicoes".equals(path)) {
                excluirCompeticao(exchange, query);
                return;
            }
            if ("GET".equals(method) && "/api/desejos".equals(path)) {
                listarDesejos(exchange, query);
                return;
            }
            if ("POST".equals(method) && "/api/desejos".equals(path)) {
                salvarDesejo(exchange);
                return;
            }
            if ("DELETE".equals(method) && "/api/desejos".equals(path)) {
                removerDesejo(exchange, query);
                return;
            }
            if ("GET".equals(method) && "/api/inscricoes".equals(path)) {
                listarInscricoes(exchange, query);
                return;
            }
            if ("GET".equals(method) && "/api/inscricoes/competicao".equals(path)) {
                listarInscritos(exchange, query);
                return;
            }
            if ("POST".equals(method) && "/api/inscricoes/reservar".equals(path)) {
                reservar(exchange);
                return;
            }
            if ("POST".equals(method) && "/api/inscricoes/confirmar".equals(path)) {
                confirmarInscricao(exchange);
                return;
            }
            if ("POST".equals(method) && "/api/inscricoes/cancelar".equals(path)) {
                cancelarInscricao(exchange);
                return;
            }

            Map<String, Object> notFound = new LinkedHashMap<>();
            notFound.put("erro", "Rota não encontrada: " + path);
            enviarJson(exchange, 404, notFound);
        } catch (RegraNegocioException e) {
            Map<String, Object> erro = new LinkedHashMap<>();
            erro.put("erro", e.getMessage());
            enviarJson(exchange, e.getStatusHttp(), erro);
        } catch (PersistenciaException e) {
            Map<String, Object> erro = new LinkedHashMap<>();
            erro.put("erro", e.getMessage());
            enviarJson(exchange, 503, erro);
        } catch (Exception e) {
            Map<String, Object> erro = new LinkedHashMap<>();
            erro.put("erro", "Erro interno no servidor: " + e.getMessage());
            enviarJson(exchange, 500, erro);
        } finally {
            usuarioDaRequisicao.remove();
        }
    }

    private void responderHealth(HttpExchange exchange) throws IOException {
        boolean dbOk = ConexaoMySQL.getInstancia().testarConexao();
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("status", dbOk ? "ONLINE" : "SEM_BANCO");
        res.put("bancoConectado", dbOk);
        res.put("timestamp", LocalDateTime.now().toString());
        enviarJson(exchange, dbOk ? 200 : 503, res);
    }

    private void login(HttpExchange exchange) throws IOException {
        Map<String, Object> body = lerCorpoJson(exchange);
        Usuario usuario = usuarioService.autenticar(
                JsonUtil.asString(body, "email"),
                JsonUtil.asString(body, "senha")
        );
        byte[] bytes = new byte[32];
        geradorSeguro.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sessoes.put(token, usuario.getId());
        Map<String, Object> resposta = new LinkedHashMap<>();
        resposta.put("token", token);
        resposta.put("usuario", usuarioParaMapa(usuario));
        enviarJson(exchange, 200, resposta);
    }

    private Usuario autenticarRequisicao(HttpExchange exchange) {
        String autorizacao = exchange.getRequestHeaders().getFirst("Authorization");
        if (autorizacao == null || !autorizacao.startsWith("Bearer ")) {
            throw new RegraNegocioException("Faça login para continuar.", 401);
        }
        Integer usuarioId = sessoes.get(autorizacao.substring(7).trim());
        if (usuarioId == null) {
            throw new RegraNegocioException("Sua sessão expirou. Entre novamente.", 401);
        }
        return usuarioService.buscarPorId(usuarioId);
    }

    private void encerrarSessao(HttpExchange exchange) throws IOException {
        String autorizacao = exchange.getRequestHeaders().getFirst("Authorization");
        if (autorizacao != null && autorizacao.startsWith("Bearer ")) {
            sessoes.remove(autorizacao.substring(7).trim());
        }
        enviarJson(exchange, 200, Map.of("encerrada", true));
    }

    private void exigirMesmoUsuario(int usuarioId) {
        if (usuarioDaRequisicao.get().getId() != usuarioId) {
            throw new RegraNegocioException("Você não tem permissão para acessar esta conta.", 403);
        }
    }

    private void exigirMesmoUsuarioOuAdministrador(int usuarioId) {
        Usuario atual = usuarioDaRequisicao.get();
        if (atual.getId() != usuarioId && !atual.isAdministrador()) {
            throw new RegraNegocioException("Você não tem permissão para acessar esta conta.", 403);
        }
    }

    private void exigirAdministrador() {
        if (!usuarioDaRequisicao.get().isAdministrador()) {
            throw new RegraNegocioException("Acesso restrito a administradores.", 403);
        }
    }

    private void cadastrarUsuario(HttpExchange exchange) throws IOException {
        Map<String, Object> body = lerCorpoJson(exchange);
        Usuario criado = usuarioService.cadastrar(
                JsonUtil.asString(body, "nome"),
                JsonUtil.asString(body, "email"),
                JsonUtil.asString(body, "senha"),
                JsonUtil.asString(body, "telefone"),
                JsonUtil.asString(body, "cidade"),
                JsonUtil.asString(body, "clubeAssessoria"),
                parseEnumOpcional(TamanhoCamiseta.class, JsonUtil.asString(body, "tamanhoCamiseta"))
        );
        enviarJson(exchange, 201, usuarioParaMapa(criado));
    }

    private void atualizarPerfil(HttpExchange exchange) throws IOException {
        Map<String, Object> body = lerCorpoJson(exchange);
        int usuarioId = JsonUtil.asInt(body, "usuarioId", 0);
        exigirMesmoUsuario(usuarioId);
        Usuario atualizado = usuarioService.atualizarPerfil(
                usuarioId,
                JsonUtil.asString(body, "nome"),
                JsonUtil.asString(body, "telefone"),
                JsonUtil.asString(body, "cidade"),
                JsonUtil.asString(body, "clubeAssessoria"),
                parseEnumOpcional(TamanhoCamiseta.class, JsonUtil.asString(body, "tamanhoCamiseta"))
        );
        enviarJson(exchange, 200, usuarioParaMapa(atualizado));
    }

    private void atualizarEmail(HttpExchange exchange) throws IOException {
        Map<String, Object> body = lerCorpoJson(exchange);
        int usuarioId = JsonUtil.asInt(body, "usuarioId", 0);
        exigirMesmoUsuario(usuarioId);
        Usuario atualizado = usuarioService.atualizarConfigEmail(
                usuarioId,
                JsonUtil.asString(body, "emailPrincipal"),
                JsonUtil.asString(body, "emailNotificacoes"),
                asBoolean(body, "notifPreAcesso", true),
                asBoolean(body, "notifConfirmacao", true),
                asBoolean(body, "notifLembrete", true)
        );
        enviarJson(exchange, 200, usuarioParaMapa(atualizado));
    }

    private void alterarSenha(HttpExchange exchange) throws IOException {
        Map<String, Object> body = lerCorpoJson(exchange);
        int usuarioId = JsonUtil.asInt(body, "usuarioId", 0);
        exigirMesmoUsuario(usuarioId);
        usuarioService.alterarSenha(
                usuarioId,
                JsonUtil.asString(body, "senhaAtual"),
                JsonUtil.asString(body, "novaSenha")
        );
        Map<String, Object> ok = new LinkedHashMap<>();
        ok.put("alterada", true);
        enviarJson(exchange, 200, ok);
    }

    private void listarEmails(HttpExchange exchange, Map<String, String> query) throws IOException {
        int usuarioId = exigirIntQuery(query, "usuarioId");
        exigirMesmoUsuario(usuarioId);
        List<Map<String, Object>> payload = new ArrayList<>();
        for (NotificacaoEmail n : logEmailService.listarPorUsuario(usuarioId)) {
            payload.add(emailParaMapa(n));
        }
        enviarJson(exchange, 200, payload);
    }

    private void testarEmail(HttpExchange exchange) throws IOException {
        Map<String, Object> body = lerCorpoJson(exchange);
        int usuarioId = JsonUtil.asInt(body, "usuarioId", 0);
        exigirMesmoUsuario(usuarioId);
        NotificacaoEmail enviado = logEmailService.enviarTeste(usuarioId);
        enviarJson(exchange, 201, emailParaMapa(enviado));
    }

    private void listarPagamentos(HttpExchange exchange, Map<String, String> query) throws IOException {
        int usuarioId = exigirIntQuery(query, "usuarioId");
        exigirMesmoUsuario(usuarioId);
        List<Map<String, Object>> payload = new ArrayList<>();
        for (MetodoPagamento m : metodoPagamentoService.listarPorUsuario(usuarioId)) {
            payload.add(pagamentoParaMapa(m));
        }
        enviarJson(exchange, 200, payload);
    }

    private void criarPagamento(HttpExchange exchange) throws IOException {
        Map<String, Object> body = lerCorpoJson(exchange);
        int usuarioId = JsonUtil.asInt(body, "usuarioId", 0);
        exigirMesmoUsuario(usuarioId);
        MetodoPagamento criado = metodoPagamentoService.adicionar(
                usuarioId,
                parseEnumOpcional(TipoPagamento.class, JsonUtil.asString(body, "tipo")),
                JsonUtil.asString(body, "apelido"),
                JsonUtil.asString(body, "titular"),
                JsonUtil.asString(body, "numeroCartao"),
                JsonUtil.asString(body, "bandeira"),
                JsonUtil.asString(body, "chavePix"),
                asBoolean(body, "principal", false)
        );
        enviarJson(exchange, 201, pagamentoParaMapa(criado));
    }

    private void definirPagamentoPrincipal(HttpExchange exchange) throws IOException {
        Map<String, Object> body = lerCorpoJson(exchange);
        int usuarioId = JsonUtil.asInt(body, "usuarioId", 0);
        exigirMesmoUsuario(usuarioId);
        metodoPagamentoService.definirPrincipal(
                usuarioId,
                JsonUtil.asInt(body, "metodoId", 0)
        );
        Map<String, Object> ok = new LinkedHashMap<>();
        ok.put("atualizado", true);
        enviarJson(exchange, 200, ok);
    }

    private void removerPagamento(HttpExchange exchange, Map<String, String> query) throws IOException {
        int usuarioId = exigirIntQuery(query, "usuarioId");
        exigirMesmoUsuario(usuarioId);
        metodoPagamentoService.remover(
                usuarioId,
                exigirIntQuery(query, "metodoId")
        );
        Map<String, Object> ok = new LinkedHashMap<>();
        ok.put("removido", true);
        enviarJson(exchange, 200, ok);
    }

    private void listarCompeticoes(HttpExchange exchange, Map<String, String> query) throws IOException {
        String categoria = query.get("categoria");
        String modalidade = query.get("modalidade");
        String status = query.get("status");
        String distancia = query.get("distancia");
        String busca = query.get("busca");
        int usuarioId = parseIntSeguro(query.get("usuarioId"), 0);
        if (usuarioId > 0) exigirMesmoUsuario(usuarioId);

        List<Competicao> competicoes = competicaoService.listar(categoria, modalidade, status, distancia, busca);
        Map<Integer, ItemListaDesejos> mapaDesejos = new HashMap<>();
        Map<Integer, Inscricao> mapaInscricoes = new HashMap<>();

        if (usuarioId > 0) {
            for (ItemListaDesejos d : listaDesejosService.listarPorUsuario(usuarioId)) {
                mapaDesejos.put(d.getCompeticaoId(), d);
            }
            for (Inscricao ins : inscricaoService.listarPorUsuario(usuarioId)) {
                if (ins.getStatus() != StatusInscricao.CANCELADA) {
                    mapaInscricoes.put(ins.getCompeticaoId(), ins);
                }
            }
        }

        List<Map<String, Object>> payload = new ArrayList<>();
        for (Competicao c : competicoes) {
            Map<String, Object> item = competicaoParaMapa(c);
            ItemListaDesejos desejo = mapaDesejos.get(c.getId());
            Inscricao ins = mapaInscricoes.get(c.getId());
            item.put("naListaDesejos", desejo != null);
            item.put("prioridadeDesejo", desejo != null ? desejo.getPrioridade().name() : null);
            item.put("inscricaoAtiva", ins != null ? inscricaoResumoParaMapa(ins) : null);
            payload.add(item);
        }
        enviarJson(exchange, 200, payload);
    }

    private void criarCompeticao(HttpExchange exchange) throws IOException {
        Map<String, Object> body = lerCorpoJson(exchange);
        exigirAdministrador();
        int adminId = JsonUtil.asInt(body, "adminUsuarioId", 0);
        exigirMesmoUsuario(adminId);
        Competicao criada = competicaoService.criar(
                adminId,
                JsonUtil.asString(body, "titulo"),
                JsonUtil.asString(body, "distancia"),
                JsonUtil.asString(body, "categoria"),
                JsonUtil.asString(body, "modalidade"),
                JsonUtil.asString(body, "descricao"),
                JsonUtil.asString(body, "localOuPlataforma"),
                JsonUtil.asString(body, "detalheAcesso"),
                JsonUtil.asString(body, "cidade"),
                parseDataObrigatoria(JsonUtil.asString(body, "dataEvento"), "Data do evento inválida."),
                parseDataOpcional(JsonUtil.asString(body, "inicioPreAcesso")),
                parseDataOpcional(JsonUtil.asString(body, "fimPreAcesso")),
                JsonUtil.asInt(body, "vagasTotais", 0),
                JsonUtil.asBigDecimal(body, "taxaInscricao", BigDecimal.ZERO),
                parseEnumOpcional(StatusCompeticao.class, JsonUtil.asString(body, "status")),
                JsonUtil.asString(body, "organizador")
        );
        enviarJson(exchange, 201, competicaoParaMapa(criada));
    }

    private void atualizarCompeticao(HttpExchange exchange) throws IOException {
        Map<String, Object> body = lerCorpoJson(exchange);
        exigirAdministrador();
        int adminId = JsonUtil.asInt(body, "adminUsuarioId", 0);
        exigirMesmoUsuario(adminId);
        Competicao atualizada = competicaoService.atualizar(
                adminId,
                JsonUtil.asInt(body, "competicaoId", 0),
                JsonUtil.asString(body, "titulo"),
                JsonUtil.asString(body, "distancia"),
                JsonUtil.asString(body, "categoria"),
                JsonUtil.asString(body, "modalidade"),
                JsonUtil.asString(body, "descricao"),
                JsonUtil.asString(body, "localOuPlataforma"),
                JsonUtil.asString(body, "detalheAcesso"),
                JsonUtil.asString(body, "cidade"),
                parseDataObrigatoria(JsonUtil.asString(body, "dataEvento"), "Data do evento inválida."),
                parseDataOpcional(JsonUtil.asString(body, "inicioPreAcesso")),
                parseDataOpcional(JsonUtil.asString(body, "fimPreAcesso")),
                JsonUtil.asInt(body, "vagasTotais", 0),
                JsonUtil.asBigDecimal(body, "taxaInscricao", BigDecimal.ZERO),
                parseEnumOpcional(StatusCompeticao.class, JsonUtil.asString(body, "status")),
                JsonUtil.asString(body, "organizador")
        );
        enviarJson(exchange, 200, competicaoParaMapa(atualizada));
    }

    private void excluirCompeticao(HttpExchange exchange, Map<String, String> query) throws IOException {
        exigirAdministrador();
        int adminId = exigirIntQuery(query, "adminUsuarioId");
        exigirMesmoUsuario(adminId);
        competicaoService.excluir(
                adminId,
                exigirIntQuery(query, "competicaoId")
        );
        Map<String, Object> ok = new LinkedHashMap<>();
        ok.put("excluida", true);
        enviarJson(exchange, 200, ok);
    }

    private void listarDesejos(HttpExchange exchange, Map<String, String> query) throws IOException {
        int usuarioId = exigirIntQuery(query, "usuarioId");
        exigirMesmoUsuario(usuarioId);
        List<Map<String, Object>> payload = new ArrayList<>();
        for (ItemListaDesejos item : listaDesejosService.listarPorUsuario(usuarioId)) {
            payload.add(desejoParaMapa(item));
        }
        enviarJson(exchange, 200, payload);
    }

    private void salvarDesejo(HttpExchange exchange) throws IOException {
        Map<String, Object> body = lerCorpoJson(exchange);
        int usuarioId = JsonUtil.asInt(body, "usuarioId", 0);
        exigirMesmoUsuario(usuarioId);
        int competicaoId = JsonUtil.asInt(body, "competicaoId", 0);
        PrioridadeDesejo prioridade = parseEnumOpcional(PrioridadeDesejo.class, JsonUtil.asString(body, "prioridade"));
        ItemListaDesejos salvo = listaDesejosService.salvar(
                usuarioId,
                competicaoId,
                prioridade,
                JsonUtil.asString(body, "observacao")
        );
        enviarJson(exchange, 200, desejoParaMapa(salvo));
    }

    private void removerDesejo(HttpExchange exchange, Map<String, String> query) throws IOException {
        int usuarioId = exigirIntQuery(query, "usuarioId");
        exigirMesmoUsuario(usuarioId);
        listaDesejosService.remover(
                usuarioId,
                exigirIntQuery(query, "competicaoId")
        );
        Map<String, Object> ok = new LinkedHashMap<>();
        ok.put("removido", true);
        enviarJson(exchange, 200, ok);
    }

    private void listarInscricoes(HttpExchange exchange, Map<String, String> query) throws IOException {
        int usuarioId = exigirIntQuery(query, "usuarioId");
        exigirMesmoUsuario(usuarioId);
        List<Map<String, Object>> payload = new ArrayList<>();
        for (Inscricao ins : inscricaoService.listarPorUsuario(usuarioId)) {
            payload.add(inscricaoParaMapa(ins));
        }
        enviarJson(exchange, 200, payload);
    }

    private void listarInscritos(HttpExchange exchange, Map<String, String> query) throws IOException {
        exigirAdministrador();
        int adminUsuarioId = exigirIntQuery(query, "adminUsuarioId");
        exigirMesmoUsuario(adminUsuarioId);
        int competicaoId = exigirIntQuery(query, "competicaoId");
        List<Map<String, Object>> payload = new ArrayList<>();
        for (Inscricao ins : inscricaoService.listarInscritosPorCompeticao(adminUsuarioId, competicaoId)) {
            payload.add(inscricaoParaMapa(ins));
        }
        enviarJson(exchange, 200, payload);
    }

    private void reservar(HttpExchange exchange) throws IOException {
        Map<String, Object> body = lerCorpoJson(exchange);
        int usuarioId = JsonUtil.asInt(body, "usuarioId", 0);
        exigirMesmoUsuario(usuarioId);
        String tipoStr = JsonUtil.asString(body, "tipoReserva");
        TipoReserva tipo = tipoStr != null && !tipoStr.isEmpty()
                ? parseEnum(TipoReserva.class, tipoStr, "Tipo de reserva inválido.")
                : TipoReserva.PRE_ACESSO;
        Inscricao criada = inscricaoService.reservar(
                usuarioId,
                JsonUtil.asInt(body, "competicaoId", 0),
                tipo,
                JsonUtil.asInt(body, "metodoPagamentoId", 0),
                JsonUtil.asString(body, "observacao")
        );
        enviarJson(exchange, 201, inscricaoParaMapa(criada));
    }

    private void confirmarInscricao(HttpExchange exchange) throws IOException {
        Map<String, Object> body = lerCorpoJson(exchange);
        int usuarioId = JsonUtil.asInt(body, "usuarioId", 0);
        exigirMesmoUsuario(usuarioId);
        Inscricao confirmada = inscricaoService.confirmarPreReserva(
                JsonUtil.asInt(body, "inscricaoId", 0),
                usuarioId,
                JsonUtil.asInt(body, "metodoPagamentoId", 0)
        );
        enviarJson(exchange, 200, inscricaoParaMapa(confirmada));
    }

    private void cancelarInscricao(HttpExchange exchange) throws IOException {
        Map<String, Object> body = lerCorpoJson(exchange);
        int usuarioId = JsonUtil.asInt(body, "usuarioId", 0);
        if (usuarioDaRequisicao.get().isAdministrador()) {
            exigirAdministrador();
        } else {
            exigirMesmoUsuario(usuarioId);
        }
        Inscricao cancelada = inscricaoService.cancelar(
                JsonUtil.asInt(body, "inscricaoId", 0),
                usuarioDaRequisicao.get().isAdministrador() ? usuarioDaRequisicao.get().getId() : usuarioId
        );
        enviarJson(exchange, 200, inscricaoParaMapa(cancelada));
    }

    private static Map<String, Object> usuarioParaMapa(Usuario u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("nome", u.getNome());
        m.put("email", u.getEmail());
        m.put("papel", u.getPapel().name());
        m.put("administrador", u.isAdministrador());
        m.put("telefone", u.getTelefone());
        m.put("cidade", u.getCidade());
        m.put("clubeAssessoria", u.getClubeAssessoria());
        m.put("tamanhoCamiseta", u.getTamanhoCamiseta().name());
        m.put("emailNotificacoes", u.getEmailNotificacoes());
        m.put("notifPreAcesso", u.isNotifPreAcesso());
        m.put("notifConfirmacao", u.isNotifConfirmacao());
        m.put("notifLembrete", u.isNotifLembrete());
        m.put("criadoEm", u.getCriadoEm());
        return m;
    }

    private static Map<String, Object> competicaoParaMapa(Competicao c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("titulo", c.getTitulo());
        m.put("distancia", c.getDistancia());
        m.put("categoria", c.getCategoria());
        m.put("modalidade", c.obterTipoModalidade());
        m.put("descricao", c.getDescricao());
        m.put("localOuPlataforma", c.getLocalOuPlataforma());
        m.put("detalheAcesso", c.getDetalheAcesso());
        m.put("resumoAcesso", c.resumoAcesso());
        m.put("cidade", c.getCidade());
        m.put("dataEvento", c.getDataEvento());
        m.put("inicioPreAcesso", c.getInicioPreAcesso());
        m.put("fimPreAcesso", c.getFimPreAcesso());
        m.put("vagasTotais", c.getVagasTotais());
        m.put("vagasReservadas", c.getVagasReservadas());
        m.put("vagasRestantes", c.vagasRestantes());
        m.put("possuiVagas", c.possuiVagasDisponiveis());
        m.put("taxaInscricao", c.getTaxaInscricao());
        m.put("status", c.getStatus().name());
        m.put("organizador", c.getOrganizador());
        m.put("criadoEm", c.getCriadoEm());
        return m;
    }

    private static Map<String, Object> desejoParaMapa(ItemListaDesejos d) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", d.getId());
        m.put("usuarioId", d.getUsuarioId());
        m.put("competicaoId", d.getCompeticaoId());
        m.put("prioridade", d.getPrioridade().name());
        m.put("observacao", d.getObservacao());
        m.put("criadoEm", d.getCriadoEm());
        m.put("competicao", d.getCompeticao() != null ? competicaoParaMapa(d.getCompeticao()) : null);
        return m;
    }

    private static Map<String, Object> inscricaoResumoParaMapa(Inscricao i) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", i.getId());
        m.put("tipoReserva", i.getTipoReserva().name());
        m.put("status", i.getStatus().name());
        m.put("codigoReserva", i.getCodigoReserva());
        m.put("expiraEm", i.getExpiraEm());
        return m;
    }

    private static Map<String, Object> inscricaoParaMapa(Inscricao i) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", i.getId());
        m.put("usuarioId", i.getUsuarioId());
        m.put("competicaoId", i.getCompeticaoId());
        m.put("tipoReserva", i.getTipoReserva().name());
        m.put("status", i.getStatus().name());
        m.put("codigoReserva", i.getCodigoReserva());
        m.put("metodoPagamento", i.getMetodoPagamento());
        m.put("statusPagamento", i.getStatusPagamento().name());
        m.put("observacao", i.getObservacao());
        m.put("expiraEm", i.getExpiraEm());
        m.put("criadoEm", i.getCriadoEm());
        m.put("nomeParticipante", i.getNomeParticipante());
        m.put("emailParticipante", i.getEmailParticipante());
        m.put("competicao", i.getCompeticao() != null ? competicaoParaMapa(i.getCompeticao()) : null);
        return m;
    }

    private static Map<String, Object> pagamentoParaMapa(MetodoPagamento m) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", m.getId());
        map.put("usuarioId", m.getUsuarioId());
        map.put("tipo", m.getTipo().name());
        map.put("apelido", m.getApelido());
        map.put("titular", m.getTitular());
        map.put("ultimosDigitos", m.getUltimosDigitos());
        map.put("bandeira", m.getBandeira());
        map.put("chavePix", m.getChavePix());
        map.put("principal", m.isPrincipal());
        map.put("resumo", m.resumoFormatado());
        map.put("criadoEm", m.getCriadoEm());
        return map;
    }

    private static Map<String, Object> emailParaMapa(NotificacaoEmail n) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", n.getId());
        m.put("usuarioId", n.getUsuarioId());
        m.put("destinatario", n.getDestinatario());
        m.put("assunto", n.getAssunto());
        m.put("mensagem", n.getMensagem());
        m.put("enviadoEm", n.getCriadoEm());
        return m;
    }

    private static Map<String, Object> lerCorpoJson(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody();
             ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            byte[] chunk = new byte[4096];
            int n;
            while ((n = is.read(chunk)) != -1) {
                buffer.write(chunk, 0, n);
            }
            String text = new String(buffer.toByteArray(), StandardCharsets.UTF_8);
            return JsonUtil.parseObject(text);
        }
    }

    private static void enviarJson(HttpExchange exchange, int status, Object payload) throws IOException {
        byte[] bytes = JsonUtil.toJson(payload).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void adicionarHeadersCors(Headers headers) {
        headers.set("Access-Control-Allow-Origin", "*");
        headers.set("Access-Control-Allow-Methods", "GET, POST, DELETE, OPTIONS");
        headers.set("Access-Control-Allow-Headers", "Content-Type, Authorization");
    }

    private static Map<String, String> parseQuery(String rawQuery) {
        Map<String, String> params = new HashMap<>();
        if (rawQuery == null || rawQuery.isEmpty()) {
            return params;
        }
        String[] pairs = rawQuery.split("&");
        for (String pair : pairs) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                String k = decodificar(pair.substring(0, idx));
                String v = decodificar(pair.substring(idx + 1));
                params.put(k, v);
            }
        }
        return params;
    }

    private static String decodificar(String valor) {
        try {
            return URLDecoder.decode(valor, "UTF-8");
        } catch (Exception e) {
            return valor;
        }
    }

    private static int exigirIntQuery(Map<String, String> query, String key) {
        int val = parseIntSeguro(query.get(key), 0);
        if (val <= 0) {
            throw new RegraNegocioException("Parâmetro '" + key + "' é obrigatório e deve ser positivo.");
        }
        return val;
    }

    private static int parseIntSeguro(String valor, int padrao) {
        if (valor == null || valor.isEmpty()) {
            return padrao;
        }
        try {
            return Integer.parseInt(valor);
        } catch (NumberFormatException e) {
            return padrao;
        }
    }

    private static boolean asBoolean(Map<String, Object> body, String key, boolean padrao) {
        Object valor = body.get(key);
        if (valor == null) {
            return padrao;
        }
        if (valor instanceof Boolean) {
            return (Boolean) valor;
        }
        return Boolean.parseBoolean(String.valueOf(valor));
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> tipo, String valor, String mensagemErro) {
        try {
            return Enum.valueOf(tipo, valor.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RegraNegocioException(mensagemErro);
        }
    }

    private static <E extends Enum<E>> E parseEnumOpcional(Class<E> tipo, String valor) {
        if (valor == null || valor.trim().isEmpty()) {
            return null;
        }
        try {
            return Enum.valueOf(tipo, valor.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RegraNegocioException("Valor inválido: " + valor);
        }
    }

    private static LocalDateTime parseDataObrigatoria(String valor, String erro) {
        LocalDateTime parsed = parseDataOpcional(valor);
        if (parsed == null) {
            throw new RegraNegocioException(erro);
        }
        return parsed;
    }

    private static LocalDateTime parseDataOpcional(String valor) {
        if (valor == null || valor.trim().isEmpty()) {
            return null;
        }
        String normalizado = valor.trim();
        if (normalizado.length() == 16) {
            normalizado += ":00";
        }
        try {
            return LocalDateTime.parse(normalizado);
        } catch (DateTimeParseException e) {
            throw new RegraNegocioException("Formato de data inválido: " + valor);
        }
    }
}
