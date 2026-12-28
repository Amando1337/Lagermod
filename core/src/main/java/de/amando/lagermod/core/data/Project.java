package de.amando.lagermod.core.data;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Ein Bauprojekt, zum Beispiel "Haus": was man braucht, um es zu bauen.
 */
public class Project {

  private String id;
  private String name;
  private List<Entry> entries = new ArrayList<>();

  public Project() {
  }

  public Project(String name) {
    this.id = UUID.randomUUID().toString();
    this.name = name;
  }

  void repair() {
    if (this.id == null || this.id.isEmpty()) {
      this.id = UUID.randomUUID().toString();
    }
    if (this.name == null || this.name.isBlank()) {
      this.name = "Projekt";
    }
    if (this.entries == null) {
      this.entries = new ArrayList<>();
    }
    this.entries.removeIf(entry -> entry == null || entry.key == null || entry.amount <= 0);
  }

  public String getId() {
    return this.id;
  }

  public String getName() {
    return this.name;
  }

  public void setName(String name) {
    if (name != null && !name.isBlank()) {
      this.name = name.trim();
    }
  }

  public List<Entry> getEntries() {
    return this.entries;
  }

  public Entry findEntry(String key) {
    for (Entry entry : this.entries) {
      if (entry.key.equals(key)) {
        return entry;
      }
    }
    return null;
  }

  /** Ein benötigtes Item mit Anzahl. */
  public static class Entry {

    /** Summen-Schlüssel wie im Lager (Minecraft-ID oder Name). */
    private String key;
    /** Name wie eingetippt, für die Anzeige. */
    private String label;
    private int amount;

    public Entry() {
    }

    public Entry(String key, String label, int amount) {
      this.key = key;
      this.label = label;
      this.amount = amount;
    }

    public String getKey() {
      return this.key;
    }

    public String getLabel() {
      return this.label == null || this.label.isBlank() ? this.key : this.label;
    }

    public int getAmount() {
      return this.amount;
    }

    public void setAmount(int amount) {
      this.amount = amount;
    }
  }

  /**
   * Ein Item des Projekts mit dem, was im Lager liegt.
   *
   * @param entry   der Eintrag
   * @param have    Anzahl im aktiven Lager
   * @param missing was noch fehlt, 0 = genug
   */
  public record Status(Entry entry, int have, int missing, String itemName) {

    public boolean enough() {
      return this.missing <= 0;
    }
  }
}
