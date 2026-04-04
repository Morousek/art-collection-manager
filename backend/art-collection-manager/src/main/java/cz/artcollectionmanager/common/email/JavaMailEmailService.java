package cz.artcollectionmanager.common.email;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

@Service
@RequiredArgsConstructor
public class JavaMailEmailService implements EmailService {

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    @Value("${app.mail.from}")
    private String from;

    @Override
    public void sendEmailVerification(String to, String firstName, String verificationUrl) {
        Context ctx = new Context();
        ctx.setVariable("firstName", firstName);
        ctx.setVariable("url", verificationUrl);
        ctx.setVariable("subject", "Ověřte svůj e-mail");
        ctx.setVariable("intro", "Vítejte! Pro dokončení registrace ověřte svůj e-mail kliknutím na tlačítko níže.");
        String html = templateEngine.process("email/verification", ctx);
        send(to, "Ověřte svůj e-mail", html);
    }

    @Override
    public void sendEmailVerificationResend(String to, String firstName, String verificationUrl) {
        Context ctx = new Context();
        ctx.setVariable("firstName", firstName);
        ctx.setVariable("url", verificationUrl);
        ctx.setVariable("subject", "Ověřte svůj e-mail (nový odkaz)");
        ctx.setVariable("intro", "Zasíláme vám nový ověřovací odkaz na základě vaší žádosti.");
        String html = templateEngine.process("email/verification", ctx);
        send(to, "Ověřte svůj e-mail (nový odkaz)", html);
    }

    @Override
    public void sendPasswordReset(String to, String firstName, String resetUrl) {
        Context ctx = new Context();
        ctx.setVariable("firstName", firstName);
        ctx.setVariable("url", resetUrl);
        String html = templateEngine.process("email/password-reset", ctx);
        send(to, "Obnovení hesla", html);
    }

    @Override
    public void sendInvitation(String to, String inviterName, String organizationName, String acceptUrl) {
        Context ctx = new Context();
        ctx.setVariable("inviterName", inviterName);
        ctx.setVariable("organizationName", organizationName);
        ctx.setVariable("url", acceptUrl);
        String html = templateEngine.process("email/invitation", ctx);
        send(to, inviterName + " vás zve do organizace " + organizationName, html);
    }

    // ── Private ───────────────────────────────────────────────────────────────

    private void send(String to, String subject, String htmlBody) {
        try {
            var message = mailSender.createMimeMessage();
            var helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            mailSender.send(message);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to send email to " + to, e);
        }
    }
}
