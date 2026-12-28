package de.amando.lagermod.core.update;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Liest beim Start einmal eine kleine Datei mit der neuesten Versionsnummer.
 * Es wird nichts heruntergeladen oder installiert: das Update holt LabyMod selbst.
 */
public final class UpdateCheck {

  private static final String URL =
      "https://raw.githubusercontent.com/Amando1337/Lagermod/main/version.json";

  private static volatile String current = "";
  private static volatile String latest;
  private static volatile List<String> changesDe = Collections.emptyList();
  private static volatile List<String> changesEn = Collections.emptyList();
  private static volatile boolean started;
  /** Wohin der Knopf führt; kann in version.json geändert werden, ohne neue Version. */
  private static volatile String labyUrl = "https://laby.net/addon/kistenlagermod";
  /** Fabric: nur wenn in version.json gesetzt (keine geratene Adresse). */
  private static volatile String fabricUrl;

  private UpdateCheck() {
  }

  public static void start(String currentVersion) {
    current = currentVersion == null ? "" : currentVersion;
    if (started) {
      return;
    }
    started = true;
    try {
      HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
      HttpRequest request = HttpRequest.newBuilder(URI.create(URL))
          .timeout(Duration.ofSeconds(10)).header("User-Agent", "LagerMod").GET().build();
      client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
          .thenAccept(response -> {
            if (response.statusCode() == 200) {
              parse(response.body());
            }
          })
          .exceptionally(error -> null);
    } catch (Exception ignored) {
      // Kein Internet oder gesperrt: dann eben kein Hinweis
    }
  }

  private static void parse(String body) {
    try {
      JsonObject json = JsonParser.parseString(body).getAsJsonObject();
      labyUrl = url(json.get("laby_url"), labyUrl);
      fabricUrl = url(json.get("fabric_url"), fabricUrl);
      // Fabric hat eine eigene Versionsreihe: ohne fabric_version kein Hinweis
      String prefix = isLabyMod() ? "" : "fabric_";
      JsonElement version = json.get(prefix + "version");
      if (version == null || !version.isJsonPrimitive()) {
        return;
      }
      changesDe = list(json.get(prefix + "changes_de"));
      changesEn = list(json.get(prefix + "changes_en"));
      latest = version.getAsString().trim();
    } catch (Exception ignored) {
      // kaputte Datei: kein Hinweis
    }
  }

  private static String url(JsonElement element, String fallback) {
    if (element != null && element.isJsonPrimitive()) {
      String value = element.getAsString().trim();
      if (value.startsWith("https://")) {
        return value;
      }
    }
    return fallback;
  }

  /** Läuft LagerMod gerade in LabyMod (true) oder als Fabric-Mod (false)? */
  public static boolean isLabyMod() {
    return net.labymod.api.models.OperatingSystem.class.getName().startsWith("net.labymod.");
  }

  /** Die Seite, auf der man das Update holt: LabyMod-Seite oder CurseForge. */
  public static String downloadUrl() {
    return isLabyMod() ? labyUrl : fabricUrl;
  }

  /** Gibt es eine Seite für den Knopf? (Fabric erst, wenn fabric_url gesetzt ist.) */
  public static boolean hasDownloadPage() {
    return downloadUrl() != null;
  }

  /** Öffnet die Seite im Browser (nur nach Klick des Spielers). */
  public static void openDownloadPage() {
    if (!hasDownloadPage()) {
      return;
    }
    try {
      net.labymod.api.models.OperatingSystem.getPlatform().openUrl(downloadUrl());
    } catch (Exception ignored) {
      // Browser ließ sich nicht öffnen
    }
  }

  private static List<String> list(JsonElement element) {
    List<String> out = new ArrayList<>();
    if (element != null && element.isJsonArray()) {
      JsonArray array = element.getAsJsonArray();
      for (int i = 0; i < array.size() && out.size() < 6; i++) {
        out.add(array.get(i).getAsString());
      }
    }
    return out;
  }

  /** Ist online eine neuere Version als die installierte? */
  public static boolean available() {
    String newest = latest;
    return newest != null && compare(newest, current) > 0;
  }

  public static String latest() {
    return latest == null ? "" : latest;
  }

  public static String current() {
    return current;
  }

  public static List<String> changes(boolean german) {
    List<String> list = german ? changesDe : changesEn;
    return list.isEmpty() ? (german ? changesEn : changesDe) : list;
  }

  /** Vergleicht 2.16.0 mit 2.15.0-beta.3: Zahlen zuerst, eine Beta ist älter als die fertige. */
  static int compare(String a, String b) {
    String[] partsA = a.split("-", 2);
    String[] partsB = b.split("-", 2);
    int[] numA = numbers(partsA[0]);
    int[] numB = numbers(partsB[0]);
    for (int i = 0; i < 3; i++) {
      if (numA[i] != numB[i]) {
        return Integer.compare(numA[i], numB[i]);
      }
    }
    boolean betaA = partsA.length > 1;
    boolean betaB = partsB.length > 1;
    if (betaA != betaB) {
      return betaA ? -1 : 1;
    }
    if (betaA) {
      return Integer.compare(trailing(partsA[1]), trailing(partsB[1]));
    }
    return 0;
  }

  private static int[] numbers(String text) {
    int[] out = new int[3];
    String[] split = text.trim().split("\\.");
    for (int i = 0; i < 3 && i < split.length; i++) {
      out[i] = trailing(split[i]);
    }
    return out;
  }

  private static int trailing(String text) {
    String digits = text.replaceAll("\\D", "");
    try {
      return digits.isEmpty() ? 0 : Integer.parseInt(digits);
    } catch (NumberFormatException e) {
      return 0;
    }
  }
}
