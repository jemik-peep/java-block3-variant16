package org.railway.tickets;

import org.railway.tickets.billing.TicketBilling;
import org.railway.tickets.exception.DuplicateSubscriptionException;
import org.railway.tickets.exception.InsufficientFundsException;
import org.railway.tickets.exception.InvalidEmailException;
import org.railway.tickets.exception.InvalidPromoCodeException;
import org.railway.tickets.exception.InvalidSubscriptionException;
import org.railway.tickets.exception.PromoCodeExpiredException;
import org.railway.tickets.exception.SubscriptionNotFoundException;
import org.railway.tickets.model.CorporateTicketSubscription;
import org.railway.tickets.model.PassengerTicketSubscription;
import org.railway.tickets.model.PromoCode;
import org.railway.tickets.model.TicketSubscription;
import org.railway.tickets.service.EmailNotificationService;

import java.time.LocalDate;

public class Main {
    public static void main(String[] args) {
        System.out.println("Лабораторная работа №3, часть 1. Вариант 16 — Продажа железнодорожных билетов");

        TicketBilling billing = new TicketBilling(new EmailNotificationService());

        try {
            PromoCode promoWelcome = new PromoCode("RZD10", "Приветственная скидка 10%", 10.0, LocalDate.now().plusMonths(2));
            PromoCode promoStudent = new PromoCode("STUDENT15", "Студенческий тариф 15%", 15.0, LocalDate.now().plusMonths(1));
            PromoCode promoCorp = new PromoCode("CORP5", "Дополнительная скидка партнёра 5%", 5.0, LocalDate.now().plusMonths(6));

            TicketSubscription passenger1 = new PassengerTicketSubscription("Иван Иванов", "Купе", 2000.0, 5000.0);
            passenger1.addPromo(promoWelcome);
            passenger1.addPromo(promoStudent);

            TicketSubscription corp1 = new CorporateTicketSubscription("ООО «ТехноТранс»", "СВ", 2000.0, 25000.0, 3, 10.0);
            corp1.addPromo(promoCorp);

            TicketSubscription passengerLowBalance = new PassengerTicketSubscription("Петр Сидоров", "СВ", 2000.0, 1000.0);

            billing.registerSubscription("ivanov@mail.ru", passenger1);
            billing.registerSubscription("corp@technotrans.ru", corp1);
            billing.registerSubscription("sidorov@mail.ru", passengerLowBalance);

            System.out.println("\n--- Сценарий 1: Успешная оплата существующих заказов ---");
            billing.processPaymentByEmail("ivanov@mail.ru");
            billing.processPaymentByEmail("corp@technotrans.ru");

            System.out.println("\n--- Проверка дубликата Email при регистрации ---");
            try {
                billing.registerSubscription("ivanov@mail.ru", passenger1);
            } catch (DuplicateSubscriptionException e) {
                System.out.println("Перехвачено DuplicateSubscriptionException: " + e.getMessage());
            }

            System.out.println("\n--- Проверка нехватки средств на балансе ---");
            try {
                billing.processPaymentByEmail("sidorov@mail.ru");
            } catch (InsufficientFundsException e) {
                System.out.println("Перехвачено InsufficientFundsException: " + e.getMessage());
            }

            System.out.println("\n--- Проверка просроченного промокода ---");
            try {
                TicketSubscription expiredCase = new PassengerTicketSubscription("Анна Смирнова", "Плацкарт", 2000.0, 4000.0);
                PromoCode oldPromo = new PromoCode("OLD2025", "Архивная акция", 20.0, LocalDate.now().minusDays(5));
                expiredCase.addPromo(oldPromo);
                billing.registerSubscription("smirnova@mail.ru", expiredCase);
                billing.processPaymentByEmail("smirnova@mail.ru");
            } catch (PromoCodeExpiredException e) {
                System.out.println("Перехвачено PromoCodeExpiredException: " + e.getMessage());
            }

        } catch (Exception e) {
            System.out.println("Ошибка инициализации данных: " + e.getMessage());
        } finally {
            System.out.println("[finally] Блок инициализации и первичных проверок завершён.");
        }

        System.out.println("\n--- Сценарий 2: Оплата несуществующего Email (SubscriptionNotFoundException) ---");
        try {
            billing.processPaymentByEmail("fake@mail.com");
        } catch (SubscriptionNotFoundException e) {
            System.out.println("Перехвачено проверяемое исключение: " + e.getMessage());
        } catch (PromoCodeExpiredException | InsufficientFundsException e) {
            System.out.println("Ошибка обработки платежа: " + e.getMessage());
        }

        System.out.println("\n--- Сценарий 3: Создание заказа с отрицательной стоимостью (InvalidSubscriptionException) ---");
        try {
            new PassengerTicketSubscription("Ошибочный Пассажир", "Купе", -1500.0, 3000.0);
        } catch (InvalidSubscriptionException e) {
            System.out.println("Перехвачено непроверяемое исключение: " + e.getMessage());
        }

        System.out.println("\n--- Дополнительные проверки (некорректный промокод и Email) ---");
        try {
            new PromoCode("bad code", "Пробелы запрещены", 150.0, LocalDate.now().plusDays(10));
        } catch (InvalidPromoCodeException e) {
            System.out.println("Перехвачено InvalidPromoCodeException: " + e.getMessage());
        }

        try {
            billing.registerSubscription("invalid-email-without-at",
                    new PassengerTicketSubscription("Тест", "Плацкарт", 1500.0, 2000.0));
        } catch (InvalidEmailException | DuplicateSubscriptionException e) {
            System.out.println("Перехвачено InvalidEmailException: " + e.getMessage());
        }

        System.out.println();
        TicketBilling.printStats();
    }
}
