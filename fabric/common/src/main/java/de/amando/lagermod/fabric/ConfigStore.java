package de.amando.lagermod.fabric;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import de.amando.lagermod.laby.configuration.loader.property.ConfigProperty;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Liest und schreibt alle Einstellungen als JSON ({@code config/lagermod/einstellungen.json}).
 * Ein unbekannter oder kaputter Wert behält seinen Standard. Tasten stehen nicht hier, sondern in
 * Minecrafts Steuerung.
 */
public final class ConfigStore {

  private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping()
      .create();

  private ConfigStore() {
  }

  public static void load(Object target, Path file) throws IOException {
    if (!Files.isRegularFile(file)) {
      return;
    }
    String text = Files.readString(file, StandardCharsets.UTF_8);
    JsonElement root = JsonParser.parseString(text);
    if (root.isJsonObject()) {
      read(target, root.getAsJsonObject());
    }
  }

  public static void save(Object target, Path file) throws IOException {
    Files.createDirectories(file.getParent());
    Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
    Files.writeString(temporary, GSON.toJson(write(target)), StandardCharsets.UTF_8);
    try {
      Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING,
          StandardCopyOption.ATOMIC_MOVE);
    } catch (IOException exception) {
      Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
    }
  }

  private static List<Field> properties(Class<?> type) {
    List<Field> fields = new ArrayList<>();
    for (Field field : type.getDeclaredFields()) {
      if (!Modifier.isStatic(field.getModifiers()) && field.getType() == ConfigProperty.class) {
        field.setAccessible(true);
        fields.add(field);
      }
    }
    return fields;
  }

  public static JsonObject write(Object target) {
    JsonObject object = new JsonObject();
    for (Field field : properties(target.getClass())) {
      try {
        ConfigProperty<?> property = (ConfigProperty<?>) field.get(target);
        JsonElement value = toJson(property.get());
        if (value != null) {
          object.add(field.getName(), value);
        }
      } catch (IllegalAccessException exception) {
        throw new IllegalStateException(exception);
      }
    }
    return object;
  }

  private static JsonElement toJson(Object value) {
    if (value == null) {
      return null;
    }
    if (value instanceof Boolean bool) {
      return new JsonPrimitive(bool);
    }
    if (value instanceof Number number) {
      return new JsonPrimitive(number);
    }
    if (value instanceof String text) {
      return new JsonPrimitive(text);
    }
    if (value instanceof Enum<?> constant) {
      return new JsonPrimitive(constant.name());
    }
    return null;
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  public static void read(Object target, JsonObject object) {
    for (Field field : properties(target.getClass())) {
      JsonElement element = object.get(field.getName());
      if (element == null || element.isJsonNull()) {
        continue;
      }
      try {
        ConfigProperty property = (ConfigProperty) field.get(target);
        Object current = property.defaultValue();
        Object value = fromJson(element, current);
        if (value != null) {
          property.set(value);
        }
      } catch (RuntimeException | IllegalAccessException exception) {
        // Kaputter Wert: der Standard bleibt
      }
    }
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static Object fromJson(JsonElement element, Object sample) {
    if (sample instanceof Boolean) {
      return element.getAsBoolean();
    }
    if (sample instanceof Integer) {
      return element.getAsInt();
    }
    if (sample instanceof Float) {
      return element.getAsFloat();
    }
    if (sample instanceof Double) {
      return element.getAsDouble();
    }
    if (sample instanceof Long) {
      return element.getAsLong();
    }
    if (sample instanceof String) {
      return element.getAsString();
    }
    if (sample instanceof Enum<?> constant) {
      return Enum.valueOf((Class) constant.getDeclaringClass(), element.getAsString());
    }
    return null;
  }
}
