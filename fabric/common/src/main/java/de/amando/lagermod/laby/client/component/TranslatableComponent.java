package de.amando.lagermod.laby.client.component;

/** Ein Text aus der Sprachdatei. */
public final class TranslatableComponent extends Component {

  private final String key;

  TranslatableComponent(net.minecraft.network.chat.Component text, String key) {
    super(text);
    this.key = key;
  }

  public String getKey() {
    return this.key;
  }
}
