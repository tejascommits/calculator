package dev.calscumator;

import android.content.Context;
import android.content.SharedPreferences;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.regex.Pattern;

final class ShortcutWebsite {
    private static final String URL_KEY = "one_plus_website";
    private static final Pattern URL_SCHEME = Pattern.compile("^[a-zA-Z][a-zA-Z0-9+.-]*://");

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences("MainActivity", Context.MODE_PRIVATE);
    }

    static String load(Context context) {
        return preferences(context).getString(URL_KEY, "");
    }

    static void save(Context context, String address) {
        preferences(context).edit().putString(URL_KEY, address).apply();
    }

    static String normalize(String input) {
        String address = input.trim();
        if (address.isEmpty()) return "";
        if (address.startsWith("//")) {
            address = "https:" + address;
        } else if (!URL_SCHEME.matcher(address).find()) {
            address = "https://" + address;
        }

        try {
            URI uri = new URI(address);
            String scheme = uri.getScheme().toLowerCase(Locale.ROOT);
            if (("https".equals(scheme) || "http".equals(scheme)) && uri.getHost() != null) {
                return scheme + uri.toASCIIString().substring(uri.getScheme().length());
            }
        } catch (URISyntaxException invalidUrl) {
            // The caller keeps the editor open so the user can correct the address.
        }
        throw new IllegalArgumentException("Enter a valid website URL.");
    }
}
