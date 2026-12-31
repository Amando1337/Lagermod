package de.amando.lagermod.laby.client.network.server;

/** Der Server, auf dem man gerade ist. */
public record ServerData(Address address) {

  /** Adresse ohne Port. */
  public record Address(String getHost) {
  }

  /** null in einer Einzelspieler-Welt. */
  public static ServerData current() {
    net.minecraft.client.multiplayer.ServerData data =
        net.minecraft.client.Minecraft.getInstance().getCurrentServer();
    if (data == null || data.ip == null) {
      return null;
    }
    String host = data.ip.trim();
    int port = host.lastIndexOf(':');
    if (port > 0 && host.indexOf(':') == port) {
      host = host.substring(0, port);
    }
    return new ServerData(new Address(host));
  }
}
