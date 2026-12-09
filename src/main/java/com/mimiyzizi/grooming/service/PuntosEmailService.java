package com.mimiyzizi.grooming.service;

import jakarta.mail.internet.MimeMessage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.nio.charset.StandardCharsets;

@Service
public class PuntosEmailService {

    private static final Logger log = LoggerFactory.getLogger(PuntosEmailService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final SpringTemplateEngine templateEngine;
    private final String remitente;
    private final String urlBase;

    public PuntosEmailService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            SpringTemplateEngine templateEngine,
            @Value("${app.mail.from:}") String remitente,
            @Value("${app.base-url:http://localhost:8080}") String urlBase) {

        this.mailSenderProvider = mailSenderProvider;
        this.templateEngine = templateEngine;
        this.remitente = remitente;
        this.urlBase = urlBase;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void enviarCorreoPuntos(PuntosAcumuladosEvent evento) {

        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();

        if (mailSender == null || remitente.isBlank()) {
            log.warn(
                    "Correo de puntos pendiente: SMTP o remitente sin configurar. Cliente: {}",
                    evento.correoCliente());
            return;
        }

        try {

            Context context = new Context();

            context.setVariable(
                    "nombreCliente",
                    evento.nombreCliente());

            context.setVariable(
                    "nombreMascota",
                    evento.nombreMascota());

            context.setVariable(
                    "citaId",
                    evento.citaId());

            context.setVariable(
                    "puntosObtenidos",
                    evento.puntosObtenidos());

            context.setVariable(
                    "nuevoSaldo",
                    evento.nuevoSaldo());

            context.setVariable(
                    "fechaCita",
                    evento.fechaCita());

            context.setVariable(
                    "urlCuenta",
                    urlBase.replaceAll("/+$", "") + "/cliente/inicio");

            String contenido = templateEngine.process(
                    "emails/puntos-acumulados",
                    context);

            MimeMessage mensaje = mailSender.createMimeMessage();

            MimeMessageHelper helper = new MimeMessageHelper(
                    mensaje,
                    true,
                    StandardCharsets.UTF_8.name());

            helper.setFrom(remitente);
            helper.setTo(evento.correoCliente());
            helper.setSubject(
                    "¡Acabas de acumular puntos en Mimi y Zizi! 🐾");
            helper.setText(contenido, true);

            mailSender.send(mensaje);

            log.info(
                    "Correo de puntos enviado para la cita {}",
                    evento.citaId());

        } catch (Exception e) {

            log.error(
                    "No se pudo enviar el correo de puntos para la cita {}",
                    evento.citaId(),
                    e);
        }
    }
}