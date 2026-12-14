package shop;

import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public enum Validator {
    EMAIL("Email",
            "^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$",
            "локальна частина з літер, цифр та символів . _ % + -, далі один символ @, домен із крапкою та зона з 2 і більше літер",
            String::trim),
    PHONE("Телефон",
            "^(?:\\+38)?0\\d{9}$",
            "український номер: необов'язковий код +38, нуль і ще 9 цифр (пробіли, дужки й дефіси ігноруються)",
            s -> s.replaceAll("[\\s()-]", "")),
    SKU("Артикул",
            "^(ELE|CLO|BOK)-(\\d{4})$",
            "префікс категорії (ELE, CLO або BOK), дефіс і чотири цифри; регістр не враховується",
            s -> s.trim().toUpperCase()),
    CUSTOMER_NAME("Ім'я покупця",
            "^\\p{Lu}\\p{L}+(?:[ '-]\\p{Lu}\\p{L}+)+$",
            "щонайменше два слова, кожне з великої літери; допускаються пробіл, апостроф і дефіс між частинами",
            s -> s.trim().replaceAll("\\s+", " ")),
    PRICE("Ціна",
            "^\\d{1,7}(?:[.,]\\d{1,2})?$",
            "невід'ємне число до 7 цифр, необов'язкова дробова частина з 1-2 цифр після крапки або коми",
            String::trim);

    private final String label;
    private final Pattern pattern;
    private final String explanation;
    private final UnaryOperator<String> normalizer;

    Validator(String label, String regex, String explanation, UnaryOperator<String> normalizer) {
        this.label = label;
        this.pattern = Pattern.compile(regex);
        this.explanation = explanation;
        this.normalizer = normalizer;
    }

    public String getLabel() {
        return label;
    }

    public String getRegex() {
        return pattern.pattern();
    }

    public String getExplanation() {
        return explanation;
    }

    public String normalize(String value) {
        return value == null ? "" : normalizer.apply(value);
    }

    public Matcher matcher(String value) {
        return pattern.matcher(normalize(value));
    }

    public boolean isValid(String value) {
        return matcher(value).matches();
    }

    public String require(String value) {
        String normalized = normalize(value);
        if (!pattern.matcher(normalized).matches()) {
            throw new InvalidInputException(label, value,
                    "Некоректне значення поля \"" + label + "\": \"" + value + "\". Очікується: " + explanation);
        }
        return normalized;
    }

    public static String canonicalPhone(String normalized) {
        return normalized.startsWith("+") ? normalized : "+38" + normalized;
    }
}
