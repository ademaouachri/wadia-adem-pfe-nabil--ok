package com.example.backend.Service;



import com.example.backend.Service.ParameterService;

import jakarta.mail.MessagingException;

import jakarta.mail.internet.MimeMessage;

import lombok.extern.slf4j.Slf4j;

import org.springframework.core.io.ByteArrayResource;

import org.springframework.core.io.ClassPathResource;

import org.springframework.mail.javamail.JavaMailSender;

import org.springframework.mail.javamail.MimeMessageHelper;

import org.springframework.stereotype.Service;



@Service

@Slf4j // ✅ زدنا الـ annotation هذه باش الـ logs تخدم مريغلة بالفرنسية

public class EmailService {



    private final JavaMailSender mailSender;

    private final ParameterService parameterService;



    public EmailService(JavaMailSender mailSender, ParameterService parameterService) {

        this.mailSender = mailSender;

        this.parameterService = parameterService;

    }



    /**

     * 1. Envoi du code OTP

     */

    public void sendOtpEmail(String toEmail, String otp) throws MessagingException {

        MimeMessage message = mailSender.createMimeMessage();

        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");



        helper.setTo(toEmail);

        helper.setSubject("Code de vérification");



        String htmlContent = "<html>" +

                "<body style='font-family: Arial; background-color: #f4f4f4; padding: 20px;'>" +

                "<div style='background: white; padding: 20px; border-radius: 8px; text-align: center;'>" +

                "<img src='cid:logoImage' style='width:100px; margin-bottom:20px;' />" +

                "<h2 style='color: #333;'>🔐 Code de vérification</h2>" +

                "<p style='font-size: 16px;'>Votre code de vérification est :</p>" +

                "<h1 style='color: #007BFF; letter-spacing: 4px;'>" + otp + "</h1>" +

                "<p style='color: #777;'>Ne partagez ce code avec personne.</p>" +

                "</div></body></html>";



        helper.setText(htmlContent, true);

        helper.addInline("logoImage", new ClassPathResource("static/logo.png"));

        mailSender.send(message);

    }



    /**

     * 2. Envoi du lien de réinitialisation du mot de passe

     */

    public void sendSetPasswordEmail(String toEmail, String token) throws MessagingException {

        MimeMessage message = mailSender.createMimeMessage();

        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");



        String frontendUrl = parameterService.getValueByKey("frontendUrl");

        if (frontendUrl == null) frontendUrl = "http://localhost:4200";



        String link = frontendUrl + "/set-password?token=" + token;



        helper.setTo(toEmail);

        helper.setSubject("🔐 Définissez votre mot de passe");



        String htmlContent = "<html>" +

                "<body style='font-family: Arial; background-color: #f4f4f4; padding: 20px;'>" +

                "<div style='background: white; padding: 20px; border-radius: 8px; text-align: center;'>" +

                "<img src='cid:logoImage' style='width:100px; margin-bottom:20px;' />" +

                "<h2 style='color: #333;'>🔑 Définissez votre mot de passe</h2>" +

                "<p style='font-size:16px;'>Votre identité a été vérifiée avec succès.</p>" +

                "<p>Cliquez ci-dessous pour choisir votre mot de passe :</p>" +

                "<a href='" + link + "' style='display:inline-block; margin-top:20px; " +

                "padding:12px 30px; background-color:#007BFF; color:white; " +

                "text-decoration:none; border-radius:5px; font-size:16px;'>" +

                "Définir mon mot de passe</a>" +

                "<p style='color:#aaa; margin-top:20px; font-size:12px;'>Ce lien expire dans 24h.</p>" +

                "</div></body></html>";



        helper.setText(htmlContent, true);

        helper.addInline("logoImage", new ClassPathResource("static/logo.png"));

        mailSender.send(message);

    }



    /**

     * 3. Rapport Hebdomadaire (التقرير الأسبوعي القديم متاعك)

     */

    public void sendReportEmail(String toEmail, String nomAgent, byte[] pdfContent) throws MessagingException {

        MimeMessage message = mailSender.createMimeMessage();

        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");



        helper.setTo(toEmail);

        helper.setSubject("📊 Rapport Hebdomadaire de Recouvrement");



        String htmlContent = "<html><body>" +

                "<h2>Bonjour " + nomAgent + ",</h2>" +

                "<p>Veuillez trouver ci-joint votre rapport hebdomadaire généré automatiquement.</p>" +

                "<br><p>Cordialement,<br>Votre équipe GTI</p>" +

                "</body></html>";



        helper.setText(htmlContent, true);

        helper.addAttachment("Rapport_Hebdomadaire.pdf", new ByteArrayResource(pdfContent));

        mailSender.send(message);

    }



    /**

     * 4. 🆕 ميثود التقرير الشهري المصلحة والجديدة (Pour le Rapport Mensuel Global S001)

     * تم إنشاؤها خصيصاً لحل خطأ "cannot find symbol" في الـ MonthlyReportService

     */

    public void sendReportWithAttachment(String toEmail, String subject, String body, byte[] pdfBytes, String fileName) {

        log.info("📧 [EmailService] Préparation de l'envoi du rapport mensuel volumineux à : {}", toEmail);

        try {

            MimeMessage message = mailSender.createMimeMessage();



// ⚠️ CRITICAL : 'true' active le mode Multipart pour supporter les tableaux lourds sans crash

            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");



            helper.setTo(toEmail);

            helper.setSubject(subject);

            helper.setText(body, false); // false pour du texte brut (Plain Text)



            if (pdfBytes != null && pdfBytes.length > 0) {

                ByteArrayResource attachment = new ByteArrayResource(pdfBytes);

                helper.addAttachment(fileName, attachment);

                log.info("📎 [EmailService] Pièce jointe intégrée avec succès : {}", fileName);

            } else {

                log.warn("⚠️ [EmailService] Tentative d'envoi avec un tableau de bytes vide.");

            }



            mailSender.send(message);

            log.info("📬 [EmailService] ✅ Rapport mensuel expédié avec succès à : {}", toEmail);



        } catch (Exception e) {

            log.error("❌ [EmailService] Échec critique lors de l'envoi du mail avec pièce jointe : {}", e.getMessage(), e);

            throw new RuntimeException("Erreur d'envoi de l'email automatique", e);

        }

    }

}

