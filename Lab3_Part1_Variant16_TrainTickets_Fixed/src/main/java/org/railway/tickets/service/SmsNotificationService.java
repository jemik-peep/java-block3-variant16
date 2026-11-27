package org.railway.tickets.service;

public class SmsNotificationService implements NotificationService {
    @Override
    public void sendNotification(String recipient, String message) {
        System.out.println("[SMS -> " + recipient + "] " + message);
    }
}
