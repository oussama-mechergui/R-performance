package com.example.SpringBoot.utils;

public class EmailTemplateUtil {

    private static final String BASE_STYLE =
            "body { font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; line-height: 1.6; color: #333333; margin: 0; padding: 0; }" +
                    ".container { max-width: 600px; margin: 0 auto; background-color: #ffffff; border-radius: 10px; overflow: hidden; box-shadow: 0 4px 6px rgba(0,0,0,0.1); }" +
                    ".header { background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); padding: 30px 20px; text-align: center; }" +
                    ".header img { max-width: 150px; height: auto; margin-bottom: 10px; border-radius: 10px; }" +
                    ".header h1 { color: #ffffff; margin: 10px 0 0; font-size: 24px; }" +
                    ".content { padding: 40px 30px; background-color: #ffffff; }" +
                    ".footer { background-color: #f8f9fa; padding: 30px 20px; text-align: center; font-size: 14px; color: #666666; border-top: 1px solid #e9ecef; }" +
                    ".footer a { color: #667eea; text-decoration: none; margin: 0 10px; }" +
                    ".footer a:hover { text-decoration: underline; }" +
                    ".button { display: inline-block; padding: 12px 30px; background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); color: #ffffff !important; text-decoration: none; border-radius: 25px; font-weight: bold; margin: 20px 0; transition: transform 0.3s ease; }" +
                    ".button:hover { transform: translateY(-2px); }" +
                    ".code { background-color: #f8f9fa; border: 2px dashed #667eea; padding: 20px; text-align: center; font-size: 32px; font-weight: bold; letter-spacing: 5px; color: #667eea; border-radius: 10px; margin: 20px 0; }" +
                    ".info-box { background-color: #f0f4ff; border-left: 4px solid #667eea; padding: 15px 20px; margin: 20px 0; border-radius: 5px; }" +
                    ".success-box { background-color: #d4edda; border-left: 4px solid #28a745; padding: 15px 20px; margin: 20px 0; border-radius: 5px; }" +
                    ".warning-box { background-color: #fff3cd; border-left: 4px solid #ffc107; padding: 15px 20px; margin: 20px 0; border-radius: 5px; }" +
                    "h1 { color: #333333; margin-bottom: 20px; font-size: 28px; }" +
                    "h2 { color: #667eea; margin-bottom: 15px; font-size: 22px; }" +
                    ".highlight { color: #667eea; font-weight: bold; }";

    public static String getHtmlEmailTemplate(String title, String content, String buttonText, String buttonLink) {
        String buttonHtml = "";
        if (buttonText != null && buttonLink != null && !buttonText.isEmpty() && !buttonLink.isEmpty()) {
            buttonHtml = String.format("<div style='text-align: center;'><a href='%s' class='button'>%s</a></div>", buttonLink, buttonText);
        }

        return String.format(
                "<!DOCTYPE html>" +
                        "<html lang='fr'>" +
                        "<head>" +
                        "<meta charset='UTF-8'>" +
                        "<meta name='viewport' content='width=device-width, initial-scale=1.0'>" +
                        "<title>SPORT PLATFORM</title>" +
                        "<style>%s</style>" +
                        "</head>" +
                        "<body style='margin: 0; padding: 20px; background-color: #f4f4f4;'>" +
                        "<div class='container'>" +
                        "%s" + // Header - now using cid:logo
                        "<div class='content'>" +
                        "<h1>%s</h1>" +
                        "%s" + // Content
                        "%s" + // Button
                        "</div>" +
                        "%s" + // Footer
                        "</div>" +
                        "</body>" +
                        "</html>",
                BASE_STYLE,
                getHeaderWithCid(),
                title,
                content,
                buttonHtml,
                getFooter()
        );
    }

    // Header with CID reference
    private static String getHeaderWithCid() {
        return "<div class='header'>" +
                "<img src='cid:logoImage' alt='SPORT PLATFORM Logo' style='max-width: 150px; height: auto; margin-bottom: 10px; border-radius: 10px;'>" +
                "<h1 style='color: #ffffff; margin: 10px 0 0; font-size: 24px;'>SPORT PLATFORM</h1>" +
                "</div>";
    }

    private static String getFooter() {
        return "<div class='footer'>" +
                "<p><strong>SPORT PLATFORM</strong></p>" +
                "<p>Votre plateforme sportive de confiance</p>" +
                "<div style='margin: 20px 0;'>" +
                "<a href='#' style='color: #667eea; text-decoration: none; margin: 0 10px;'>Facebook</a> | " +
                "<a href='#' style='color: #667eea; text-decoration: none; margin: 0 10px;'>Instagram</a> | " +
                "<a href='#' style='color: #667eea; text-decoration: none; margin: 0 10px;'>LinkedIn</a>" +
                "</div>" +
                "<p style='margin-top: 20px; font-size: 12px; color: #999;'>" +
                "© 2025 SPORT PLATFORM. Tous droits réservés.<br>" +
                "Cet email a été envoyé automatiquement, merci de ne pas y répondre." +
                "</p>" +
                "</div>";
    }

