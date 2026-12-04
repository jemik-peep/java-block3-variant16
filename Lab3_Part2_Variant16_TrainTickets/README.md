# Лабораторная работа №3 (Часть 2) — Вариант 16 (Продажа железнодорожных билетов)

## Стек и этапы модернизации
1. **Maven (`pom.xml`)**: версии вынесены в `<properties>`, подключены `lombok` (`provided`), `datafaker`, `junit-jupiter` и `maven-shade-plugin` с `<mainClass>org.railway.tickets.Main</mainClass>`.
2. **Project Lombok**: аннотации `@Getter`, `@Setter`, `@ToString`, `@Builder` / `@SuperBuilder`, `@Slf4j` в моделях и сервисах.
3. **Datafaker**: генерация 55 уникальных пассажиров/корпоративных заказов со случайными ФИО, Email, допуслугами (`TicketOption`) и промокодами (`PromoCode`) в `HashMap`.
4. **Stream API**: аналитика (`findVipClients`, `calculateTotalRevenue`, `countByCarriageClass`, `groupClientsByCarriageClass`) без циклов `for`/`while`, с использованием лямбда-выражений и ссылок на методы (`::`).
5. **JUnit 5**: модульные тесты в `src/test/java` по паттерну `Arrange - Act - Assert`.

## Запуск
- Тесты: `mvn clean test`
- Сборка JAR: `mvn package`
- Запуск JAR: `java -jar target/railway-tickets-v16.jar`
