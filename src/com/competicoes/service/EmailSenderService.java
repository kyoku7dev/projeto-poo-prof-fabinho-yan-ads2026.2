package com.competicoes.service;

import com.competicoes.exception.RegraNegocioException;
import org.springframework.core.env.Environment;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

public class EmailSenderService {
    private final JavaMailSender mailSender;
    private final Environment environment;

    public EmailSenderService(JavaMailSender mailSender, Environment environment) {
        this.mailSender = mailSender;
        this.environment = environment;
    }

    public boolean estaConfigurado() {
        return possuiValor("spring.mail.username") && possuiValor("spring.mail.password");
    }

    public void enviar(String destinatario, String assunto, String mensagem) {
        if (!estaConfigurado()) {
            throw new RegraNegocioException(
                    "Configure GMAIL_SMTP_USERNAME e GMAIL_SMTP_APP_PASSWORD para enviar e-mails.", 503);
        }

        SimpleMailMessage email = new SimpleMailMessage();
        email.setFrom(environment.getProperty("spring.mail.username"));
        email.setTo(destinatario);
        email.setSubject(assunto);
        email.setText(mensagem);

        try {
            mailSender.send(email);
        } catch (MailException e) {
            throw new RegraNegocioException("O Gmail não conseguiu enviar o e-mail. Confira a configuração SMTP.", 503);
        }
    }

    private boolean possuiValor(String propriedade) {
        String valor = environment.getProperty(propriedade);
        return valor != null && !valor.isBlank();
    }
}
