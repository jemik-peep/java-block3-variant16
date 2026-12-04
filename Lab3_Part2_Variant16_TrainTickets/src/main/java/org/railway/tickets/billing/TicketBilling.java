package org.railway.tickets.billing;

import lombok.extern.slf4j.Slf4j;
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
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.regex.Pattern;

@Slf4j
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

    public int getDatabaseSize() {
        return database.size();
    }

    public double processPaymentByEmail(String email)
            throws SubscriptionNotFoundException, PromoCodeExpiredException, InsufficientFundsException {
        validateEmail(email);
        String normalizedEmail = email.trim().toLowerCase();
        TicketSubscription sub = database.get(normalizedEmail);

        if (sub == null) {
            throw new SubscriptionNotFoundException(
                    "Пользователь с email " + normalizedEmail + " не зарегистрирован в системе продаж билетов!"
            );
        }

        double amountToPay = sub.calculateBillingPrice();
        sub.charge(amountToPay);

        paidOrdersCount++;
        totalRevenue = totalRevenue.add(BigDecimal.valueOf(amountToPay));

        String msg = String.format(
                "Оплата билета (%s, вагон: %s) на сумму %.2f руб. прошла успешно. Остаток: %.2f руб.",
                sub.getPassengerName(), sub.getCarriageClass(), amountToPay, sub.getBalance()
        );
        notificationService.sendNotification(normalizedEmail, msg);
        return amountToPay;
    }

    public List<TicketSubscription> findVipClients(double minPrice) {
        return database.values().stream()
                .filter(sub -> {
                    try {
                        return sub.calculateBillingPrice() > minPrice;
                    } catch (PromoCodeExpiredException e) {
                        log.warn("Пропущен заказ с просроченным промокодом при фильтрации: {}", e.getMessage());
                        return false;
                    }
                })
                .toList();
    }

    public double calculateTotalRevenue() {
        double sum = database.values().stream()
                .mapToDouble(this::safeCalculatePrice)
                .sum();
        return BigDecimal.valueOf(sum).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private double safeCalculatePrice(TicketSubscription sub) {
        try {
            return sub.calculateBillingPrice();
        } catch (PromoCodeExpiredException e) {
            log.warn("Просроченный промокод у {}: {}", sub.getPassengerName(), e.getMessage());
            return 0.0;
        }
    }

    public long countByCarriageClass(String carriageClass) {
        String target = carriageClass.trim().toUpperCase();
        return database.values().stream()
                .filter(sub -> sub.getNormalizedCarriageClass().equals(target))
                .count();
    }

    public Map<String, List<TicketSubscription>> groupClientsByCarriageClass() {
        return database.values().stream()
                .collect(Collectors.groupingBy(TicketSubscription::getNormalizedCarriageClass));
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
        log.info("=== Статистика проведённых оплат ===");
        log.info("Оплачено заказов: {}", paidOrdersCount);
        log.info("Сумма оплаченных заказов: {} руб.", String.format("%.2f", getTotalRevenue()));
    }
}
