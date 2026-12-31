package de.amando.lagermod.laby.event;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Verteilt Ereignisse an alle Methoden mit {@link Subscribe}. */
public final class EventBus {

  private static final Logger LOGGER = LoggerFactory.getLogger("LagerMod");
  private static final Map<Class<?>, List<Handler>> HANDLERS = new ConcurrentHashMap<>();

  private EventBus() {
  }

  public static void register(Object listener) {
    for (Method method : listener.getClass().getDeclaredMethods()) {
      if (method.isAnnotationPresent(Subscribe.class) && method.getParameterCount() == 1) {
        method.setAccessible(true);
        HANDLERS.computeIfAbsent(method.getParameterTypes()[0], type -> new ArrayList<>())
            .add(new Handler(listener, method));
      }
    }
  }

  /** Ein Fehler in LagerMod darf das Spiel nie beenden: er landet einmal pro Methode im Log. */
  public static <E> E fire(E event) {
    for (Handler handler : HANDLERS.getOrDefault(event.getClass(), List.of())) {
      try {
        handler.method.invoke(handler.listener, event);
      } catch (InvocationTargetException exception) {
        if (!handler.failed) {
          handler.failed = true;
          LOGGER.error("Fehler in {}", handler.method, exception.getCause());
        }
      } catch (IllegalAccessException exception) {
        throw new IllegalStateException(exception);
      }
    }
    return event;
  }

  private static final class Handler {

    private final Object listener;
    private final Method method;
    private boolean failed;

    private Handler(Object listener, Method method) {
      this.listener = listener;
      this.method = method;
    }
  }
}
