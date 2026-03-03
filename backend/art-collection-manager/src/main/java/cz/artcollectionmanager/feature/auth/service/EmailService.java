package cz.artcollectionmanager.feature.auth.service;

public interface EmailService {

    void sendEmailVerification(String to, String firstName, String verificationUrl);

    void sendEmailVerificationResend(String to, String firstName, String verificationUrl);

    void sendPasswordReset(String to, String firstName, String resetUrl);
}
