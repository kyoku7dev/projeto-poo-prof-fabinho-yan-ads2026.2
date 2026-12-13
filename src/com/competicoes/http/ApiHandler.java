package com.competicoes.http;

import com.competicoes.dao.ConexaoMySQL;
import com.competicoes.exception.PersistenciaException;
import com.competicoes.exception.RegraNegocioException;
import com.competicoes.model.Competicao;
import com.competicoes.model.Inscricao;
import com.competicoes.model.ItemListaDesejos;
import com.competicoes.model.NivelAcesso;
import com.competicoes.model.PrioridadeDesejo;
import com.competicoes.model.StatusCompeticao;
import com.competicoes.model.StatusInscricao;
import com.competicoes.model.TipoReserva;
import com.competicoes.model.Usuario;
import com.competicoes.service.CompeticaoService;
import com.competicoes.service.InscricaoService;
import com.competicoes.service.ListaDesejosService;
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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ApiHandler implements HttpHandler {
    private final UsuarioService usuarioService;
    private final CompeticaoService competicaoService;
    private final ListaDesejosService listaDesejosService;
    private final InscricaoService inscricaoService;

    public ApiHandler(
            UsuarioService usuarioService,
            CompeticaoService competicaoService,
            ListaDesejosService listaDesejosService,
            InscricaoService inscricaoService
    ) {
        this.usuarioService = usuarioService;
        this.competicaoService = competicaoService;
        this.listaDesejosService = listaDesejosService;
        this.inscricaoService = inscricaoService;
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
            if ("GET".equals(method) && "/api/health".equals(path)) {
                responderHealth(exchange);
                return;
            }
            if ("GET".equals(method) && "/api/usuarios".equals(path)) {
                List<Map<String, Object>> payload = new ArrayList<>();
                for (Usuario u : usuarioService.listarTodos()) {
                    payload.add(usuarioParaMapa(u));
                }
                enviarJson(exchange, 200, payload);
                return;
            }
            if ("POST".equals(method) && "/api/usuarios".equals(path)) {
                Map<String, Object> body = lerCorpoJson(exchange);
                String nome = JsonUtil.asString(body, "nome");
                String email = JsonUtil.asString(body, "email");
                String org = JsonUtil.asString(body, "organizacao");
                String nivelStr = JsonUtil.asString(body, "nivelAcesso");
                NivelAcesso nivel = nivelStr != null && !nivelStr.isEmpty()
                        ? parseEnum(NivelAcesso.class, nivelStr, "Nível de acesso inválido.")
                        : NivelAcesso.VIP_PRE_ACESSO;
                Usuario criado = usuarioService.cadastrar(nome, email, org, nivel);
                enviarJson(exchange, 201, usuarioParaMapa(criado));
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
            if ("GET".equals(method) && "/api/desejos".equals(path)) {
                int usuarioId = exigirIntQuery(query, "usuarioId");
                List<Map<String, Object>> payload = new ArrayList<>();
                for (ItemListaDesejos item : listaDesejosService.listarPorUsuario(usuarioId)) {
                    payload.add(desejoParaMapa(item));
                }
                enviarJson(exchange, 200, payload);
                return;
            }
            if ("POST".equals(method) && "/api/desejos".equals(path)) {
                Map<String, Object> body = lerCorpoJson(exchange);
                int usuarioId = JsonUtil.asInt(body, "usuarioId", 0);
                int competicaoId = JsonUtil.asInt(body, "competicaoId", 0);
                String prioStr = JsonUtil.asString(body, "prioridade");
                PrioridadeDesejo prio = prioStr != null && !prioStr.isEmpty()
                        ? parseEnum(PrioridadeDesejo.class, prioStr, "Prioridade inválida.")
                        : PrioridadeDesejo.MEDIA;
                String obs = JsonUtil.asString(body, "observacao");
                ItemListaDesejos salvo = listaDesejosService.salvar(usuarioId, competicaoId, prio, obs);
                enviarJson(exchange, 200, desejoParaMapa(salvo));
                return;
            }
            if ("DELETE".equals(method) && "/api/desejos".equals(path)) {
                int usuarioId = exigirIntQuery(query, "usuarioId");
                int competicaoId = exigirIntQuery(query, "competicaoId");
                listaDesejosService.remover(usuarioId, competicaoId);
                Map<String, Object> ok = new LinkedHashMap<>();
                ok.put("removido", true);
                enviarJson(exchange, 200, ok);
                return;
            }
            if ("GET".equals(method) && "/api/inscricoes".equals(path)) {
                int usuarioId = exigirIntQuery(query, "usuarioId");
                List<Map<String, Object>> payload = new ArrayList<>();
                for (Inscricao ins : inscricaoService.listarPorUsuario(usuarioId)) {
                    payload.add(inscricaoParaMapa(ins));
                }
                enviarJson(exchange, 200, payload);
                return;
            }
            if ("POST".equals(method) && "/api/inscricoes/reservar".equals(path)) {
                Map<String, Object> body = lerCorpoJson(exchange);
                int usuarioId = JsonUtil.asInt(body, "usuarioId", 0);
                int competicaoId = JsonUtil.asInt(body, "competicaoId", 0);
                String tipoStr = JsonUtil.asString(body, "tipoReserva");
                TipoReserva tipo = tipoStr != null && !tipoStr.isEmpty()
                        ? parseEnum(TipoReserva.class, tipoStr, "Tipo de reserva inválido.")
                        : TipoReserva.PRE_ACESSO;
                String obs = JsonUtil.asString(body, "observacao");
                Inscricao criada = inscricaoService.reservar(usuarioId, competicaoId, tipo, obs);
                enviarJson(exchange, 201, inscricaoParaMapa(criada));
                return;
            }
            if ("POST".equals(method) && "/api/inscricoes/confirmar".equals(path)) {
                Map<String, Object> body = lerCorpoJson(exchange);
                int inscricaoId = JsonUtil.asInt(body, "inscricaoId", 0);
                int usuarioId = JsonUtil.asInt(body, "usuarioId", 0);
                Inscricao confirmada = inscricaoService.confirmarPreReserva(inscricaoId, usuarioId);
                enviarJson(exchange, 200, inscricaoParaMapa(confirmada));
                return;
            }
            if ("POST".equals(method) && "/api/inscricoes/cancelar".equals(path)) {
                Map<String, Object> body = lerCorpoJson(exchange);
                int inscricaoId = JsonUtil.asInt(body, "inscricaoId", 0);
                int usuarioId = JsonUtil.asInt(body, "usuarioId", 0);
                Inscricao cancelada = inscricaoService.cancelar(inscricaoId, usuarioId);
                enviarJson(exchange, 200, inscricaoParaMapa(cancelada));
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

    private void listarCompeticoes(HttpExchange exchange, Map<String, String> query) throws IOException {
        String categoria = query.get("categoria");
        String modalidade = query.get("modalidade");
        String status = query.get("status");
        String busca = query.get("busca");
        int usuarioId = parseIntSeguro(query.get("usuarioId"), 0);

        List<Competicao> competicoes = competicaoService.listar(categoria, modalidade, status, busca);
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
        String titulo = JsonUtil.asString(body, "titulo");
        String categoria = JsonUtil.asString(body, "categoria");
        String modalidade = JsonUtil.asString(body, "modalidade");
        String descricao = JsonUtil.asString(body, "descricao");
        String localOuPlataforma = JsonUtil.asString(body, "localOuPlataforma");
        String detalheAcesso = JsonUtil.asString(body, "detalheAcesso");
        LocalDateTime dataEvento = parseDataObrigatoria(JsonUtil.asString(body, "dataEvento"), "Data do evento inválida.");
        LocalDateTime inicioPre = parseDataOpcional(JsonUtil.asString(body, "inicioPreAcesso"));
        LocalDateTime fimPre = parseDataOpcional(JsonUtil.asString(body, "fimPreAcesso"));
        int vagasTotais = JsonUtil.asInt(body, "vagasTotais", 0);
        BigDecimal taxa = JsonUtil.asBigDecimal(body, "taxaInscricao", BigDecimal.ZERO);
        String statusStr = JsonUtil.asString(body, "status");
        StatusCompeticao status = statusStr != null && !statusStr.isEmpty()
                ? parseEnum(StatusCompeticao.class, statusStr, "Status da competição inválido.")
                : StatusCompeticao.PRE_ACESSO;
        String organizador = JsonUtil.asString(body, "organizador");

        Competicao criada = competicaoService.criar(
                titulo, categoria, modalidade, descricao, localOuPlataforma, detalheAcesso,
                dataEvento, inicioPre, fimPre, vagasTotais, taxa, status, organizador
        );
        enviarJson(exchange, 201, competicaoParaMapa(criada));
    }

    private static Map<String, Object> usuarioParaMapa(Usuario u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("nome", u.getNome());
        m.put("email", u.getEmail());
        m.put("organizacao", u.getOrganizacao());
        m.put("nivelAcesso", u.getNivelAcesso().name());
        m.put("podeAcessarPreVenda", u.podeAcessarPreVenda());
        return m;
    }

    private static Map<String, Object> competicaoParaMapa(Competicao c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("titulo", c.getTitulo());
        m.put("categoria", c.getCategoria());
        m.put("modalidade", c.obterTipoModalidade());
        m.put("descricao", c.getDescricao());
        m.put("localOuPlataforma", c.getLocalOuPlataforma());
        m.put("detalheAcesso", c.getDetalheAcesso());
        m.put("resumoAcesso", c.resumoAcesso());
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
        m.put("observacao", i.getObservacao());
        m.put("expiraEm", i.getExpiraEm());
        m.put("criadoEm", i.getCriadoEm());
        m.put("competicao", i.getCompeticao() != null ? competicaoParaMapa(i.getCompeticao()) : null);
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
        headers.set("Access-Control-Allow-Headers", "Content-Type");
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

    private static <E extends Enum<E>> E parseEnum(Class<E> tipo, String valor, String mensagemErro) {
        try {
            return Enum.valueOf(tipo, valor.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RegraNegocioException(mensagemErro);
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
