package com.competicoes.service;

import com.competicoes.model.Competicao;
import com.competicoes.model.Inscricao;
import com.competicoes.model.Usuario;

import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class EmailTemplateService {
    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");
    public String confirmacaoInscricao(Usuario usuario, Competicao competicao, Inscricao inscricao) {
        return "Olá, " + usuario.getNome() + "!\n\n"
                + "Sua inscrição foi confirmada no RunPass.\n\n"
                + "DETALHES DA INSCRIÇÃO\n"
                + "Código da reserva: " + valor(inscricao.getCodigoReserva()) + "\n"
                + "Corrida: " + valor(competicao.getTitulo()) + "\n"
                + "Distância: " + valor(competicao.getDistancia()) + "\n"
                + "Modalidade: " + valor(competicao.obterTipoModalidade()) + "\n"
                + "Data: " + data(competicao) + "\n"
                + "Local/plataforma: " + valor(competicao.getLocalOuPlataforma()) + "\n"
                + "Detalhes de acesso: " + valor(competicao.getDetalheAcesso()) + "\n"
                + "Cidade: " + valor(competicao.getCidade()) + "\n"
                + "Valor da inscrição: " + moeda(competicao) + "\n"
                + "Status do pagamento: " + inscricao.getStatusPagamento().name() + "\n"
                + "Método de pagamento: " + valor(inscricao.getMetodoPagamento()) + "\n\n"
                + "Guarde o código da reserva para consultar sua inscrição.\n"
                + "RunPass";
    }

    public String confirmacaoPreReserva(Usuario usuario, Competicao competicao, Inscricao inscricao) {
        return "Olá, " + usuario.getNome() + "!\n\n"
                + "Sua pré-reserva foi criada no RunPass.\n\n"
                + "Código da reserva: " + valor(inscricao.getCodigoReserva()) + "\n"
                + "Corrida: " + valor(competicao.getTitulo()) + "\n"
                + "Distância: " + valor(competicao.getDistancia()) + "\n"
                + "Modalidade: " + valor(competicao.obterTipoModalidade()) + "\n"
                + "Data: " + data(competicao) + "\n"
                + "Local/plataforma: " + valor(competicao.getLocalOuPlataforma()) + "\n"
                + "Detalhes de acesso: " + valor(competicao.getDetalheAcesso()) + "\n"
                + "Cidade: " + valor(competicao.getCidade()) + "\n"
                + "Valor da inscrição: " + moeda(competicao) + "\n"
                + "Pré-reserva válida até: " + (inscricao.getExpiraEm() == null
                ? "não informado" : FORMATO_DATA.format(inscricao.getExpiraEm())) + "\n\n"
                + "RunPass";
    }

    private static String data(Competicao competicao) {
        return competicao.getDataEvento() == null ? "não informada" : FORMATO_DATA.format(competicao.getDataEvento());
    }

    private static String moeda(Competicao competicao) {
        NumberFormat formato = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"));
        return formato.format(competicao.getTaxaInscricao());
    }

    private static String valor(String texto) {
        return texto == null || texto.isBlank() ? "não informado" : texto;
    }
}
