package de.amando.lagermod.core.startbild;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Der Schalter für das eigene Ladebild. Er hat eine eigene Datei, weil Minecraft das Ladebild schon
 * braucht, bevor die Einstellungen des Addons gelesen sind. Am Anfang ist er aus.
 */
public final class StartbildSetting {

  private static final Path FILE =
      Paths.get("labymod-neo", "configs", "kistenlagermod", "startbild.json");
  private static Boolean enabled;

  private StartbildSetting() {
  }

  public static synchronized boolean enabled() {
    if (enabled == null) {
      enabled = read();
    }
    return enabled;
  }

  public static synchronized void setEnabled(boolean value) {
    enabled = value;
    try {
      Files.createDirectories(FILE.getParent());
      JsonObject json = new JsonObject();
      json.addProperty("enabled", value);
      Files.writeString(FILE, json.toString(), StandardCharsets.UTF_8);
    } catch (IOException exception) {
      System.err.println("[LagerMod] Could not save " + FILE + ": " + exception);
    }
  }

  private static boolean read() {
    try {
      if (!Files.isRegularFile(FILE)) {
        return false;
      }
      JsonObject json = JsonParser.parseString(Files.readString(FILE, StandardCharsets.UTF_8))
          .getAsJsonObject();
      return json.has("enabled") && json.get("enabled").getAsBoolean();
    } catch (IOException | RuntimeException exception) {
      System.err.println("[LagerMod] Could not read " + FILE + ": " + exception);
      return false;
    }
  }
}
