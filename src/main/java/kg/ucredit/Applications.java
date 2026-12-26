package kg.ucredit;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Правила заявки. Всё проверяется здесь: данным из приложения клиента доверять нельзя. */
final class Applications {
    record Product(double rate, int max, int months) { }

    static final Map<String, Product> PRODUCTS = Map.of(
            "Потребительский", new Product(29.2, 1_000_000, 48), "Развитие бизнеса", new Product(29.59, 3_000_000, 60),
            "Кредит «Мигрант»", new Product(29.59, 3_000_000, 60), "Товар в кредит", new Product(29.2, 150_000, 24),
            "Сельское хозяйство", new Product(29.59, 3_000_000, 48));
    static final List<String> REASONS = List.of("Высокая долговая нагрузка", "Плохая кредитная история",
            "Паспорт не прошёл проверку", "Не подтверждён доход", "Другое");
    private static final Set<String> OPEN = Set.of("review", "docs", "approved");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm");

    private final Database db;
    private Runnable onNew = () -> { };

    Applications(Database db) {
        this.db = db;
    }

    /** Что сделать, когда пришла новая заявка. */
    void onNew(Runnable action) {
        onNew = action;
    }

    // ---- Клиент: видит и меняет только свои заявки ----

    synchronized JsonObject submit(String client, JsonObject in) {
        if (db.ofClient(client).stream().anyMatch(a -> OPEN.contains(status(a)))) throw new UserError(409, "У вас уже есть открытая заявка");
        Product p = PRODUCTS.get(text(in, "product", 60, true));
        if (p == null) throw new UserError(400, "Нет такого продукта");
        long amount = number(in, "amount", 10_000, p.max), months = number(in, "months", 1, p.months);
        String pin = text(in, "pin", 14, true);
        if (!pin.matches("[12]\\d{13}")) throw new UserError(400, "ПИН: 14 цифр, начинается с 1 или 2");
        int age = age(pin);
        if (age < 21 || age > 70) throw new UserError(400, "Кредит выдаётся с 21 до 70 лет");
        LocalDate passport = date(text(in, "passportTill", 10, true));
        if (passport.isBefore(LocalDate.now())) throw new UserError(400, "Паспорт просрочен");
        if (!in.has("consent") || !in.get("consent").isJsonPrimitive() || !in.get("consent").getAsBoolean()) throw new UserError(400, "Нужно согласие на проверку");

        JsonObject app = new JsonObject();
        for (String f : List.of("product", "purpose", "fio", "phone", "address", "branch", "source", "activity")) app.addProperty(f, text(in, f, 200, true));
        app.addProperty("phone2", text(in, "phone2", 30, false));
        app.addProperty("pin", pin);
        app.addProperty("age", age);
        app.addProperty("passportTill", passport.toString());
        app.addProperty("amount", amount);
        app.addProperty("months", months);
        app.addProperty("rate", p.rate);
        app.addProperty("monthly", Math.round(monthly(amount, p.rate, (int) months)));
        long income = number(in, "income", 0, 100_000_000), expenses = number(in, "expenses", 0, 100_000_000);
        app.addProperty("income", income);
        app.addProperty("expenses", expenses);
        JsonObject photos = new JsonObject(), sent = in.has("photos") && in.get("photos").isJsonObject() ? in.getAsJsonObject("photos") : new JsonObject();
        for (String f : List.of("front", "back", "selfie")) if (sent.has(f)) photos.addProperty(f, photo(sent.get(f)));
        app.add("photos", photos);
        app.add("checks", checks(app));
        app.addProperty("status", "review");
        app.addProperty("comment", "");
        app.addProperty("created", LocalDateTime.now().format(TIME));
        app.add("history", new JsonArray());
        note(app, "Заявка подписана кодом из SMS и отправлена");
        JsonObject saved = forClient(db.add(client, app));
        onNew.run();
        return saved;
    }

    synchronized List<JsonObject> ofClient(String client) {
        return db.ofClient(client).stream().map(Applications::forClient).toList();
    }

    synchronized JsonObject clientAction(String client, String id, String action, JsonObject in) {
        JsonObject app = db.ofClient(client).stream().filter(a -> a.get("id").getAsString().equals(id)).findFirst()
                .orElseThrow(() -> new UserError(404, "Заявка не найдена"));
        switch (action) {
            case "cancel" -> { need(app, OPEN); set(app, "cancelled", "Клиент отменил заявку"); }
            case "docs" -> {
                need(app, Set.of("docs"));
                app.addProperty("extraDoc", photo(in.get("photo")));
                app.addProperty("comment", "");
                set(app, "review", "Клиент дозагрузил документы");
            }
            case "sign" -> {
                need(app, Set.of("approved"));
                app.addProperty("issued", LocalDate.now().toString());
                set(app, "issued", "Клиент подписал договор кодом из SMS, средства выданы");
            }
            default -> throw new UserError(404, "Нет такого действия");
        }
        db.save(app);
        return forClient(app);
    }

    /** Клиенту не отдаём причину отказа, результаты проверок, историю и фото. */
    private static JsonObject forClient(JsonObject app) {
        JsonObject out = app.deepCopy();
        for (String f : List.of("reason", "checks", "history", "photos", "extraDoc", "pin", "age")) out.remove(f);
        return out;
    }