    public static String getVerificationCodeEmail(String code) {
        String content = String.format(
                "<p>Bonjour,</p>" +
                        "<p>Nous avons reçu une demande de vérification pour votre compte <span class='highlight'>SPORT PLATFORM</span>.</p>" +
                        "<div class='info-box'>" +
                        "<p><strong>Voici votre code de vérification :</strong></p>" +
                        "<div class='code'>%s</div>" +
                        "<p style='text-align: center; margin-top: 10px; color: #666;'><small>Ce code expirera dans 10 minutes.</small></p>" +
                        "</div>" +
                        "<p>Si vous n'avez pas demandé cette vérification, veuillez ignorer cet email.</p>" +
                        "<p>Cordialement,<br>L'équipe SPORT PLATFORM</p>",
                code
        );

        return getHtmlEmailTemplate("Code de vérification", content, null, null);
    }

    public static String getAccountActivatedEmail() {
        String content =
                "<p>Bonjour,</p>" +
                        "<div class='success-box'>" +
                        "<p>🎉 <strong>Félicitations !</strong> Votre compte a été activé avec succès.</p>" +
                        "</div>" +
                        "<p>Vous pouvez maintenant vous connecter à votre espace personnel.</p>" +
                        "<p>Nous sommes ravis de vous compter parmi nos membres !</p>" +
                        "<p>À très bientôt sur la plateforme,<br>L'équipe SPORT PLATFORM</p>";

        return getHtmlEmailTemplate("Bienvenue sur SPORT PLATFORM !", content, "Se connecter", "http://localhost:4200/login");
    }

    public static String getAccountDeactivatedEmail() {
        String content =
                "<p>Bonjour,</p>" +
                        "<div class='warning-box'>" +
                        "<p><strong>⚠️ Information importante</strong></p>" +
                        "<p>Votre compte SPORT PLATFORM a été désactivé.</p>" +
                        "</div>" +
                        "<p>Pour plus d'informations, veuillez contacter notre support.</p>" +
                        "<p>Cordialement,<br>L'équipe SPORT PLATFORM</p>";

        return getHtmlEmailTemplate("Compte désactivé", content, "Contacter le support", "mailto:support@sportplatform.com");
    }

    public static String getAccountDeletedEmail() {
        String content =
                "<p>Bonjour,</p>" +
                        "<div class='info-box'>" +
                        "<p><strong>Confirmation de suppression</strong></p>" +
                        "<p>Votre compte a été supprimé de notre plateforme.</p>" +
                        "</div>" +
                        "<p>Nous espérons vous revoir bientôt !</p>" +
                        "<p>Cordialement,<br>L'équipe SPORT PLATFORM</p>";

        return getHtmlEmailTemplate("Compte supprimé", content, "Créer un nouveau compte", "http://localhost:4200/register");
    }

    public static String getPasswordResetEmail(String resetLink) {
        String content =
                "<p>Bonjour,</p>" +
                        "<p>Vous avez demandé la réinitialisation de votre mot de passe pour votre compte <span class='highlight'>SPORT PLATFORM</span>.</p>" +
                        "<div class='info-box'>" +
                        "<p><strong>Cliquez sur le lien ci-dessous pour réinitialiser votre mot de passe :</strong></p>" +
                        "</div>" +
                        "<div style='text-align: center; margin: 30px 0; padding: 15px; background-color: #f8f9fa; border-radius: 5px; word-break: break-all;'>" +
                        "<a href='" + resetLink + "' style='color: #667eea; font-weight: bold; text-decoration: none;'>" + resetLink + "</a>" +
                        "</div>" +
                        "<p style='color: #666; background-color: #fff3cd; padding: 10px; border-radius: 5px;'><small>⚠️ Ce lien expirera dans 15 minutes pour des raisons de sécurité.</small></p>" +
                        "<p>Si vous n'avez pas demandé cette réinitialisation, veuillez ignorer cet email et vous assurer que votre compte est sécurisé.</p>" +
                        "<p>Cordialement,<br>L'équipe SPORT PLATFORM</p>";

        return getHtmlEmailTemplate("Réinitialisation du mot de passe", content, null, null);
    }

    public static String getPasswordResetConfirmationEmail() {
        String content =
                "<p>Bonjour,</p>" +
                        "<div class='success-box'>" +
                        "<p>🔐 <strong>Votre mot de passe a été modifié avec succès !</strong></p>" +
                        "</div>" +
                        "<p>Si vous êtes à l'origine de cette modification, aucune action supplémentaire n'est requise.</p>" +
                        "<p>Si vous n'avez pas effectué cette modification, veuillez contacter immédiatement notre support.</p>" +
                        "<p>Cordialement,<br>L'équipe SPORT PLATFORM</p>";

        return getHtmlEmailTemplate("Mot de passe modifié", content, "Se connecter", "http://localhost:4200/login");
    }
}