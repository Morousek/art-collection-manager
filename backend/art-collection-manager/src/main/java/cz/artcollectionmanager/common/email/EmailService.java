package cz.artcollectionmanager.common.email;

public interface EmailService {

    void sendEmailVerification(String to, String firstName, String verificationUrl);

    void sendEmailVerificationResend(String to, String firstName, String verificationUrl);

    void sendPasswordReset(String to, String firstName, String resetUrl);

    void sendInvitation(String to, String inviterName, String organizationName, String acceptUrl);
}
