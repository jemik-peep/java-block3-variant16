package org.railway.tickets;

import lombok.extern.slf4j.Slf4j;
import net.datafaker.Faker;
import org.railway.tickets.billing.TicketBilling;
import org.railway.tickets.exception.DuplicateSubscriptionException;
import org.railway.tickets.exception.InsufficientFundsException;
import org.railway.tickets.exception.PromoCodeExpiredException;
import org.railway.tickets.exception.SubscriptionNotFoundException;
import org.railway.tickets.model.CorporateTicketSubscription;
import org.railway.tickets.model.PassengerTicketSubscription;
import org.railway.tickets.model.PromoCode;
import org.railway.tickets.model.TicketOption;
import org.railway.tickets.model.TicketSubscription;
import org.railway.tickets.service.EmailNotificationService;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.stream.IntStream;

@Slf4j
public class Main {
    private static final int GENERATED_COUNT = 55;

    public static void main(String[] args) {
        log.info("Лабораторная работа №3, часть 2. Вариант 16 — Продажа железнодорожных билетов");

        TicketBilling billing = new TicketBilling(new EmailNotificationService());
        String sampleRegisteredEmail = generateFakeData(billing, GENERATED_COUNT);

        log.info("Загружено записей в базу HashMap: {}", billing.getDatabaseSize());

        try {
            double paid = billing.processPaymentByEmail(sampleRegisteredEmail);
            log.info("Успешно оплачен заказ по email {}: {} руб.", sampleRegisteredEmail, String.format("%.2f", paid));
        } catch (SubscriptionNotFoundException | PromoCodeExpiredException | InsufficientFundsException e) {
            log.error("Ошибка при оплате существующего заказа: {}", e.getMessage());
        }

        List<TicketSubscription> vipClients = billing.findVipClients(7000.0);
        double potentialRevenue = billing.calculateTotalRevenue();
        long svCount = billing.countByCarriageClass("СВ");
        Map<String, List<TicketSubscription>> groupedByClass = billing.groupClientsByCarriageClass();

        log.info("=== Аналитика базы заказов (Stream API) ===");
        log.info("VIP-клиентов (чек > 7000 руб.): {}", vipClients.size());
        log.info("Потенциальная выручка по всем записям базы: {} руб.", String.format("%.2f", potentialRevenue));
        log.info("Заказов в классе СВ: {}", svCount);
        groupedByClass.forEach((carriageClass, list) ->
                log.info("Класс {}: {} заказов", carriageClass, list.size())
        );

        TicketBilling.printStats();
    }

    public static String generateFakeData(TicketBilling billing, int count) {
        Faker faker = new Faker(new Locale("ru"));
        Random random = new Random(16L);
        String[] classes = {"Плацкарт", "Купе", "СВ"};
        String[] optionNames = {"Постельное бельё", "Горячий обед", "Трансфер до вокзала", "Приоритетная посадка"};
        double[] optionPrices = {250.0, 450.0, 900.0, 300.0};
        String[] promoCodes = {"RZD10", "EXPRESS15", "TRAVEL5", "RAIL20"};
        double[] promoDiscounts = {10.0, 15.0, 5.0, 20.0};

        String[] firstEmailHolder = new String[1];

        IntStream.range(0, count).forEach(i -> {
            String fullName = faker.name().fullName();
            String uniqueEmail = faker.internet().emailAddress("user" + (i + 1) + "_" + faker.number().digits(6));
            String carriage = classes[i % classes.length];
            double basePrice = 1500.0 + random.nextInt(25) * 100.0;
            double balance = 50000.0;

            TicketSubscription sub;
            if (i % 4 == 0) {
                int seats = 2 + random.nextInt(4);
                double corpDiscount = 10.0;
                sub = new CorporateTicketSubscription(
                        "ООО «" + faker.company().name().replace("\"", "") + "»",
                        carriage,
                        basePrice,
                        balance,
                        seats,
                        corpDiscount
                );
            } else {
                sub = new PassengerTicketSubscription(fullName, carriage, basePrice, balance);
            }

            int optIdx1 = random.nextInt(optionNames.length);
            int optIdx2 = (optIdx1 + 1 + random.nextInt(optionNames.length - 1)) % optionNames.length;
            sub.addOption(new TicketOption(optionNames[optIdx1], optionPrices[optIdx1]));
            sub.addOption(new TicketOption(optionNames[optIdx2], optionPrices[optIdx2]));

            int promoIdx = i % promoCodes.length;
            sub.addPromo(new PromoCode(
                    promoCodes[promoIdx],
                    "Акция Варианта 16",
                    promoDiscounts[promoIdx],
                    LocalDate.now().plusMonths(3)
            ));

            try {
                billing.registerSubscription(uniqueEmail, sub);
                if (firstEmailHolder[0] == null) {
                    firstEmailHolder[0] = uniqueEmail;
                }
            } catch (DuplicateSubscriptionException e) {
                log.warn("Дубликат при генерации {}: {}", uniqueEmail, e.getMessage());
            }
        });

        return firstEmailHolder[0];
    }
}
