package de.amando.lagermod.laby.util;

/** Übersetzungen aus den Sprachdateien. */
public final class I18n {

  private I18n() {
  }

  public static String translate(String key, Object... arguments) {
    return net.minecraft.client.resources.language.I18n.get(key, arguments);
  }

  public static String getTranslation(String key) {
    return has(key) ? translate(key) : null;
  }

  public static boolean has(String key) {
    return net.minecraft.client.resources.language.I18n.exists(key);
  }
}
