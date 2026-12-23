package com.shopsphere.service;

import com.shopsphere.entity.Notification;
import com.shopsphere.entity.User;
import com.shopsphere.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final JavaMailSender mailSender;

    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;

    public NotificationService(NotificationRepository notificationRepository, JavaMailSender mailSender) {
        this.notificationRepository = notificationRepository;
        this.mailSender = mailSender;
    }

    public void notifyUser(User user, String title, String message) {
        Notification notif = new Notification();
        notif.setUser(user);
        notif.setTitle(title);
        notif.setMessage(message);
        notif.setChannel("EMAIL");
        notificationRepository.save(notif);

        if (mailEnabled) {
            try {
                SimpleMailMessage mail = new SimpleMailMessage();
                mail.setTo(user.getEmail());
                mail.setSubject("ShopSphere: " + title);
                mail.setText(message);
                mailSender.send(mail);
            } catch (Exception ex) {
                log.warn("Email send skipped/failed for {}: {}", user.getEmail(), ex.getMessage());
            }
        } else {
            log.info("[NOTIFICATION LOG] To: {} | {} -> {}", user.getEmail(), title, message);
        }
    }
}
