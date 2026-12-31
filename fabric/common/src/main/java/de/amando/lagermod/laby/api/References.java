package de.amando.lagermod.laby.api;

import de.amando.lagermod.laby.client.gui.screen.key.HotkeyService;
import de.amando.lagermod.laby.client.resources.texture.TextureRepository;
import de.amando.lagermod.laby.client.world.item.ItemStackFactory;

/** Dienste, die LagerMod über {@code Laby.references()} holt. */
public final class References {

  private final HotkeyService hotkeys = new HotkeyService();
  private final TextureRepository textures = new TextureRepository();
  private final ItemStackFactory items = new ItemStackFactory();
  private final FileDialogs dialogs = new FileDialogs();

  public HotkeyService hotkeyService() {
    return this.hotkeys;
  }

  public TextureRepository textureRepository() {
    return this.textures;
  }

  public ItemStackFactory itemStackFactory() {
    return this.items;
  }

  public FileDialogs fileDialogs() {
    return this.dialogs;
  }
}
