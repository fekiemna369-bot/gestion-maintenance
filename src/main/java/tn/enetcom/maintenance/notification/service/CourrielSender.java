package tn.enetcom.maintenance.notification.service;

import jakarta.mail.*;
import jakarta.mail.internet.*;
import java.util.Properties;

public final class CourrielSender {
    private CourrielSender() {}
    public static void envoyer(String destinataire,String message) throws MessagingException {
        String host=System.getenv("MAINTENANCE_SMTP_HOST");
        String from=System.getenv("MAINTENANCE_SMTP_FROM");
        if (host==null || from==null) throw new MessagingException("SMTP non configuré");
        String user=System.getenv("MAINTENANCE_SMTP_USER");
        String password=System.getenv("MAINTENANCE_SMTP_PASSWORD");
        Properties p=new Properties();
        p.put("mail.smtp.host",host);
        p.put("mail.smtp.port",System.getenv().getOrDefault("MAINTENANCE_SMTP_PORT","587"));
        p.put("mail.smtp.starttls.enable",System.getenv().getOrDefault("MAINTENANCE_SMTP_STARTTLS","true"));
        p.put("mail.smtp.connectiontimeout","10000");
        p.put("mail.smtp.timeout","10000");
        p.put("mail.smtp.writetimeout","10000");
        if (user!=null) p.put("mail.smtp.auth","true");
        Session session=Session.getInstance(p);
        MimeMessage mail=new MimeMessage(session);
        mail.setFrom(new InternetAddress(from));
        mail.setRecipient(Message.RecipientType.TO,new InternetAddress(destinataire));
        mail.setSubject("Maintenance - notification","UTF-8");
        mail.setText(message,"UTF-8");
        if (user==null) Transport.send(mail); else Transport.send(mail,user,password);
    }
}

