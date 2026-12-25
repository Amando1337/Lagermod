package de.amando.lagermod.core.ui;

import de.amando.lagermod.core.data.ChestPosition;
import de.amando.lagermod.core.data.StorageChest;
import java.util.Locale;
import net.labymod.api.client.component.Component;

/**
 * Gemeinsame Texte für Kisten und Items (Fenster, Scan-Leiste, Chat, HUD).
 */
public final class Labels {

  private Labels() {
  }

  /** "Reihe: 1 | Kiste: 3 | Pos: Oben". */
  public static Component location(StorageChest chest) {
    ChestPosition position = chest.getPosition();
    Component positionComponent = position == ChestPosition.NONE
        ? Component.text("-")
        : Component.translatable(position.translationKey());
    return Component.translatable("lagermod.label.location",
        Component.text(chest.getRow()), Component.text(chest.getNumber()), positionComponent);
  }

  /** Wie {@link #location(StorageChest)}, mit dem Namen der Kiste davor, falls vorhanden. */
  public static Component chest(StorageChest chest) {
    Component location = location(chest);
    Component label = chest.getName() == null ? location
        : Component.translatable("lagermod.label.named_chest", Component.text(chest.getName()),
            location);
    if (chest.getCb() != null && de.amando.lagermod.core.server.CityBuild.enabled()) {
      label = Component.empty().append(label).append(Component.text(" "))
          .append(de.amando.lagermod.core.server.CityBuild.badge(chest.getCb()));
    }
    return label;
  }

  public static String capitalize(String name) {
    if (name == null || name.isEmpty()) {
      return "";
    }
    return name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1);
  }
}
