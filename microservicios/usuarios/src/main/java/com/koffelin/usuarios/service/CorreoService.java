package com.koffelin.usuarios.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class CorreoService {
    
    private static final Logger log = LoggerFactory.getLogger(CorreoService.class);
    
    private final JavaMailSender mailSender;
    private final String host;
    private final String remitente;
    
    public CorreoService(
            JavaMailSender mailSender,
            @Value("${spring.mail.host}") String host,
            @Value("${spring.mail.username}") String remitente) {
        this.mailSender = mailSender;
        this.host = host;
        this.remitente = remitente;
    }
    
    public void enviar(String destinatario, String asunto, String texto) {
        if (host.isBlank()) {
            log.warn("MAIL_HOST no está configurado, así que este correo no se envió:\n{}\n{}", asunto, texto);
            return;
        }
        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setFrom(remitente);
        mensaje.setTo(destinatario);
        mensaje.setSubject(asunto);
        mensaje.setText(texto);
        try {
            mailSender.send(mensaje);
        } catch (MailException e) {
            log.error("No se pudo enviar el correo \"{}\"", asunto, e);
        }
    }
}
