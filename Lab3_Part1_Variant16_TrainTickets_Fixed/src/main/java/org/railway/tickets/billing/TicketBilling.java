package org.railway.tickets.billing;

import org.railway.tickets.exception.DuplicateSubscriptionException;
import org.railway.tickets.exception.InsufficientFundsException;
import org.railway.tickets.exception.InvalidEmailException;
import org.railway.tickets.exception.PromoCodeExpiredException;
import org.railway.tickets.exception.SubscriptionNotFoundException;
import org.railway.tickets.model.TicketSubscription;
import org.railway.tickets.service.NotificationService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

public class TicketBilling {
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private final Map<String, TicketSubscription> database = new HashMap<>();
    private final NotificationService notificationService;

    private static int paidOrdersCount = 0;
    private static BigDecimal totalRevenue = BigDecimal.ZERO;

    public TicketBilling(NotificationService notificationService) {
        if (notificationService == null) {
            throw new IllegalArgumentException("Сервис уведомлений не может быть null.");
        }
        this.notificationService = notificationService;
    }

    public void registerSubscription(String email, TicketSubscription sub) throws DuplicateSubscriptionException {
        validateEmail(email);
        if (sub == null) {
            throw new IllegalArgumentException("Объект билета/подписки не может быть null.");
        }
        String normalizedEmail = email.trim().toLowerCase();
        if (database.containsKey(normalizedEmail)) {
            throw new DuplicateSubscriptionException(
                    "Пользователь с email '" + normalizedEmail + "' уже зарегистрирован в системе продаж билетов!"
            );
        }
        database.put(normalizedEmail, sub);
    }

    public double processPaymentByEmail(String email)
            throws SubscriptionNotFoundException, PromoCodeExpiredException, InsufficientFundsException {
        validateEmail(email);
        String normalizedEmail = email.trim().toLowerCase();
        TicketSubscription sub = database.get(normalizedEmail);

        if (sub == null) {
            throw new SubscriptionNotFoundException(
                    "Пользователь с email " + normalizedEmail + " не зарегистрирован в RailwayTickets!"
            );
        }

        double amountToPay = sub.calculateBillingPrice();
        sub.charge(amountToPay);

        paidOrdersCount++;
        totalRevenue = totalRevenue.add(BigDecimal.valueOf(amountToPay));

        String msg = String.format(
                "Оплата железнодорожного билета (%s, вагон: %s) на сумму %.2f руб. прошла успешно. Остаток: %.2f руб.",
                sub.getPassengerName(), sub.getCarriageClass(), amountToPay, sub.getBalance()
        );
        notificationService.sendNotification(normalizedEmail, msg);
        return amountToPay;
    }

    private void validateEmail(String email) {
        if (email == null || email.isBlank() || !EMAIL_PATTERN.matcher(email.trim()).matches()) {
            throw new InvalidEmailException("Некорректный формат Email: '" + email + "'");
        }
    }

    public static int getPaidOrdersCount() {
        return paidOrdersCount;
    }

    public static double getTotalRevenue() {
        return totalRevenue.setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    public static void printStats() {
        System.out.println("=== Статистика кассы железнодорожных билетов (Maven / Collections) ===");
        System.out.println("Оплачено заказов: " + paidOrdersCount);
        System.out.printf("Общая выручка: %.2f руб.%n", getTotalRevenue());
    }
}
