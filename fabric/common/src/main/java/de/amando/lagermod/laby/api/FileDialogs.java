package de.amando.lagermod.laby.api;

import de.amando.lagermod.version.Compat;
import java.nio.file.Path;
import java.util.function.Consumer;

/** Datei-Auswahl des Betriebssystems. */
public final class FileDialogs {

  /** Die Antwort kommt evtl. auf einem anderen Thread. */
  public void open(String title, Path folder, String description, String[] patterns,
      boolean multiple, Consumer<Path[]> callback) {
    Compat.openFileDialog(title, folder, description, patterns,
        path -> callback.accept(path == null ? new Path[0] : new Path[] {path}));
  }
}