    // ---- Сотрудник ----

    synchronized List<JsonObject> queue() {
        return db.all().stream().map(a -> {
            JsonObject row = new JsonObject();
            for (String f : List.of("id", "fio", "product", "amount", "months", "status", "created")) row.add(f, a.get(f));
            return row;
        }).toList();
    }

    synchronized JsonObject details(String id) {
        JsonObject app = db.byId(id);
        if (app == null) throw new UserError(404, "Заявка не найдена");
        return app;
    }

    synchronized JsonObject decide(String id, String staff, JsonObject in) {
        JsonObject app = details(id);
        need(app, Set.of("review", "docs"));
        String comment = text(in, "comment", 500, false);
        switch (text(in, "status", 20, true)) {
            case "approved" -> {
                long amount = number(in, "amount", 10_000, app.get("amount").getAsLong());
                app.addProperty("approvedAmount", amount);
                app.addProperty("comment", comment);
                set(app, "approved", "Одобрено " + amount + " сом · " + staff);
            }
            case "docs" -> {
                if (comment.isEmpty()) throw new UserError(400, "Напишите, какие документы нужны");
                app.addProperty("comment", comment);
                set(app, "docs", "Запрошены документы: " + comment + " · " + staff);
            }
            case "rejected" -> {
                String reason = text(in, "reason", 100, true);
                if (!REASONS.contains(reason)) throw new UserError(400, "Выберите причину из списка");
                app.addProperty("reason", reason);
                app.addProperty("comment", "");
                set(app, "rejected", "Отказ: " + reason + " · " + staff);
            }
            default -> throw new UserError(400, "Нет такого решения");
        }
        db.save(app);
        return app;
    }

    // ---- Проверки ----

    private static String status(JsonObject app) {
        return app.get("status").getAsString();
    }

    private static void need(JsonObject app, Set<String> allowed) {
        if (!allowed.contains(status(app))) throw new UserError(409, "Статус заявки уже изменился. Обновите экран");
    }

    private static void set(JsonObject app, String status, String text) {
        app.addProperty("status", status);
        note(app, text);
    }

    private static void note(JsonObject app, String text) {
        JsonObject n = new JsonObject();
        n.addProperty("t", LocalDateTime.now().format(TIME));
        n.addProperty("note", text);
        app.getAsJsonArray("history").add(n);
    }

    static String text(JsonObject in, String field, int max, boolean required) {
        JsonElement e = in.get(field);
        String v = e == null || !e.isJsonPrimitive() ? "" : e.getAsString().strip();
        if (required && v.isEmpty()) throw new UserError(400, "Заполните все поля анкеты");
        if (v.length() > max) throw new UserError(400, "Слишком длинный текст в анкете");
        return v;
    }

    private static long number(JsonObject in, String field, long min, long max) {
        try {
            long v = in.get(field).getAsBigDecimal().longValueExact();
            if (v >= min && v <= max) return v;
        } catch (RuntimeException ignored) {
            // не число: та же ошибка ниже
        }
        throw new UserError(400, "Число должно быть от " + min + " до " + max);
    }

    private static String photo(JsonElement e) {
        String v = e == null || !e.isJsonPrimitive() ? "" : e.getAsString();
        if (!v.matches("data:image/(jpeg|png|webp);base64,[A-Za-z0-9+/=]+")) throw new UserError(400, "Фото должно быть в формате JPG, PNG или WebP");
        return v;
    }

    private static LocalDate date(String iso) {
        try {
            return LocalDate.parse(iso);
        } catch (DateTimeParseException e) {
            throw new UserError(400, "Проверьте срок паспорта");
        }
    }

    /** ПИН: пол, затем ДДММГГГГ. */
    static int age(String pin) {
        try {
            LocalDate born = LocalDate.of(Integer.parseInt(pin.substring(5, 9)), Integer.parseInt(pin.substring(3, 5)), Integer.parseInt(pin.substring(1, 3)));
            return Period.between(born, LocalDate.now()).getYears();
        } catch (java.time.DateTimeException e) {
            return 0;
        }
    }

    static double monthly(double amount, double rate, int months) {
        double r = rate / 100 / 12;
        return amount * r / (1 - Math.pow(1 + r, -months));
    }

    /** Подставные ответы: ни к Тундуку, ни к бюро демо не обращается. */
    private static JsonObject checks(JsonObject app) {
        JsonObject photos = app.getAsJsonObject("photos"), out = new JsonObject();
        boolean seen = photos.has("front") && photos.has("selfie");
        long income = app.get("income").getAsLong(), debt = app.get("expenses").getAsLong();
        out.add("passport", check(seen, seen ? "Имитация: лицо на селфи совпадает с фото в паспорте" : "Фото паспорта и селфи не загружены, проверьте личность в филиале"));
        out.add("tunduk", check(true, "Имитация: ФИО и ПИН подтверждены. Паспорт действителен до " + LocalDate.parse(app.get("passportTill").getAsString()).format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))));
        out.add("bureau", check(debt * 2 < income, "Имитация: рейтинг " + (debt * 2 < income ? "B+" : "C")));
        return out;
    }

    private static JsonObject check(boolean ok, String text) {
        JsonObject c = new JsonObject();
        c.addProperty("ok", ok);
        c.addProperty("text", text);
        return c;
    }
}
