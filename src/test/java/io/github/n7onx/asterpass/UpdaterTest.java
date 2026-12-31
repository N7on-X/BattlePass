package io.github.n7onx.asterpass;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class UpdaterTest {

    private static String release(String tag, String digest) {
        return """
                {"tag_name":"%s","assets":[
                  {"name":"notes.txt","digest":null,"browser_download_url":"https://example.com/notes"},
                  {"name":"AsterPass.jar","digest":%s,"browser_download_url":"https://example.com/jar"}]}"""
                .formatted(tag, digest);
    }

    @Test
    void readsBuildNumbers() {
        assertEquals(12, Updater.buildNumber("1.0.0-b12"));
        assertEquals(0, Updater.buildNumber("1.0.0"));
    }

    @Test
    void picksTheJar() {
        assertEquals(new Updater.Release(12, "1.0.0-b12", "https://example.com/jar", "abc"),
                Updater.parse(release("1.0.0-b12", "\"sha256:abc\"")));
    }

    @Test
    void refusesReleasesItCannotVerify() {
        assertNull(Updater.parse(release("1.0.0-b12", "null")));
        assertNull(Updater.parse(release("1.0.0", "\"sha256:abc\"")));
    }
}
