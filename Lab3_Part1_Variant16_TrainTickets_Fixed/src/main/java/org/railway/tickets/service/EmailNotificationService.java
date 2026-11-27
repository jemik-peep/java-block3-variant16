package org.railway.tickets.service;

public class EmailNotificationService implements NotificationService {
    @Override
    public void sendNotification(String recipient, String message) {
        System.out.println("[EMAIL -> " + recipient + "] " + message);
    }
}
