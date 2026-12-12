package dev.calscumator;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class ShortcutWebsiteTest {
    @Test public void acceptsWebAddressesAndSuppliesHttps() {
        assertEquals("https://example.com/path?q=1#top",
                ShortcutWebsite.normalize(" example.com/path?q=1#top "));
        assertEquals("http://localhost:8080", ShortcutWebsite.normalize("HTTP://localhost:8080"));
        assertEquals("", ShortcutWebsite.normalize("  "));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsNonWebSchemes() {
        ShortcutWebsite.normalize("file:///sdcard/test");
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsMalformedAddresses() {
        ShortcutWebsite.normalize("https://");
    }
}
