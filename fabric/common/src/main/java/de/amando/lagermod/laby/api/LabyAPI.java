package de.amando.lagermod.laby.api;

import de.amando.lagermod.laby.client.Minecraft;
import de.amando.lagermod.laby.client.component.Component;
import de.amando.lagermod.laby.client.component.serializer.plain.PlainTextComponentSerializer;
import de.amando.lagermod.laby.client.network.server.ServerData;

/** Die Teile von LabyMods API-Objekt, die LagerMod benutzt. */
public final class LabyAPI {

  private final Minecraft minecraft = new Minecraft();

  public Minecraft minecraft() {
    return this.minecraft;
  }

  public ServerController serverController() {
    return ServerData::current;
  }

  public RenderPipeline renderPipeline() {
    return () -> PlainTextComponentSerializer::plainText;
  }

  /** Aktueller Server. */
  public interface ServerController {
    ServerData getCurrentServerData();
  }

  /** Zugang zum Text-Umwandler. */
  public interface RenderPipeline {
    ComponentRenderer componentRenderer();
  }

  /** Text-Umwandler. */
  public interface ComponentRenderer {
    PlainTextComponentSerializer plainSerializer();
  }
}
