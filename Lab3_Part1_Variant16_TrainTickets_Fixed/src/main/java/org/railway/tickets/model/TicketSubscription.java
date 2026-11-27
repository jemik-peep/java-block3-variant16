package org.railway.tickets.model;

import org.railway.tickets.exception.InsufficientFundsException;
import org.railway.tickets.exception.InvalidSubscriptionException;
import org.railway.tickets.exception.PromoCodeExpiredException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class TicketSubscription {
    protected final String passengerName;
    protected final String carriageClass;
    protected final double baseTicketPrice;
    protected double balance;
    protected final List<PromoCode> appliedPromos = new ArrayList<>();

    protected TicketSubscription(String passengerName, String carriageClass, double baseTicketPrice, double balance) {
        if (passengerName == null || passengerName.isBlank()) {
            throw new InvalidSubscriptionException("ФИО пассажира / название организации не может быть пустым.");
        }
        if (carriageClass == null || carriageClass.isBlank()) {
            throw new InvalidSubscriptionException("Класс вагона не может быть пустым.");
        }
        if (Double.isNaN(baseTicketPrice) || Double.isInfinite(baseTicketPrice) || baseTicketPrice <= 0.0) {
            throw new InvalidSubscriptionException(
                    "Базовая стоимость билета должна быть строго больше 0. Передано: " + baseTicketPrice
            );
        }
        if (Double.isNaN(balance) || Double.isInfinite(balance) || balance < 0.0) {
            throw new InvalidSubscriptionException("Баланс / лимит клиента не может быть отрицательным.");
        }
        this.passengerName = passengerName;
        this.carriageClass = carriageClass;
        this.baseTicketPrice = baseTicketPrice;
        this.balance = balance;
    }

    public void addPromo(PromoCode promo) {
        if (promo == null) {
            throw new IllegalArgumentException("Переданный промокод не может быть null.");
        }
        appliedPromos.add(promo);
    }

    public List<PromoCode> getAppliedPromos() {
        return Collections.unmodifiableList(appliedPromos);
    }

    protected double getCarriageMultiplier() {
        return switch (carriageClass.trim().toLowerCase()) {
            case "плацкарт" -> 1.0;
            case "купе" -> 1.7;
            case "св" -> 2.8;
            default -> throw new InvalidSubscriptionException("Неизвестный класс вагона: " + carriageClass);
        };
    }

    protected static double roundMoney(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    public void charge(double amount) throws InsufficientFundsException {
        if (balance < amount) {
            throw new InsufficientFundsException(
                    "Недостаточно средств у '" + passengerName + "': требуется "
                            + String.format("%.2f", amount) + " руб., доступно "
                            + String.format("%.2f", balance) + " руб."
            );
        }
        balance = roundMoney(BigDecimal.valueOf(balance).subtract(BigDecimal.valueOf(amount)));
    }

    public abstract double calculateBillingPrice() throws PromoCodeExpiredException;

    public double calculateBillingPrice(LocalDate date) throws PromoCodeExpiredException {
        for (PromoCode promo : appliedPromos) {
            promo.validateNotExpired(date);
        }
        return calculateBillingPrice();
    }

    public String getPassengerName() {
        return passengerName;
    }

    public String getCarriageClass() {
        return carriageClass;
    }

    public double getBaseTicketPrice() {
        return baseTicketPrice;
    }

    public double getBalance() {
        return balance;
    }
}
