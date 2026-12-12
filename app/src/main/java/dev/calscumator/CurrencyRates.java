package dev.calscumator;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.MathContext;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.json.JSONException;
import org.json.JSONObject;

final class CurrencyRates {
    private static final String RATE_URL = "https://api.coinbase.com/v2/exchange-rates?currency=USD";
    private final Map<String, BigDecimal> rates = new HashMap<>();
    final long checkedAtMillis;

    private CurrencyRates(String response) throws JSONException {
        JSONObject data = new JSONObject(response).getJSONObject("data");
        if (!"USD".equals(data.getString("currency"))) throw new JSONException("Unexpected base currency");
        JSONObject quotes = data.getJSONObject("rates");
        rates.put("USD", BigDecimal.ONE);
        for (Conversions.Unit unit : Conversions.Category.CURRENCY.units) {
            if ("USD".equals(unit.name) || !quotes.has(unit.name)) continue;
            BigDecimal rate = new BigDecimal(quotes.getString(unit.name));
            if (rate.signum() > 0) rates.put(unit.name, rate);
        }
        if (rates.size() <= 1) throw new JSONException("No exchange rates received");
        checkedAtMillis = System.currentTimeMillis();
    }

    static CurrencyRates fetch() throws IOException, JSONException {
        HttpURLConnection connection = (HttpURLConnection) new URL(RATE_URL).openConnection();
        connection.setConnectTimeout(7000);
        connection.setReadTimeout(7000);
        connection.setUseCaches(false);
        connection.setRequestProperty("Cache-Control", "no-cache");
        try {
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                throw new IOException("Exchange rate service returned " + connection.getResponseCode());
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    connection.getInputStream(), StandardCharsets.UTF_8))) {
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) response.append(line);
                return new CurrencyRates(response.toString());
            }
        } finally {
            connection.disconnect();
        }
    }

    BigDecimal rate(String from, String to) {
        if (from.equals(to)) return BigDecimal.ONE;
        BigDecimal fromRate = rates.get(from);
        BigDecimal toRate = rates.get(to);
        if (fromRate == null || toRate == null) return null;
        return toRate.divide(fromRate, MathContext.DECIMAL128);
    }

}
