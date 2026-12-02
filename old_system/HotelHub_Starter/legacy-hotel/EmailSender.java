/** Pretend SMTP client. */
public class EmailSender {
    public void send(String to, String subject, String htmlBody) {
        System.out.println("[SMTP] To: " + to + " | Subject: " + subject);
        System.out.println("[SMTP] " + htmlBody);
    }
}
