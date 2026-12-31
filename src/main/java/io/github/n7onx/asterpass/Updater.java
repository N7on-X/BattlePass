package io.github.n7onx.asterpass;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Downloads new releases from GitHub into the server's update folder, from which the server
 * installs them on its next restart. The running jar is never touched.
 */
public final class Updater {

    /** Addressed by its permanent id, so renaming the repository does not cut servers off. */
    private static final String LATEST = System.getProperty("asterpass.update-url",
            "https://api.github.com/repositories/1519320975/releases/latest");
    private static final Pattern BUILD = Pattern.compile("-b(\\d+)$");
    private static final int MIN_MINUTES = 10;

    /** A published build. */
    record Release(int build, String version, String url, String sha256) {
    }

    private final AsterPass plugin;
    private final File jar;
    private final int currentBuild;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL).build();
    private BukkitTask task;
    private volatile Release downloaded;

    public Updater(AsterPass plugin, File jar) {
        this.plugin = plugin;
        this.jar = jar;
        this.currentBuild = buildNumber(plugin.getDescription().getVersion());
    }

    /** Start checking, or apply changed settings after a reload. */
    public void start() {
        stop();
        if (plugin.getConfig().getBoolean("auto-update.enabled")) {
            int minutes = Math.max(MIN_MINUTES, plugin.getConfig().getInt("auto-update.check-minutes"));
            task = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::check, 0L, minutes * 60L * 20L);
        }
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    /** Tell an admin about an update that is waiting for a restart. */
    public void remind(Player player) {
        Release release = downloaded;
        if (release != null && player.hasPermission("asterpass.admin")) {
            player.sendMessage(plugin.getMessageManager().getPrefix() + plugin.getMessageManager()
                    .getMessage("messages.update-ready", "%version%", release.version()));
        }
    }

    private synchronized void check() {
        try {
            HttpResponse<String> response = http.send(request(LATEST), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 404) {
                return; // Nothing has been released yet.
            }
            if (response.statusCode() != 200) {
                throw new IOException("GitHub answered " + response.statusCode());
            }
            Release release = parse(response.body());
            int newest = downloaded == null ? currentBuild : downloaded.build();
            if (release == null || release.build() <= newest) {
                return;
            }
            download(release);
            downloaded = release;
            plugin.getLogger().info("Version " + release.version() + " was downloaded."
                    + " Restart the server to install it.");
            if (!plugin.isStopping()) {
                Bukkit.getScheduler().runTask(plugin, () -> Bukkit.getOnlinePlayers().forEach(this::remind));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException | RuntimeException e) {
            plugin.getLogger().warning("Could not check for updates: " + e);
        }
    }

    private void download(Release release) throws IOException, InterruptedException {
        Path folder = Bukkit.getUpdateFolderFile().toPath();
        Files.createDirectories(folder);
        // Not named .jar until it is complete and verified, so the server cannot pick up half a file.
        Path part = folder.resolve("AsterPass.part");
        try {
            HttpResponse<Path> response = http.send(request(release.url()), HttpResponse.BodyHandlers.ofFile(part));
            if (response.statusCode() != 200) {
                throw new IOException("the download answered " + response.statusCode());
            }
            if (!sha256(part).equalsIgnoreCase(release.sha256())) {
                throw new IOException("the download is damaged (wrong checksum)");
            }
            // The server matches updates by file name.
            Files.move(part, folder.resolve(jar.getName()), StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(part);
        }
    }

    private static HttpRequest request(String url) {
        return HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofMinutes(2))
                .header("User-Agent", "AsterPass").build();
    }

    /** "1.0.0-b12" is build 12. Jars built by hand have no number and count as 0. */
    static int buildNumber(String version) {
        Matcher matcher = BUILD.matcher(version);
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : 0;
    }

    /** @return null if the release has no numbered jar with a checksum */
    static Release parse(String json) {
        JsonObject release = JsonParser.parseString(json).getAsJsonObject();
        String version = release.get("tag_name").getAsString();
        int build = buildNumber(version);
        for (JsonElement element : release.getAsJsonArray("assets")) {
            JsonObject asset = element.getAsJsonObject();
            JsonElement digest = asset.get("digest");
            if (build > 0 && asset.get("name").getAsString().endsWith(".jar")
                    && digest != null && !digest.isJsonNull() && digest.getAsString().startsWith("sha256:")) {
                return new Release(build, version, asset.get("browser_download_url").getAsString(),
                        digest.getAsString().substring("sha256:".length()));
            }
        }
        return null;
    }

    private static String sha256(Path file) throws IOException {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
