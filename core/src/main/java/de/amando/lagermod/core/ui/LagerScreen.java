package de.amando.lagermod.core.ui;

import de.amando.lagermod.core.update.UpdateCheck;

import de.amando.lagermod.core.LagerAddon;
import de.amando.lagermod.core.data.ChangeResult;
import de.amando.lagermod.core.LagerConfig;
import de.amando.lagermod.core.data.ChestPosition;
import de.amando.lagermod.core.data.HudPanel;
import de.amando.lagermod.core.data.ItemSummary;
import de.amando.lagermod.core.data.LagerService;
import de.amando.lagermod.core.data.Project;
import de.amando.lagermod.core.data.StackFormat;
import de.amando.lagermod.core.data.Tool;
import de.amando.lagermod.core.data.StockRow;
import de.amando.lagermod.core.data.Storage;
import de.amando.lagermod.core.data.StorageChest;
import de.amando.lagermod.core.data.StoredItem;
import net.labymod.api.client.world.item.ItemStack;
import de.amando.lagermod.core.item.ItemNames;
import de.amando.lagermod.core.marker.MarkerController;
import de.amando.lagermod.core.scan.ScanSession;
import de.amando.lagermod.core.schematic.SchematicLibrary;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.labymod.api.client.component.Component;
import net.labymod.api.client.gui.screen.Parent;
import net.labymod.api.client.gui.screen.activity.AutoActivity;
import net.labymod.api.client.gui.screen.activity.Link;
import net.labymod.api.client.gui.screen.activity.types.SimpleActivity;
import net.labymod.api.client.gui.screen.key.InputType;
import net.labymod.api.client.gui.screen.key.Key;
import net.labymod.api.client.gui.screen.widget.Widget;
import net.labymod.api.client.gui.screen.widget.widgets.ComponentWidget;
import net.labymod.api.client.gui.screen.widget.widgets.DivWidget;
import net.labymod.api.client.gui.screen.widget.widgets.input.ButtonWidget;
import net.labymod.api.client.gui.screen.widget.widgets.input.TextFieldWidget;
import net.labymod.api.client.gui.screen.widget.widgets.layout.FlexibleContentWidget;
import net.labymod.api.client.gui.screen.widget.widgets.layout.FlexibleContentWidget.FlexibleContentOrientation;
import net.labymod.api.client.gui.screen.widget.widgets.layout.ScrollWidget;
import net.labymod.api.client.gui.screen.widget.widgets.layout.list.HorizontalListWidget;
import net.labymod.api.client.gui.screen.widget.widgets.layout.list.VerticalListWidget;
import net.labymod.api.client.gui.screen.widget.widgets.minecraft.ItemStackWidget;
import net.labymod.api.event.Priority;
import net.labymod.api.event.Subscribe;
import net.labymod.api.event.client.input.KeyEvent;
import net.labymod.api.util.I18n;

/**
 * Das Lagerfenster im Stil von OPSUCHT Chat. Reiter: Items, Kisten, Wird knapp, Lager.
 * Wird es mit einer {@link ScanSession} geöffnet, zeigt es stattdessen den gescannten
 * Kisteninhalt zum Speichern.
 */
@AutoActivity
@Link("lager.lss")
public class LagerScreen extends SimpleActivity {

  private static final ChestPosition[] POSITIONS = {
      ChestPosition.TOP, ChestPosition.MIDDLE, ChestPosition.BOTTOM
  };

  private enum Tab {
    ITEMS("lagermod.tab.items"),
    STOCK("lagermod.tab.stock"),
    CHESTS("lagermod.tab.chests"),
    MAP("lagermod.tab.map"),
    LOW("lagermod.tab.low"),
    PROJECTS("lagermod.tab.projects"),
    TOOLS("lagermod.tab.tools"),
    SIGNS("lagermod.tab.signs"),
    SCHEMATICS("lagermod.tab.schematics"),
    STORAGES("lagermod.tab.storages");

    private final String key;

    Tab(String key) {
      this.key = key;
    }
  }

  /** Sortierung der Listen. "Platz" gibt es nur bei Kisten. */
  private enum Sort {
    NAME("lagermod.sort.name"),
    AMOUNT("lagermod.sort.amount"),
    CHECKED("lagermod.sort.checked"),
    SPACE("lagermod.sort.space");

    private final String key;

    Sort(String key) {
      this.key = key;
    }
  }

  // Bleibt erhalten, solange das Spiel läuft
  private static Sort sort = Sort.NAME;
  private static String categoryFilter;
  private static String selectedProjectId;
  /** Nach dem Löschen: bewusst kein Projekt gewählt, bis man eins anklickt. */
  private static boolean noProjectSelected;
  /** Gewählte Schematic (Pfad), null = Liste. */
  private static String selectedSchematic;
  /** Offene Kategorie-Seite im Reiter "Lager", null = Liste. */
  private static String openCategory;
  private static String toolFilter;
  /** CB-Filter in Items/Kisten, null = alle. */
  private static String cbFilter;
  /** Kurze Hilfe: 0 = zu, sonst Schritt 1 bis HELP_STEPS. */
  private static int helpStep;
  /** Box "Neue Version" statt des Reiter-Inhalts. */
  private static boolean updateOpen;
  private static final int HELP_STEPS = 4;

  private final LagerAddon addon;
  private ScanSession scan;
  /** Aus einer Kiste heraus geöffnet: beim Schließen zurück ins Spiel, nicht in die Kiste. */
  private final boolean openedFromContainer;
  private boolean closing;

  // Zustand, der ein Neuladen des Fensters übersteht
  private Tab tab = Tab.ITEMS;
  private String searchQuery = "";
  private String keptItem = "";
  private String keptAmount = "";
  private String keptRow = "";
  private String keptChest = "";
  private String keptName = "";
  private String keptCategory = "";
  private String keptNote = "";
  private String keptNoteCategory;
  private String keptProjectName = "";
  private String keptNewCategory = "";
  private String keptToolType = "Spitzhacke";
  private String keptToolMaterial = "Diamant";
  private String keptToolPlace = "Inventar";
  private String keptToolName = "";
  private String keptToolEnchant = "";
  private String selectedToolId;
  private String selectedSignChestId;
  private String loadedSignChestId;
  private String keptSignBlock = "Kiste";
  private static final List<String> SIGN_BLOCKS = List.of("Kiste", "Fass", "Shulkerbox",
      "Endertruhe", "Redstone-Kiste", "Kupferkiste");
  private String selectedEntryKey;
  private int positionIndex;
  private String selectedKey;
  private String selectedChestId;
  private String selectedPlaceItem;
  private String confirmToken;
  private Component feedback;
  private boolean feedbackIsError;

  private TextFieldWidget itemInput;
  private TextFieldWidget amountInput;
  private TextFieldWidget rowInput;
  private TextFieldWidget chestInput;
  private TextFieldWidget nameInput;
  private TextFieldWidget serverNameInput;
  private String keptServerName;
  private TextFieldWidget categoryInput;
  private TextFieldWidget noteInput;
  private TextFieldWidget projectNameInput;
  private TextFieldWidget newCategoryInput;
  private TextFieldWidget toolNameInput;
  private TextFieldWidget toolEnchantInput;
  private ButtonWidget positionButton;
  private VerticalListWidget<Widget> list;
  private ScrollWidget scrollWidget;

  public LagerScreen(LagerAddon addon) {
    this(addon, null);
  }

  public LagerScreen(LagerAddon addon, ScanSession scan) {
    this.addon = addon;
    this.scan = scan;
    this.openedFromContainer = scan != null;
    if (scan != null && scan.known() != null) {
      this.keptRow = scan.known().getRow();
      this.keptChest = scan.known().getNumber();
      this.keptName = scan.known().getName() == null ? "" : scan.known().getName();
      this.keptCategory = scan.known().getCategory() == null ? "" : scan.known().getCategory();
      this.setPositionIndex(scan.known().getPosition());
    } else if (scan != null && !scan.ender()) {
      // Neue Kiste: nächste Nummer in der zuletzt benutzten Reihe vorschlagen
      String[] next = addon.lager().suggestNextChest();
      if (next != null) {
        this.keptRow = next[0];
        this.keptChest = next[1];
      }
    }
  }

  private LagerService lager() {
    return this.addon.lager();
  }

  /** Beim allerersten Öffnen die kurze Hilfe zeigen, danach nie wieder von selbst. */
  private void maybeStartHelp() {
    LagerConfig config = this.addon.configuration();
    if (this.scan != null || !config.firstStartHelp().get() || config.helpSeen().get()) {
      return;
    }
    config.helpSeen().set(true);
    this.addon.saveConfiguration();
    helpStep = 1;
  }

  // =====================================================================================
  // Aufbau
  // =====================================================================================

  @Override
  public void initialize(Parent parent) {
    super.initialize(parent);
    this.categoryInput = null;
    this.noteInput = null;
    this.projectNameInput = null;
    this.newCategoryInput = null;
    this.toolNameInput = null;
    this.toolEnchantInput = null;

    FlexibleContentWidget root = new FlexibleContentWidget();
    root.orientation().set(FlexibleContentOrientation.VERTICAL);
    root.addId("lager-root");

    this.maybeStartHelp();
    root.addContent(this.buildHeader());

    DivWidget headerLine = new DivWidget();
    headerLine.addId("lager-header-line");
    root.addContent(headerLine);

    if (this.scan != null) {
      this.buildScanView(root);
    } else {
      root.addContent(this.buildTabs());
      if (updateOpen && this.updateShown()) {
        this.buildUpdateView(root);
      } else if (helpStep > 0) {
        this.buildHelpView(root);
      } else switch (this.tab) {
        case ITEMS, CHESTS -> this.buildStockView(root);
        case MAP -> this.buildMapView(root);
        case LOW -> this.buildLowView(root);
        case PROJECTS -> this.buildProjectView(root);
        case TOOLS -> this.buildToolView(root);
        case STOCK -> this.buildStockOverview(root);
        case SIGNS -> this.buildSignView(root);
        case SCHEMATICS -> this.buildSchematicView(root);
        case STORAGES -> {
          if (openCategory != null && this.categoryPagesOn()) {
            this.buildCategoryPage(root, openCategory);
          } else {
            openCategory = null;
            this.buildStorageView(root);
          }
        }
      }
    }

    ComponentWidget footer = ComponentWidget.component(Component.translatable(
        this.scan != null ? "lagermod.footer.scan" : "lagermod.footer.text"));
    footer.addId("lager-footer");
    root.addContent(footer);

    this.document().addChild(root);
  }

  private HorizontalListWidget buildHeader() {
    HorizontalListWidget header = new HorizontalListWidget();
    header.addId("lager-header");

    FlexibleContentWidget headerText = new FlexibleContentWidget();
    headerText.orientation().set(FlexibleContentOrientation.VERTICAL);
    headerText.addId("lager-header-text");

    ComponentWidget title = ComponentWidget.component(Component.translatable("lagermod.gui.title"));
    title.addId("lager-title");
    String server = this.lager().currentServer();
    String serverName = this.lager().serverName();
    ComponentWidget subtitle = ComponentWidget.component(Component.translatable(
        "lagermod.gui.subtitle_server", Component.text(this.lager().activeStorage().getName()),
        serverName != null ? Component.text(serverName)
            : "local".equals(server) ? Component.translatable("lagermod.gui.singleplayer")
            : Component.text(server)));
    subtitle.addId("lager-subtitle");
    headerText.addContent(title);
    headerText.addContent(subtitle);

    HorizontalListWidget actions = new HorizontalListWidget();
    actions.addId("lager-header-actions");

    if (this.scan == null) {
      ButtonWidget undo = ButtonWidget.component(Component.translatable("lagermod.btn.undo"),
          () -> {
            if (this.lager().undo()) {
              this.say(Component.translatable("lagermod.feedback.undone"), false);
            } else {
              this.say(Component.translatable("lagermod.feedback.nothing_to_undo"), true);
            }
            this.keepForm();
            this.reload();
          });
      undo.addId(this.lager().canUndo() ? "lager-btn-undo" : "lager-btn-undo-off");
      actions.addEntry(undo);

      TextFieldWidget search = new TextFieldWidget();
      search.placeholder(Component.translatable("lagermod.placeholder.search"));
      search.addId("lager-search");
      search.setText(this.searchQuery);
      search.updateListener(query -> {
        this.searchQuery = query == null ? "" : query;
        this.scheduleSearch();
      });
      actions.addEntry(search);

      DivWidget badge = new DivWidget();
      badge.addId("lager-badge");
      int count = this.lager().itemRowCount();
      ComponentWidget badgeText = ComponentWidget.component(count == 1
          ? Component.translatable("lagermod.badge.single")
          : Component.translatable("lagermod.badge.multiple", Component.text(count)));
      badgeText.addId("lager-badge-text");
      badge.addChild(badgeText);
      actions.addEntry(badge);
    }

    if (this.scan == null && this.updateShown()) {
      // Eigenes oranges Schild statt ButtonWidget: Themes wie LabySky färben Knöpfe sonst grau
      // Farbe aus F9: jede Farbe hat eigene LSS-IDs (…-c0 bis …-c8)
      int colorIndex = updateColorIndex(this.addon.configuration().updateColor().get());
      DivWidget update = new DivWidget();
      update.addId(updateOpen ? "lager-upd-pill-active" : "lager-upd-pill");
      if (!updateOpen) {
        update.addId("lager-upd-pill-c" + colorIndex);
      }
      ComponentWidget updateText = ComponentWidget.component(Component.translatable(
          "lagermod.update.badge", Component.text(UpdateCheck.latest())));
      updateText.addId("lager-upd-pill-text");
      if (updateOpen || UPDATE_DARK_TEXT[colorIndex]) {
        updateText.addId("lager-upd-pill-text-dark");
      }
      update.addChild(updateText);
      update.setPressable(() -> {
        this.keepForm();
        updateOpen = !updateOpen;
        helpStep = 0;
        this.reload();
      });
      if (this.addon.configuration().updateGlow().get()) {
        // Leuchtender Rand: halbdurchsichtige gelbe Fläche hinter dem Knopf
        DivWidget glowOuter = new DivWidget();
        glowOuter.addId("lager-upd-glow-outer");
        glowOuter.addId("lager-upd-glow-outer-c" + colorIndex);
        DivWidget glow = new DivWidget();
        glow.addId("lager-upd-glow");
        glow.addId("lager-upd-glow-c" + colorIndex);
        glow.addChild(update);
        glowOuter.addChild(glow);
        actions.addEntry(glowOuter);
      } else {
        actions.addEntry(update);
      }
    }

    if (this.scan == null && this.addon.configuration().helpButton().get()) {
      ButtonWidget help = ButtonWidget.component(Component.text("?"), () -> {
        this.keepForm();
        helpStep = helpStep > 0 ? 0 : 1;
        updateOpen = false;
        this.reload();
      });
      help.addId(helpStep > 0 ? "lager-btn-help-active" : "lager-btn-help");
      actions.addEntry(help);
    }

    ButtonWidget close = ButtonWidget.component(Component.text("×"), this::closeLagerUi);
    close.addId("lager-btn-close");
    actions.addEntry(close);

    header.addEntry(headerText);
    header.addEntry(actions);
    return header;
  }

  private HorizontalListWidget buildTabs() {
    HorizontalListWidget tabs = new HorizontalListWidget();
    tabs.addId("lager-tabs");
    if (this.tab == Tab.MAP && !this.addon.configuration().chestMap().get()) {
      this.tab = Tab.ITEMS;
    }
    if (this.tab == Tab.PROJECTS && !this.addon.configuration().projects().get()) {
      this.tab = Tab.ITEMS;
    }
    if (this.tab == Tab.TOOLS && !this.addon.configuration().tools().get()) {
      this.tab = Tab.ITEMS;
    }
    if (this.tab == Tab.STOCK && !this.addon.configuration().stockTab().get()) {
      this.tab = Tab.ITEMS;
    }
    if (this.tab == Tab.SIGNS && !this.addon.configuration().signsTab().get()) {
      this.tab = Tab.ITEMS;
    }
    if (this.tab == Tab.SCHEMATICS && !this.addon.configuration().schematicsTab().get()) {
      this.tab = Tab.ITEMS;
    }
    for (Tab value : Tab.values()) {
      if (value == Tab.MAP && !this.addon.configuration().chestMap().get()) {
        continue;
      }
      if (value == Tab.PROJECTS && !this.addon.configuration().projects().get()) {
        continue;
      }
      if (value == Tab.TOOLS && !this.addon.configuration().tools().get()) {
        continue;
      }
      if (value == Tab.STOCK && !this.addon.configuration().stockTab().get()) {
        continue;
      }
      if (value == Tab.SIGNS && !this.addon.configuration().signsTab().get()) {
        continue;
      }
      if (value == Tab.SCHEMATICS && !this.addon.configuration().schematicsTab().get()) {
        continue;
      }
      // Reiter "Kisten" nur mit Schalter; über Karte oder Scan kommt man trotzdem hin
      if (value == Tab.CHESTS
          && this.tab != Tab.CHESTS) {
        continue;
      }
      Component label = Component.translatable(value.key);
      if (value == Tab.LOW) {
        int low = this.lager().lowStock().size();
        if (low > 0) {
          label = Component.translatable("lagermod.tab.low_count", Component.text(low));
        }
      }
      ButtonWidget button = ButtonWidget.component(label, () -> {
        this.keepForm();
        helpStep = 0;
        openCategory = null;
        this.tab = value;
        this.clearSelection();
        this.feedback = null;
        this.reload();
      });
      if (helpStep > 0 && this.helpShowsTab(value)) {
        button.addId("lager-tab-help");
      } else {
        button.addId(value == this.tab && helpStep == 0 ? "lager-tab-active" : "lager-tab");
      }
      tabs.addEntry(button);
    }
    return tabs;
  }

  // ----- Kurze Hilfe -----

  /** Welche Reiter der aktuelle Hilfe-Schritt hell markiert. */
  private boolean helpShowsTab(Tab value) {
    return switch (helpStep) {
      case 1 -> value == Tab.STORAGES;
      case 2 -> value == Tab.ITEMS || value == Tab.STOCK;
      case 3 -> value == Tab.MAP || value == Tab.LOW || value == Tab.PROJECTS
          || value == Tab.TOOLS || value == Tab.SIGNS || value == Tab.SCHEMATICS;
      default -> false;
    };
  }

  private boolean updateShown() {
    return this.addon.configuration().updateHint().get() && UpdateCheck.available();
  }

  /** Update-Box: gelber Streifen, Version alt → neu, was neu ist, Neustart-Hinweis. */
  private void buildUpdateView(FlexibleContentWidget root) {
    DivWidget area = new DivWidget();
    area.addId("lager-help-area");
    boolean german = "de".equals(java.util.Locale.getDefault().getLanguage());
    java.util.List<String> changes = UpdateCheck.changes(german);
    int lines = Math.max(0, Math.min(6, changes.size()));

    FlexibleContentWidget box = new FlexibleContentWidget();
    box.orientation().set(FlexibleContentOrientation.VERTICAL);
    box.addId("lager-upd-box");
    box.addId("lager-upd-box-" + lines);

    DivWidget stripe = new DivWidget();
    stripe.addId("lager-upd-stripe");
    box.addContent(stripe);

    HorizontalListWidget head = new HorizontalListWidget();
    head.addId("lager-upd-head");
    DivWidget icon = new DivWidget();
    icon.addId("lager-upd-icon");
    ComponentWidget arrow = ComponentWidget.component(Component.text("⬆"));
    arrow.addId("lager-upd-icon-text");
    icon.addChild(arrow);
    head.addEntry(icon);
    ComponentWidget title = ComponentWidget.component(
        Component.translatable("lagermod.update.headline"));
    title.addId("lager-upd-title");
    head.addEntry(title);
    box.addContent(head);

    HorizontalListWidget versions = new HorizontalListWidget();
    versions.addId("lager-upd-versions");
    DivWidget oldPill = new DivWidget();
    oldPill.addId("lager-upd-pill-old");
    ComponentWidget oldText = ComponentWidget.component(Component.translatable(
        "lagermod.update.you_have", Component.text(UpdateCheck.current())));
    oldText.addId("lager-upd-pill-old-text");
    oldPill.addChild(oldText);
    versions.addEntry(oldPill);
    ComponentWidget to = ComponentWidget.component(Component.text("→"));
    to.addId("lager-upd-arrow");
    versions.addEntry(to);
    DivWidget newPill = new DivWidget();
    newPill.addId("lager-upd-pill-new");
    ComponentWidget newText = ComponentWidget.component(Component.translatable(
        "lagermod.update.new_version", Component.text(UpdateCheck.latest())));
    newText.addId("lager-upd-pill-new-text");
    newPill.addChild(newText);
    versions.addEntry(newPill);
    box.addContent(versions);

    DivWidget line = new DivWidget();
    line.addId("lager-upd-line");
    box.addContent(line);

    ComponentWidget whatsNew = ComponentWidget.component(
        Component.translatable("lagermod.update.whats_new"));
    whatsNew.addId("lager-upd-subtitle");
    box.addContent(whatsNew);

    net.labymod.api.client.component.format.TextColor green =
        net.labymod.api.client.component.format.TextColor.color(0x22C55E);
    for (int i = 0; i < lines; i++) {
      ComponentWidget change = ComponentWidget.component(Component.empty()
          .append(Component.text("✔ ", green)).append(Component.text(changes.get(i))));
      change.addId("lager-upd-change");
      box.addContent(change);
    }

    DivWidget restartBox = new DivWidget();
    restartBox.addId("lager-upd-restart");
    ComponentWidget restart = ComponentWidget.component(Component.translatable(
        UpdateCheck.isLabyMod() ? "lagermod.update.restart" : "lagermod.update.restart_fabric"));
    restart.addId("lager-upd-restart-text");
    restartBox.addChild(restart);
    box.addContent(restartBox);

    HorizontalListWidget buttons = new HorizontalListWidget();
    buttons.addId("lager-upd-buttons");
    if (UpdateCheck.hasDownloadPage()) {
      ButtonWidget open = ButtonWidget.component(Component.translatable(UpdateCheck.isLabyMod()
          ? "lagermod.update.open_laby" : "lagermod.update.open_fabric"),
          UpdateCheck::openDownloadPage);
      open.addId("lager-btn-update-open");
      buttons.addEntry(open);
    }
    ButtonWidget close = ButtonWidget.component(Component.translatable("lagermod.update.later"),
        () -> {
          updateOpen = false;
          this.reload();
        });
    close.addId("lager-help-btn");
    close.addId("lager-upd-close");
    buttons.addEntry(close);
    box.addContent(buttons);

    area.addChild(box);
    root.addFlexibleContent(area);
  }

  private void buildHelpView(FlexibleContentWidget root) {
    int step = Math.max(1, Math.min(HELP_STEPS, helpStep));
    DivWidget area = new DivWidget();
    area.addId("lager-help-area");

    FlexibleContentWidget box = new FlexibleContentWidget();
    box.orientation().set(FlexibleContentOrientation.VERTICAL);
    box.addId("lager-help-box");

    ComponentWidget title = ComponentWidget.component(step == 1
        ? Component.translatable("lagermod.help.welcome")
        : Component.translatable("lagermod.help.title"));
    title.addId("lager-help-title");
    box.addContent(title);

    String editorKey = this.keyName(this.addon.configuration().hudEditorKey().get());
    String openKey = this.keyName(this.addon.configuration().openKey().get());
    ComponentWidget stepLabel = ComponentWidget.component(Component.translatable(
        "lagermod.help.step", Component.text(step), Component.text(HELP_STEPS),
        Component.translatable("lagermod.help.step" + step + ".name",
            Component.text(editorKey))));
    stepLabel.addId("lager-help-step");
    box.addContent(stepLabel);

    for (int line = 1; line <= 3; line++) {
      ComponentWidget text = ComponentWidget.component(Component.translatable(
          "lagermod.help.step" + step + ".line" + line,
          Component.text(editorKey), Component.text(openKey)));
      text.addId("lager-help-text");
      box.addContent(text);
    }

    StringBuilder dots = new StringBuilder();
    for (int i = 1; i <= HELP_STEPS; i++) {
      dots.append(i == step ? "●" : "○");
      if (i < HELP_STEPS) {
        dots.append(' ');
      }
    }
    ComponentWidget dotWidget = ComponentWidget.component(Component.text(dots.toString()));
    dotWidget.addId("lager-help-dots");
    box.addContent(dotWidget);

    HorizontalListWidget buttons = new HorizontalListWidget();
    buttons.addId("lager-help-buttons");
    ButtonWidget skip = ButtonWidget.component(Component.translatable("lagermod.help.skip"),
        () -> {
          helpStep = 0;
          this.reload();
        });
    skip.addId("lager-help-btn");
    buttons.addEntry(skip);
    if (step > 1) {
      ButtonWidget back = ButtonWidget.component(Component.translatable("lagermod.help.back"),
          () -> {
            helpStep = step - 1;
            this.reload();
          });
      back.addId("lager-help-btn");
      buttons.addEntry(back);
    }
    ButtonWidget next = ButtonWidget.component(step < HELP_STEPS
        ? Component.translatable("lagermod.help.next")
        : Component.translatable("lagermod.help.done"), () -> {
          helpStep = step < HELP_STEPS ? step + 1 : 0;
          this.reload();
        });
    next.addId("lager-help-btn-main");
    buttons.addEntry(next);
    box.addContent(buttons);

    area.addChild(box);
    root.addFlexibleContent(area);
  }

  private String keyName(Key key) {
    return key == null || key == Key.NONE ? "-" : key.getName();
  }

  // ----- Items und Kisten -----

  private void buildStockView(FlexibleContentWidget root) {
    root.addContent(this.buildForm());
    Widget selection = this.buildSelectionPanel();
    if (selection != null) {
      root.addContent(selection);
    }
    this.addFeedback(root);
    if (this.tab == Tab.CHESTS) {
      this.addStaleHint(root);
    }

    root.addContent(this.buildListBar());
    HorizontalListWidget categoryRow = this.buildCategoryFilterRow();
    if (categoryRow != null) {
      root.addContent(categoryRow);
    }
    // Gewählte Kategorie mit Notiz: zeigen, was in diese Kisten gehört
    if (categoryFilter != null && this.addon.configuration().categories().get()) {
      String note = this.lager().categoryNote(categoryFilter);
      if (note != null) {
        ComponentWidget noteWidget = ComponentWidget.component(Component.empty()
            .append(this.categoryLabel(categoryFilter)).append(Component.text(": " + note)));
        noteWidget.addId("lager-hint-info");
        root.addContent(noteWidget);
      }
    }

    this.list = new VerticalListWidget<>();
    this.list.addId("lager-list");
    this.populateList();
    this.scrollWidget = new ScrollWidget(this.list);
    this.scrollWidget.addId("lager-scroll");
    root.addFlexibleContent(this.scrollWidget);
  }

  /** Über der Liste: Titel links, rechts Kategorien als Filter und die Sortierung. */
  private HorizontalListWidget buildListBar() {
    HorizontalListWidget bar = new HorizontalListWidget();
    bar.addId("lager-list-bar");

    ComponentWidget listTitle = ComponentWidget.component(Component.translatable(
        this.tab == Tab.ITEMS ? "lagermod.section.stock" : "lagermod.section.chests"));
    listTitle.addId("lager-list-bar-title");
    bar.addEntry(listTitle);

    HorizontalListWidget controls = new HorizontalListWidget();
    controls.addId("lager-list-bar-controls");
    this.addCbChips(controls);
    if (this.tab == Tab.ITEMS && sort == Sort.SPACE) {
      sort = Sort.NAME;
    }
    ButtonWidget sortButton = ButtonWidget.component(Component.translatable("lagermod.sort.label",
        Component.translatable(sort.key)), () -> {
          this.keepForm();
          Sort[] values = Sort.values();
          Sort next = values[(sort.ordinal() + 1) % values.length];
          if (this.tab == Tab.ITEMS && next == Sort.SPACE) {
            next = Sort.NAME;
          }
          sort = next;
          this.reload();
        });
    sortButton.addId("lager-chip-sort");
    controls.addEntry(sortButton);
    bar.addEntry(controls);
    return bar;
  }

  /**
   * Kategorien als eigene Zeile unter der Leiste, links beginnend mit "Alle".
   * Vorher standen sie rechts neben Titel, CB und Sortierung und liefen links aus dem Fenster.
   */
  private HorizontalListWidget buildCategoryFilterRow() {
    boolean useCategories = this.addon.configuration().categories().get();
    List<String> categories = useCategories ? this.lager().categories() : List.of();
    if (categoryFilter != null && categories.stream()
        .noneMatch(category -> category.equalsIgnoreCase(categoryFilter))) {
      categoryFilter = null;
    }
    if (categories.isEmpty()) {
      return null;
    }
    HorizontalListWidget row = new HorizontalListWidget();
    row.addId("lager-chip-row");
    row.addEntry(this.chip(Component.translatable("lagermod.category.all"),
        categoryFilter == null, null));
    int shown = 0;
    for (String category : categories) {
      if (shown++ >= 10) {
        break;
      }
      row.addEntry(this.chip(this.categoryLabel(category),
          category.equalsIgnoreCase(categoryFilter), category));
    }
    return row;
  }

  /** Helle Farben (Gelb, Türkis, Weiß) bekommen dunkle Schrift. Reihenfolge wie TITLE_COLORS. */
  private static final boolean[] UPDATE_DARK_TEXT =
      {false, true, false, true, false, false, false, false, true};

  private static int updateColorIndex(int color) {
    int[] colors = de.amando.lagermod.core.data.HudPanel.TITLE_COLORS;
    for (int i = 0; i < colors.length; i++) {
      if (colors[i] == (color & 0xFFFFFF)) {
        return i;
      }
    }
    return 4;
  }

  private static int compareCb(String a, String b) {
    return LagerService.naturalCompare(a, b);
  }

  /** "CB: Alle ▸ CB2 CB5": nur, wenn Kisten einen CB haben. Klick wechselt den Filter. */
  private void addCbChips(HorizontalListWidget controls) {
    if (!de.amando.lagermod.core.server.CityBuild.enabled()) {
      cbFilter = null;
      return;
    }
    java.util.Set<String> cbs = new java.util.TreeSet<>(LagerScreen::compareCb);
    for (StorageChest chest : this.lager().activeStorage().getChests()) {
      if (chest.getCb() != null) {
        cbs.add(chest.getCb());
      }
    }
    if (cbFilter != null && !cbs.contains(cbFilter)) {
      cbFilter = null;
    }
    if (cbs.isEmpty()) {
      return;
    }
    List<String> order = new ArrayList<>(cbs);
    Component label = Component.translatable("lagermod.cb.filter",
        cbFilter == null ? Component.translatable("lagermod.category.all")
            : de.amando.lagermod.core.server.CityBuild.badge(cbFilter));
    ButtonWidget button = ButtonWidget.component(label, () -> {
      this.keepForm();
      int index = cbFilter == null ? -1 : order.indexOf(cbFilter);
      cbFilter = index + 1 < order.size() ? order.get(index + 1) : null;
      this.clearSelection();
      this.reload();
    });
    button.addId(cbFilter == null ? "lager-chip" : "lager-chip-active");
    button.addId("lager-w80");
    controls.addEntry(button);
  }

  private ButtonWidget chip(Component label, boolean active, String category) {
    ButtonWidget chip = ButtonWidget.component(mark(label, active), () -> {
      this.keepForm();
      categoryFilter = category;
      this.clearSelection();
      this.reload();
    });
    chip.addId(active ? "lager-chip-active" : "lager-chip");
    chip.addId(widthId(category == null ? net.labymod.api.util.I18n.translate("lagermod.category.all") : "● " + category, 6.0F, 24));
    return chip;
  }

  /** Hinweis, wenn Kisten lange nicht gescannt wurden. */
  private void addStaleHint(FlexibleContentWidget root) {
    if (!this.addon.configuration().staleReminder().get()) {
      return;
    }
    int days = Math.max(1, this.addon.configuration().staleDays().get());
    int stale = this.lager().staleChests(days).size();
    if (stale == 0) {
      return;
    }
    ComponentWidget hint = ComponentWidget.component(stale == 1
        ? Component.translatable("lagermod.stale.one", Component.text(days))
        : Component.translatable("lagermod.stale.many", Component.text(stale),
            Component.text(days)));
    hint.addId("lager-hint-warn");
    root.addContent(hint);
  }

  private FlexibleContentWidget buildForm() {
    this.itemInput = this.field("lagermod.placeholder.item", "lager-field", this.keptItem);
    this.amountInput = this.field("lagermod.placeholder.amount", "lager-field-amount",
        this.keptAmount);
    this.rowInput = this.field("lagermod.placeholder.row", "lager-field", this.keptRow);
    this.chestInput = this.field("lagermod.placeholder.chest", "lager-field", this.keptChest);
    this.positionButton = ButtonWidget.component(this.positionLabel(), this::cyclePosition);
    this.positionButton.addId("lager-btn-position");

    FlexibleContentWidget form = new FlexibleContentWidget();
    form.orientation().set(FlexibleContentOrientation.VERTICAL);
    form.addId("lager-form");

    ComponentWidget formTitle = ComponentWidget.component(
        Component.translatable("lagermod.form.title"));
    formTitle.addId("lager-form-title");
    form.addContent(formTitle);

    form.addContent(this.row("lager-form-row", this.column(this.itemInput),
        this.column(this.amountInput)));
    form.addContent(this.row("lager-form-row", this.column(this.rowInput),
        this.column(this.chestInput), this.column(this.positionButton)));

    ButtonWidget add = ButtonWidget.component(Component.translatable("lagermod.btn.add"),
        () -> this.applyChange(true));
    add.addId("lager-btn-add");
    ButtonWidget remove = ButtonWidget.component(Component.translatable("lagermod.btn.remove"),
        () -> this.applyChange(false));
    remove.addId("lager-btn-remove");
    form.addContent(this.row("lager-form-row", add, remove));
    return form;
  }

  /** Panel unter dem Formular: das gewählte Item oder die gewählte Kiste mit Aktionen. */
  private Widget buildSelectionPanel() {
    List<StockRow> places;
    Component headline;
    List<Widget> topButtons = new ArrayList<>();
    Component placeHint = null;

    if (this.tab == Tab.ITEMS && this.selectedKey != null) {
      ItemSummary summary = this.findSummary(this.selectedKey);
      if (summary == null) {
        this.clearSelection();
        return null;
      }
      places = summary.places();
      headline = Component.translatable("lagermod.selection.item",
          Component.text(summary.label()),
          Component.text(StackFormat.number(summary.total())),
          Component.text(StackFormat.stacks(summary.total())),
          Component.text(StackFormat.chests(summary.total())));

      topButtons.add(this.guideButton(summary.places(), summary.label()));
      if (this.addon.configuration().placeHint().get()) {
        StorageChest fit = this.lager().suggestPlace(summary);
        placeHint = fit == null ? Component.translatable("lagermod.place.none")
            : fit.freeSlots() >= 0
                ? Component.translatable("lagermod.place.fits_free", chestLabel(fit),
                    Component.text(fit.freeSlots()))
                : Component.translatable("lagermod.place.fits", chestLabel(fit));
      }

      List<HudPanel> panels = this.lager().hudPanels();
      for (HudPanel panel : panels) {
        boolean pinned = this.lager().isPinned(panel.getId(), summary.key());
        Component label = panels.size() <= 1
            ? Component.translatable(pinned ? "lagermod.btn.unpin" : "lagermod.btn.pin")
            : Component.text((pinned ? "★ " : "☆ ") + panel.getName());
        ButtonWidget pin = ButtonWidget.component(label, () -> {
          this.keepForm();
          this.lager().togglePinned(panel.getId(), summary.key());
          this.reload();
        });
        pin.addId(pinned ? "lager-btn-active" : "lager-btn-small");
        topButtons.add(pin);
      }

      ButtonWidget minimum = ButtonWidget.component(summary.minimum() > 0
          ? Component.translatable("lagermod.btn.minimum_set",
              Component.text(StackFormat.number(summary.minimum())))
          : Component.translatable("lagermod.btn.minimum"), () -> {
            this.keepForm();
            int value = StackFormat.parse(this.keptAmount);
            if (value < 0) {
              this.say(Component.translatable("lagermod.feedback.minimum_hint"), true);
            } else {
              this.lager().setMinimum(summary.key(), value);
              this.say(value == 0
                  ? Component.translatable("lagermod.feedback.minimum_cleared")
                  : Component.translatable("lagermod.feedback.minimum_saved",
                      Component.text(StackFormat.number(value))), false);
            }
            this.reload();
          });
      minimum.addId("lager-btn-small");
      topButtons.add(minimum);
    } else if (this.tab == Tab.CHESTS && this.selectedChestId != null) {
      StorageChest chest = this.lager().activeStorage().findChestById(this.selectedChestId);
      if (chest == null) {
        this.clearSelection();
        return null;
      }
      places = new ArrayList<>();
      for (StoredItem item : chest.getItems()) {
        places.add(new StockRow(chest, item));
      }
      headline = Component.translatable("lagermod.selection.chest", chestLabel(chest),
          Component.text(chest.getItems().size()),
          Component.text(StackFormat.number(chest.totalAmount())));
      if (chest.freeSlots() >= 0) {
        headline = Component.empty().append(headline).append(Component.translatable(
            "lagermod.selection.slots", Component.text(chest.freeSlots()),
            Component.text(chest.getSlots())));
      }
      topButtons.add(this.guideButton(places, chest.getName() == null
          ? I18n.translate("lagermod.guide.chest") : chest.getName()));

      String token = "chest:" + chest.getId();
      ButtonWidget delete = ButtonWidget.component(Component.translatable(
          token.equals(this.confirmToken) ? "lagermod.btn.confirm" : "lagermod.btn.delete_chest"),
          () -> {
            this.keepForm();
            if (token.equals(this.confirmToken)) {
              this.lager().deleteChest(chest);
              this.clearSelection();
              this.say(Component.translatable("lagermod.feedback.chest_deleted"), false);
            } else {
              this.confirmToken = token;
            }
            this.reload();
          });
      delete.addId("lager-btn-danger");
      topButtons.add(delete);
    } else {
      return null;
    }

    FlexibleContentWidget panel = new FlexibleContentWidget();
    panel.orientation().set(FlexibleContentOrientation.VERTICAL);
    panel.addId("lager-selection");

    ComponentWidget title = ComponentWidget.component(headline);
    title.addId("lager-selection-title");
    panel.addContent(this.row("lager-selection-head", title, this.row("lager-selection-buttons",
        topButtons.toArray(new Widget[0]))));
    if (placeHint != null) {
      ComponentWidget hint = ComponentWidget.component(placeHint);
      hint.addId("lager-hint-info");
      panel.addContent(hint);
    }

    VerticalListWidget<Widget> placeList = new VerticalListWidget<>();
    placeList.addId("lager-place-list");
    for (StockRow place : places) {
      placeList.addChild(this.buildPlaceRow(place));
    }
    ScrollWidget placeScroll = new ScrollWidget(placeList);
    placeScroll.addId("lager-place-scroll");
    panel.addContent(placeScroll);

    StockRow selectedPlace = this.findSelectedPlace(places);
    if (selectedPlace != null) {
      panel.addContent(this.buildPlaceActions(selectedPlace));
    }
    if (this.tab == Tab.CHESTS && this.selectedChestId != null
        && this.addon.configuration().categories().get()) {
      StorageChest chest = this.lager().activeStorage().findChestById(this.selectedChestId);
      if (chest != null) {
        panel.addContent(this.buildCategoryRow(chest));
        panel.addContent(this.buildJobCategoryRow(chest));
        if (chest.getCategory() != null) {
          panel.addContent(this.buildCategoryNoteRow(chest.getCategory()));
          if (this.addon.configuration().categoryColors().get()) {
            panel.addContent(this.buildCategoryColorRow(chest.getCategory()));
          }
        }
      }
    }
    return panel;
  }

  /** Kategorie der gewählten Kiste ändern, z. B. "Erze" oder "Farm". */
  private HorizontalListWidget buildCategoryRow(StorageChest chest) {
    this.categoryInput = this.field("lagermod.placeholder.category", "lager-field",
        this.keptCategory);
    ButtonWidget save = ButtonWidget.component(Component.translatable(
        "lagermod.btn.save_category"), () -> {
          this.keepForm();
          this.lager().setCategory(chest, this.keptCategory);
          this.say(this.keptCategory.isBlank()
              ? Component.translatable("lagermod.feedback.category_cleared")
              : Component.translatable("lagermod.feedback.category_saved",
                  Component.text(this.keptCategory)), false);
          this.reload();
        });
    save.addId("lager-btn-small");
    return this.row("lager-form-row", this.column(this.categoryInput), save);
  }

  /** Job-Kategorien zum Anklicken: ein Klick setzt die Kategorie der Kiste. */
  private HorizontalListWidget buildJobCategoryRow(StorageChest chest) {
    HorizontalListWidget row = new HorizontalListWidget();
    row.addId("lager-chip-row");
    for (String job : de.amando.lagermod.core.data.LagerService.JOB_CATEGORIES) {
      boolean active = job.equalsIgnoreCase(chest.getCategory());
      ButtonWidget chip = ButtonWidget.component(mark(this.categoryLabel(job), active), () -> {
        this.keepForm();
        this.lager().setCategory(chest, active ? "" : job);
        this.keptCategory = active ? "" : job;
        this.say(active ? Component.translatable("lagermod.feedback.category_cleared")
            : Component.translatable("lagermod.feedback.category_saved", Component.text(job)),
            false);
        this.reload();
      });
      chip.addId(active ? "lager-chip-active" : "lager-chip");
      chip.addId(widthId("● " + job, 6.0F, 24));
      row.addEntry(chip);
    }
    return row;
  }

  /** Notiz zur Kategorie: was in diese Kisten gehört, z. B. "Eisen, Gold, Diamant". */
  private HorizontalListWidget buildCategoryNoteRow(String category) {
    // Getippter, noch nicht gespeicherter Text bleibt beim Neuladen erhalten
    if (!category.equalsIgnoreCase(this.keptNoteCategory)) {
      String saved = this.lager().categoryNote(category);
      this.keptNote = saved == null ? "" : saved;
      this.keptNoteCategory = category;
    }
    this.noteInput = this.field("lagermod.placeholder.category_note", "lager-field",
        this.keptNote);
    ButtonWidget save = ButtonWidget.component(Component.translatable("lagermod.btn.save_note"),
        () -> {
          this.keepForm();
          this.lager().setCategoryNote(category, this.keptNote);
          this.say(Component.translatable("lagermod.feedback.note_saved",
              Component.text(category)), false);
          this.reload();
        });
    save.addId("lager-btn-small");
    return this.row("lager-form-row", this.column(this.noteInput), save);
  }

  /** Farbe für die Kategorie wählen: 9 Farben und "keine". */
  private HorizontalListWidget buildCategoryColorRow(String category) {
    HorizontalListWidget row = new HorizontalListWidget();
    row.addId("lager-color-row");
    ComponentWidget label = ComponentWidget.component(Component.translatable(
        "lagermod.category.color", Component.text(category)));
    label.addId("lager-color-label");
    row.addEntry(label);
    Integer current = this.lager().categoryColor(category);
    for (int rgb : HudPanel.TITLE_COLORS) {
      ButtonWidget swatch = ButtonWidget.component(Component.text("●").color(
          net.labymod.api.client.component.format.TextColor.color(rgb)), () -> {
            this.keepForm();
            this.lager().setCategoryColor(category, rgb);
            this.reload();
          });
      swatch.addId(current != null && current == rgb ? "lager-swatch-active" : "lager-swatch");
      row.addEntry(swatch);
    }
    ButtonWidget none = ButtonWidget.component(Component.text("✕"), () -> {
      this.keepForm();
      this.lager().setCategoryColor(category, null);
      this.reload();
    });
    none.addId(current == null ? "lager-swatch-active" : "lager-swatch");
    row.addEntry(none);
    return row;
  }

  /** Name der Kategorie, mit Farbpunkt und in ihrer Farbe, wenn eine gesetzt ist. */
  private Component categoryLabel(String category) {
    Integer rgb = this.addon.configuration().categoryColors().get()
        ? this.lager().categoryColor(category) : null;
    if (rgb == null) {
      return Component.text(category);
    }
    net.labymod.api.client.component.format.TextColor color =
        net.labymod.api.client.component.format.TextColor.color(rgb);
    return Component.text("● ").color(color).append(Component.text(category).color(color));
  }

  /** Knopf "Hinführen": startet den Wegweiser zur nächsten dieser Kisten und schließt das Fenster. */
  private ButtonWidget guideButton(List<StockRow> places, String label) {
    ButtonWidget guide = ButtonWidget.component(Component.translatable("lagermod.btn.guide"),
        () -> {
          this.keepForm();
          List<StorageChest> chests = new ArrayList<>();
          for (StockRow place : places) {
            chests.add(place.chest());
          }
          MarkerController.StartResult result = this.addon.marker().startNearest(chests, label);
          if (result == MarkerController.StartResult.STARTED) {
            this.closeLagerUi();
            return;
          }
          this.say(Component.translatable(switch (result) {
            case DISABLED -> "lagermod.guide.disabled";
            case OTHER_WORLD -> "lagermod.guide.other_world";
            default -> "lagermod.guide.no_position";
          }), true);
          this.reload();
        });
    guide.addId("lager-btn-guide");
    return guide;
  }

  private DivWidget buildPlaceRow(StockRow place) {
    boolean selected = this.isSelectedPlace(place);
    DivWidget row = new DivWidget();
    row.addId(selected ? "lager-place-selected" : "lager-place");

    ItemStackWidget icon = new ItemStackWidget(iconFor(place.item()));
    icon.addId("lager-place-icon");
    ComponentWidget label = ComponentWidget.component(this.tab == Tab.ITEMS
        ? locationLabel(place.chest())
        : Component.text(place.item().getLabel()));
    label.addId("lager-place-label");
    ComponentWidget amount = ComponentWidget.text(StackFormat.number(place.item().getAmount())
        + "×  (" + StackFormat.stacks(place.item().getAmount()) + ")");
    amount.addId("lager-place-amount");
    row.addChild(icon);
    row.addChild(label);
    row.addChild(amount);

    row.setPressable(() -> {
      this.keepForm();
      this.selectedChestId = place.chest().getId();
      this.selectedPlaceItem = place.item().getName();
      this.confirmToken = null;
      this.keptItem = place.item().getName();
      this.keptAmount = String.valueOf(place.item().getAmount());
      this.keptRow = place.chest().getRow();
      this.keptChest = place.chest().getNumber();
      this.setPositionIndex(place.chest().getPosition());
      this.reload();
    });
    return row;
  }

  private HorizontalListWidget buildPlaceActions(StockRow place) {
    ButtonWidget setAmount = ButtonWidget.component(
        Component.translatable("lagermod.btn.set_amount"), () -> {
          this.keepForm();
          int value = StackFormat.parse(this.keptAmount);
          if (value < 0) {
            this.say(Component.translatable("lagermod.feedback.invalid_amount"), true);
          } else {
            this.lager().setAmount(place, value);
            this.say(Component.translatable("lagermod.feedback.amount_set",
                Component.text(place.item().getLabel()),
                Component.text(StackFormat.number(value))), false);
          }
          this.reload();
        });
    setAmount.addId("lager-btn-small");

    ButtonWidget move = ButtonWidget.component(Component.translatable("lagermod.btn.move"),
        () -> {
          this.keepForm();
          ChangeResult result = this.lager().moveItem(place, this.keptRow, this.keptChest,
              POSITIONS[this.positionIndex]);
          this.selectedChestId = result.chest() == null ? null : result.chest().getId();
          this.say(Component.translatable("lagermod.feedback.moved",
              Component.text(place.item().getLabel()),
              result.chest() == null ? Component.text("-") : locationLabel(result.chest())),
              false);
          this.reload();
        });
    move.addId("lager-btn-small");

    String token = "item:" + place.chest().getId() + ":" + place.item().getName();
    ButtonWidget delete = ButtonWidget.component(Component.translatable(
        token.equals(this.confirmToken) ? "lagermod.btn.confirm" : "lagermod.btn.delete"), () -> {
          this.keepForm();
          if (token.equals(this.confirmToken)) {
            this.lager().deleteItem(place);
            this.selectedPlaceItem = null;
            this.confirmToken = null;
            this.say(Component.translatable("lagermod.feedback.deleted",
                Component.text(place.item().getLabel())), false);
          } else {
            this.confirmToken = token;
          }
          this.reload();
        });
    delete.addId("lager-btn-danger");

    return this.row("lager-place-actions", setAmount, move, delete);
  }

  private void populateList() {
    if (this.list == null) {
      return;
    }
    List<Widget> cards = new ArrayList<>();
    if (this.tab == Tab.ITEMS) {
      List<ItemSummary> summaries = this.lager().summaries(this.searchQuery, categoryFilter);
      if (cbFilter != null) {
        summaries.removeIf(summary -> summary.places().stream()
            .noneMatch(place -> cbFilter.equals(place.chest().getCb())));
      }
      switch (sort) {
        case AMOUNT -> summaries.sort(Comparator.comparingInt(ItemSummary::total).reversed());
        case CHECKED -> summaries.sort(Comparator.comparingLong(LagerScreen::oldestCheck));
        default -> {
          // Schon nach Name sortiert
        }
      }
      for (ItemSummary summary : summaries) {
        cards.add(this.buildItemCard(summary));
      }
    } else {
      List<StorageChest> chests = this.lager().chests(this.searchQuery, categoryFilter);
      if (cbFilter != null) {
        chests.removeIf(chest -> !cbFilter.equals(chest.getCb()));
      }
      switch (sort) {
        case AMOUNT -> chests.sort(Comparator.comparingInt(StorageChest::totalAmount).reversed());
        case CHECKED -> chests.sort(Comparator.comparingLong(StorageChest::getLastChecked));
        case SPACE -> chests.sort(Comparator.comparingInt(StorageChest::freeSlots).reversed());
        default -> {
          // Schon nach Reihe und Nummer sortiert
        }
      }
      for (StorageChest chest : chests) {
        cards.add(this.buildChestCard(chest));
      }
    }

    if (cards.isEmpty()) {
      DivWidget emptyPanel = new DivWidget();
      emptyPanel.addId("lager-empty-panel");
      ComponentWidget empty = ComponentWidget.component(this.searchQuery.isBlank()
          ? Component.translatable("lagermod.empty.no_items")
          : Component.translatable("kistenlagermod.screen.search.not_found",
              Component.text(this.searchQuery)));
      empty.addId("lager-empty");
      emptyPanel.addChild(empty);
      this.list.addChildInitialized(emptyPanel);
      return;
    }

    int hidden = 0;
    if (cards.size() > MAX_CARDS) {
      hidden = cards.size() - MAX_CARDS;
      cards = new ArrayList<>(cards.subList(0, MAX_CARDS));
    }
    for (int index = 0; index < cards.size(); index += 2) {
      HorizontalListWidget gridRow = new HorizontalListWidget();
      gridRow.addId("lager-grid-row");
      gridRow.addEntry(cards.get(index));
      if (index + 1 < cards.size()) {
        gridRow.addEntry(cards.get(index + 1));
      } else {
        DivWidget spacer = new DivWidget();
        spacer.addId("lager-card-spacer");
        gridRow.addEntry(spacer);
      }
      this.list.addChildInitialized(gridRow);
    }
    if (hidden > 0) {
      ComponentWidget more = ComponentWidget.component(Component.translatable(
          "lagermod.list.more", Component.text(hidden)));
      more.addId("lager-hint-info");
      this.list.addChildInitialized(more);
    }
  }

  /** Erst suchen, wenn kurz nicht getippt wird: sonst baut jede Taste die ganze Liste neu. */
  private static final java.util.concurrent.ScheduledExecutorService SEARCH_TIMER =
      java.util.concurrent.Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "LagerMod-Suche");
        thread.setDaemon(true);
        return thread;
      });
  private java.util.concurrent.ScheduledFuture<?> pendingSearch;

  private void scheduleSearch() {
    if (this.pendingSearch != null) {
      this.pendingSearch.cancel(false);
    }
    this.pendingSearch = SEARCH_TIMER.schedule(() -> this.addon.labyAPI().minecraft()
        .executeOnRenderThread(this::refreshList), 250L, java.util.concurrent.TimeUnit.MILLISECONDS);
  }

  /** Höchstens so viele Karten auf einmal: Hunderte Karten machen das Fenster sehr langsam. */
  private static final int MAX_CARDS = 120;

  private void refreshList() {
    if (this.list == null) {
      return;
    }
    for (Widget child : new ArrayList<>(this.list.getChildren())) {
      this.list.removeChild(child);
    }
    this.populateList();
  }

  private DivWidget buildItemCard(ItemSummary summary) {
    boolean selected = summary.key().equals(this.selectedKey);
    DivWidget card = new DivWidget();
    card.addId(selected ? "lager-card-selected" : "lager-card");

    ItemStackWidget icon = new ItemStackWidget(iconFor(summary));
    icon.addId("lager-card-icon");

    ComponentWidget name = ComponentWidget.text(summary.label()
        + (summary.pinned() ? "  ★" : ""));
    name.addId("lager-card-name");

    Component itemDetail = Component.translatable(
        "lagermod.card.item_detail", Component.text(StackFormat.stacks(summary.total())),
        Component.text(summary.places().size()));
    if (de.amando.lagermod.core.server.CityBuild.enabled()) {
      java.util.Set<String> cbs = new java.util.TreeSet<>(LagerScreen::compareCb);
      for (StockRow place : summary.places()) {
        if (place.chest().getCb() != null) {
          cbs.add(place.chest().getCb());
        }
      }
      for (String cb : cbs) {
        itemDetail = Component.empty().append(itemDetail).append(Component.text(" "))
            .append(de.amando.lagermod.core.server.CityBuild.badge(cb));
      }
    }
    ComponentWidget detail = ComponentWidget.component(itemDetail);
    detail.addId("lager-card-detail");

    ComponentWidget amount = ComponentWidget.text(StackFormat.number(summary.total()) + "×");
    amount.addId(summary.isLow() ? "lager-card-amount-low"
        : summary.isNearlyLow() ? "lager-card-amount-warn" : "lager-card-amount");

    card.addChild(icon);
    card.addChild(name);
    card.addChild(detail);
    card.addChild(amount);
    card.setPressable(() -> {
      this.keepForm();
      if (summary.key().equals(this.selectedKey)) {
        this.clearSelection();
      } else {
        this.clearSelection();
        this.selectedKey = summary.key();
        this.keptItem = summary.name();
      }
      this.reload();
    });
    return card;
  }

  private DivWidget buildChestCard(StorageChest chest) {
    boolean selected = chest.getId().equals(this.selectedChestId);
    DivWidget card = new DivWidget();
    card.addId(selected ? "lager-card-selected" : "lager-card");

    StoredItem first = chest.getItems().isEmpty() ? null : chest.getItems().get(0);
    ItemStackWidget icon = new ItemStackWidget(first == null ? ItemNames.placeholder()
        : iconFor(first));
    icon.addId("lager-card-icon");

    ComponentWidget name = ComponentWidget.component(chestLabel(chest));
    name.addId("lager-card-name");

    StringBuilder contents = new StringBuilder();
    for (StoredItem item : chest.getItems()) {
      if (contents.length() > 40) {
        contents.append(" …");
        break;
      }
      if (contents.length() > 0) {
        contents.append(", ");
      }
      contents.append(item.getLabel()).append(' ').append(item.getAmount());
    }
    Component detailText = Component.text(contents.length() == 0 ? "-" : contents.toString());
    if (chest.getCategory() != null && this.addon.configuration().categories().get()) {
      detailText = Component.empty().append(this.categoryLabel(chest.getCategory()))
          .append(Component.text(" · ")).append(detailText);
    }
    ComponentWidget detail = ComponentWidget.component(detailText);
    detail.addId("lager-card-detail");

    long age = chest.ageDays();
    int staleDays = Math.max(1, this.addon.configuration().staleDays().get());
    boolean slotsKnown = chest.freeSlots() >= 0;
    ComponentWidget amount = ComponentWidget.component(age == 0
        ? Component.translatable("lagermod.card.checked_today")
        : Component.translatable("lagermod.card.checked_days", Component.text(age)));
    amount.addId((age >= staleDays ? "lager-card-age-old" : "lager-card-age")
        + (slotsKnown ? "-bottom" : ""));

    card.addChild(icon);
    card.addChild(name);
    card.addChild(detail);
    card.addChild(amount);
    if (slotsKnown) {
      ComponentWidget slots = ComponentWidget.component(chest.isFull()
          ? Component.translatable("lagermod.card.full")
          : Component.translatable("lagermod.card.free", Component.text(chest.freeSlots())));
      slots.addId(chest.isFull() ? "lager-card-slots-full"
          : chest.isNearlyFull() ? "lager-card-slots-warn" : "lager-card-slots");
      card.addChild(slots);
    }
    card.setPressable(() -> {
      this.keepForm();
      boolean wasSelected = chest.getId().equals(this.selectedChestId);
      this.clearSelection();
      if (!wasSelected) {
        this.selectedChestId = chest.getId();
        this.keptCategory = chest.getCategory() == null ? "" : chest.getCategory();
        this.keptRow = chest.getRow();
        this.keptChest = chest.getNumber();
        this.setPositionIndex(chest.getPosition());
      }
      this.reload();
    });
    return card;
  }

  // ----- Kisten-Karte -----

  private static final int MAP_CELLS_PER_LINE = 14;

  /** Alle Kisten als Kästchen, Reihe für Reihe. Farbig nach Kategorie, volle Kisten rot. */
  private void buildMapView(FlexibleContentWidget root) {
    this.list = null;
    this.addFeedback(root);
    this.addStaleHint(root);
    root.addContent(this.buildListBar());
    HorizontalListWidget categoryRow = this.buildCategoryFilterRow();
    if (categoryRow != null) {
      root.addContent(categoryRow);
    }
    ComponentWidget legend = ComponentWidget.component(Component.translatable(
        "lagermod.map.legend"));
    legend.addId("lager-section-title");
    root.addContent(legend);

    Map<String, List<StorageChest>> byRow = new java.util.TreeMap<>(LagerScreen::naturalCompare);
    for (StorageChest chest : this.lager().chests(this.searchQuery, categoryFilter)) {
      byRow.computeIfAbsent(chest.getRow().isEmpty() ? "-" : chest.getRow(),
          row -> new ArrayList<>()).add(chest);
    }

    VerticalListWidget<Widget> rows = new VerticalListWidget<>();
    rows.addId("lager-list");
    if (byRow.isEmpty()) {
      DivWidget emptyPanel = new DivWidget();
      emptyPanel.addId("lager-empty-panel");
      ComponentWidget empty = ComponentWidget.component(Component.translatable(
          "lagermod.empty.no_items"));
      empty.addId("lager-empty");
      emptyPanel.addChild(empty);
      rows.addChild(emptyPanel);
    }
    for (Map.Entry<String, List<StorageChest>> entry : byRow.entrySet()) {
      List<StorageChest> chests = entry.getValue();
      chests.sort(Comparator.comparing(StorageChest::getNumber, LagerScreen::naturalCompare)
          .thenComparing(StorageChest::getPosition));
      for (int start = 0; start < chests.size(); start += MAP_CELLS_PER_LINE) {
        HorizontalListWidget line = new HorizontalListWidget();
        line.addId("lager-map-row");
        ComponentWidget label = ComponentWidget.component(start == 0
            ? Component.translatable("lagermod.map.row", Component.text(entry.getKey()))
            : Component.empty());
        label.addId("lager-map-label");
        line.addEntry(label);
        for (StorageChest chest : chests.subList(start,
            Math.min(chests.size(), start + MAP_CELLS_PER_LINE))) {
          line.addEntry(this.mapCell(chest));
        }
        rows.addChild(line);
      }
    }
    ScrollWidget scroll = new ScrollWidget(rows);
    scroll.addId("lager-scroll");
    root.addFlexibleContent(scroll);
  }

  private ButtonWidget mapCell(StorageChest chest) {
    String text = chest.getNumber().isEmpty() ? "?" : chest.getNumber();
    if (chest.getPosition() != ChestPosition.NONE) {
      text += I18n.translate(chest.getPosition().translationKey()).substring(0, 1);
    }
    Component label = Component.text(text);
    Integer rgb = this.addon.configuration().categoryColors().get()
        ? this.lager().categoryColor(chest.getCategory()) : null;
    if (rgb != null && !chest.isFull()) {
      label = label.color(net.labymod.api.client.component.format.TextColor.color(rgb));
    }
    ButtonWidget cell = ButtonWidget.component(label, () -> {
      this.keepForm();
      this.tab = Tab.CHESTS;
      this.clearSelection();
      this.selectedChestId = chest.getId();
      this.keptCategory = chest.getCategory() == null ? "" : chest.getCategory();
      this.keptRow = chest.getRow();
      this.keptChest = chest.getNumber();
      this.setPositionIndex(chest.getPosition());
      this.reload();
    });
    cell.addId(chest.isFull() ? "lager-map-cell-full"
        : chest.getItems().isEmpty() ? "lager-map-cell-empty"
            : chest.isNearlyFull() ? "lager-map-cell-warn" : "lager-map-cell");
    return cell;
  }

  /** "2" vor "10": Zahlen werden als Zahlen verglichen. */
  private static int naturalCompare(String a, String b) {
    Integer numberA = parseNumber(a);
    Integer numberB = parseNumber(b);
    if (numberA != null && numberB != null) {
      int result = Integer.compare(numberA, numberB);
      return result != 0 ? result : a.trim().compareToIgnoreCase(b.trim());
    }
    if (numberA != null || numberB != null) {
      // Reine Zahlen zuerst, dann Text: eine feste Reihenfolge, auch bei gemischten Werten
      return numberA != null ? -1 : 1;
    }
    return a.trim().compareToIgnoreCase(b.trim());
  }

  private static Integer parseNumber(String value) {
    try {
      return Integer.parseInt(value.trim());
    } catch (NumberFormatException e) {
      return null;
    }
  }

  // ----- Wird knapp -----

  private void buildLowView(FlexibleContentWidget root) {
    // Mindestmenge eintragen: ab wie viel ein Item knapp ist
    FlexibleContentWidget form = new FlexibleContentWidget();
    form.orientation().set(FlexibleContentOrientation.VERTICAL);
    form.addId("lager-form");
    ComponentWidget formTitle = ComponentWidget.component(Component.translatable(
        "lagermod.low.form_title"));
    formTitle.addId("lager-form-title");
    form.addContent(formTitle);
    this.itemInput = this.field("lagermod.placeholder.item", "lager-field", this.keptItem);
    this.amountInput = this.field("lagermod.placeholder.minimum", "lager-field-amount",
        this.keptAmount);
    ButtonWidget set = ButtonWidget.component(Component.translatable("lagermod.btn.set_minimum"),
        () -> {
          this.keepForm();
          int value = StackFormat.parse(this.keptAmount);
          if (this.keptItem.isBlank()) {
            this.say(Component.translatable("lagermod.feedback.invalid_name"), true);
          } else if (value < 0) {
            this.say(Component.translatable("lagermod.feedback.invalid_amount"), true);
          } else {
            this.lager().setMinimumByName(this.keptItem, value);
            this.say(value == 0
                ? Component.translatable("lagermod.feedback.minimum_removed",
                    Component.text(capitalize(this.keptItem)))
                : Component.translatable("lagermod.feedback.minimum_set",
                    Component.text(capitalize(this.keptItem)),
                    Component.text(StackFormat.number(value))), false);
            this.keptItem = "";
            this.keptAmount = "";
          }
          this.reload();
        });
    set.addId("lager-btn-small");
    form.addContent(this.row("lager-form-row", this.column(this.itemInput),
        this.column(this.amountInput), set));
    root.addContent(form);
    this.addFeedback(root);
    HorizontalListWidget bar = new HorizontalListWidget();
    bar.addId("lager-list-bar");
    ComponentWidget title = ComponentWidget.component(Component.translatable(
        "lagermod.section.low"));
    title.addId("lager-list-bar-title");
    bar.addEntry(title);
    ButtonWidget copy = ButtonWidget.component(Component.translatable("lagermod.btn.copy_missing"),
        () -> {
          if (this.lager().lowStock().isEmpty()) {
            this.say(Component.translatable("lagermod.feedback.nothing_missing"), true);
          } else {
            this.addon.labyAPI().minecraft().setClipboard(this.lager().missingListText());
            this.say(Component.translatable("lagermod.feedback.missing_copied"), false);
          }
          this.reload();
        });
    copy.addId("lager-chip-sort");
    copy.addId(widthId(net.labymod.api.util.I18n.translate("lagermod.btn.copy_missing"), 6.0F, 24));
    bar.addEntry(copy);
    root.addContent(bar);

    this.list = null;
    VerticalListWidget<Widget> lowList = new VerticalListWidget<>();
    lowList.addId("lager-list");
    List<ItemSummary> low = this.lager().minimumItems();
    if (low.isEmpty()) {
      DivWidget emptyPanel = new DivWidget();
      emptyPanel.addId("lager-empty-panel");
      ComponentWidget empty = ComponentWidget.component(Component.translatable(
          "lagermod.empty.no_low"));
      empty.addId("lager-empty");
      emptyPanel.addChild(empty);
      lowList.addChild(emptyPanel);
    }
    for (ItemSummary summary : low) {
      DivWidget row = new DivWidget();
      row.addId("lager-low-row");
      ItemStackWidget icon = new ItemStackWidget(iconFor(summary));
      icon.addId("lager-card-icon");
      ComponentWidget name = ComponentWidget.text(summary.label());
      name.addId("lager-card-name");
      ComponentWidget detail = ComponentWidget.component(Component.translatable(
          "lagermod.low.detail", Component.text(StackFormat.number(summary.total())),
          Component.text(StackFormat.number(summary.minimum())),
          Component.text(StackFormat.number(Math.max(0, summary.minimum() - summary.total())))));
      detail.addId("lager-card-detail");
      ComponentWidget amount = ComponentWidget.text(StackFormat.number(summary.total()) + " / "
          + StackFormat.number(summary.minimum()));
      amount.addId(summary.isLow() || summary.total() == 0 ? "lager-card-amount-low"
          : summary.isNearlyLow() ? "lager-card-amount-warn" : "lager-card-amount-ok");
      row.addChild(icon);
      row.addChild(name);
      row.addChild(detail);
      row.addChild(amount);
      row.setPressable(() -> {
        // Zum Ändern: Item und Mindestmenge oben ins Feld
        this.keptItem = summary.label();
        this.keptAmount = String.valueOf(summary.minimum());
        this.reload();
      });
      lowList.addChild(row);
    }
    ScrollWidget scroll = new ScrollWidget(lowList);
    scroll.addId("lager-scroll");
    root.addFlexibleContent(scroll);
  }

  // ----- Bestand: jedes Item mit allen Kisten -----

  private void buildStockOverview(FlexibleContentWidget root) {
    this.list = null;
    this.addFeedback(root);
    List<ItemSummary> summaries = this.lager().summaries(this.searchQuery);
    int chestCount = 0;
    java.util.Set<String> chestIds = new java.util.HashSet<>();
    for (ItemSummary summary : summaries) {
      for (StockRow place : summary.places()) {
        chestIds.add(place.chest().getId());
      }
    }
    chestCount = chestIds.size();
    HorizontalListWidget bar = new HorizontalListWidget();
    bar.addId("lager-list-bar");
    ComponentWidget title = ComponentWidget.component(Component.translatable(
        "lagermod.stock.title", Component.text(summaries.size()), Component.text(chestCount)));
    title.addId("lager-list-bar-title");
    bar.addEntry(title);
    root.addContent(bar);
    root.addContent(this.hint("lagermod.stock.hint"));

    VerticalListWidget<Widget> rows = new VerticalListWidget<>();
    rows.addId("lager-list");
    if (summaries.isEmpty()) {
      DivWidget emptyPanel = new DivWidget();
      emptyPanel.addId("lager-empty-panel");
      ComponentWidget empty = ComponentWidget.component(Component.translatable(
          "lagermod.empty.stock"));
      empty.addId("lager-empty");
      emptyPanel.addChild(empty);
      rows.addChild(emptyPanel);
    }
    int stockShown = 0;
    for (ItemSummary summary : summaries) {
      if (stockShown++ >= MAX_CARDS / 2) {
        ComponentWidget more = ComponentWidget.component(Component.translatable(
            "lagermod.list.more", Component.text(summaries.size() - MAX_CARDS / 2)));
        more.addId("lager-hint-info");
        rows.addChild(more);
        break;
      }
      DivWidget head = new DivWidget();
      head.addId("lager-place-selected");
      ItemStackWidget icon = new ItemStackWidget(iconFor(summary));
      icon.addId("lager-place-icon");
      ComponentWidget label = ComponentWidget.component(Component.translatable(
          "lagermod.stock.item", Component.text(summary.label())));
      label.addId("lager-place-label");
      ComponentWidget amount = ComponentWidget.text(StackFormat.number(summary.total()) + "×");
      amount.addId("lager-place-amount");
      head.addChild(icon);
      head.addChild(label);
      head.addChild(amount);
      rows.addChild(head);
      for (StockRow place : summary.places()) {
        rows.addChild(this.stockPlaceRow(summary, place));
      }
    }
    ScrollWidget scroll = new ScrollWidget(rows);
    scroll.addId("lager-scroll");
    root.addFlexibleContent(scroll);
  }

  /** "↳ A 1 Oben · Miner · Fass   640×", Klick = Hinführen. */
  private DivWidget stockPlaceRow(ItemSummary summary, StockRow place) {
    StorageChest chest = place.chest();
    DivWidget row = new DivWidget();
    row.addId("lager-cat-row");
    Component text = Component.text("     ↳ ").append(locationLabel(chest));
    if (chest.getCategory() != null && this.addon.configuration().categories().get()) {
      text = text.append(Component.text("  ·  ")).append(this.categoryLabel(chest.getCategory()));
    }
    if (chest.getBlockType() != null) {
      text = text.append(Component.text("  ·  " + chest.getBlockType()));
    }
    ComponentWidget label = ComponentWidget.component(text);
    label.addId("lager-storage-label");
    ComponentWidget amount = ComponentWidget.text(StackFormat.number(place.item().getAmount())
        + "×   ➜");
    amount.addId("lager-cat-open");
    row.addChild(label);
    row.addChild(amount);
    row.setPressable(() -> {
      MarkerController.StartResult result = this.addon.marker().startNearest(List.of(chest),
          summary.label());
      if (result == MarkerController.StartResult.STARTED) {
        this.closeLagerUi();
        return;
      }
      this.say(Component.translatable(switch (result) {
        case DISABLED -> "lagermod.guide.disabled";
        case OTHER_WORLD -> "lagermod.guide.other_world";
        default -> "lagermod.guide.no_position";
      }), true);
      this.reload();
    });
    return row;
  }

  // ----- Schilder -----

  /** Die Zeilen fürs Schild an dieser Kiste, höchstens 4. */
  private List<String> signLines(StorageChest chest) {
    LagerConfig config = this.addon.configuration();
    List<String> lines = new ArrayList<>();
    // Erste Zeile wird nie abgeschnitten: bei langen Nummern kürzer schreiben
    String first = "Reihe " + chest.getRow() + " Kiste " + chest.getNumber();
    if (first.length() > 15) {
      first = chest.getRow() + " / Kiste " + chest.getNumber();
    }
    if (first.length() > 15) {
      first = chest.getRow() + " / " + chest.getNumber();
    }
    lines.add(first);
    String position = chest.getPosition() == ChestPosition.NONE ? ""
        : net.labymod.api.util.I18n.translate(chest.getPosition().translationKey())
            .toUpperCase(java.util.Locale.ROOT);
    if (config.signBlock().get() && chest.getBlockType() != null) {
      position = position.isEmpty() ? chest.getBlockType() : position + " · "
          + chest.getBlockType();
    }
    if (!position.isEmpty()) {
      lines.add(position);
    }
    if (config.signCategory().get() && config.categories().get()
        && chest.getCategory() != null) {
      lines.add(chest.getCategory());
    }
    if (config.signItems().get() && chest.getItems().isEmpty() && chest.getName() != null) {
      // Von Hand eingetragen: was drin ist, steht im Namen der Kiste
      lines.add(chest.getName());
    }
    if (config.signItems().get() && !chest.getItems().isEmpty()) {
      List<StoredItem> items = new ArrayList<>(chest.getItems());
      items.sort(Comparator.comparingInt(StoredItem::getAmount).reversed());
      StringBuilder text = new StringBuilder();
      // Ein Schild hat nur etwa 15 Zeichen pro Zeile: das häufigste Item
      for (int i = 0; i < Math.min(1, items.size()); i++) {
        if (i > 0) {
          text.append(", ");
        }
        text.append(items.get(i).getLabel());
      }
      lines.add(text.toString());
    }
    List<String> result = new ArrayList<>();
    List<String> four = lines.size() > 4 ? lines.subList(0, 4) : lines;
    for (int i = 0; i < four.size(); i++) {
      String line = four.get(i);
      result.add(i > 0 && line.length() > 15 ? line.substring(0, 15) : line);
    }
    return result;
  }

  /** Schild-Formular mit den Daten einer Kiste füllen, oder leeren für eine neue. */
  private void loadSignForm(StorageChest chest) {
    if (chest == null) {
      // Nächste freie Nummer schon ausfüllen
      String[] next = this.lager().suggestNextChest();
      this.keptRow = next == null ? "" : next[0];
      this.keptChest = next == null ? "" : next[1];
      this.keptName = "";
      this.keptCategory = "";
      this.keptSignBlock = "Kiste";
      this.positionIndex = 0;
      return;
    }
    this.keptRow = chest.getRow() == null ? "" : chest.getRow();
    this.keptChest = chest.getNumber() == null ? "" : chest.getNumber();
    this.keptName = chest.getName() == null ? "" : chest.getName();
    this.keptCategory = chest.getCategory() == null ? "" : chest.getCategory();
    this.keptSignBlock = chest.getBlockType() == null ? "" : chest.getBlockType();
    this.setPositionIndex(chest.getPosition());
  }

  private void buildSignView(FlexibleContentWidget root) {
    this.list = null;
    List<StorageChest> chests = this.lager().chests(this.searchQuery);
    StorageChest selected = this.selectedSignChestId == null ? null
        : this.lager().activeStorage().findChestById(this.selectedSignChestId);
    this.selectedSignChestId = selected == null ? null : selected.getId();
    // Formular mit der gewählten Kiste füllen, sobald eine andere gewählt wurde
    String loadId = selected == null ? "" : selected.getId();
    if (!loadId.equals(this.loadedSignChestId)) {
      this.loadedSignChestId = loadId;
      this.loadSignForm(selected);
    }

    FlexibleContentWidget form = new FlexibleContentWidget();
    form.orientation().set(FlexibleContentOrientation.VERTICAL);
    form.addId("lager-form");
    ComponentWidget title = ComponentWidget.component(selected == null
        ? Component.translatable("lagermod.signs.title_new")
        : Component.translatable("lagermod.signs.title", chestLabel(selected)));
    title.addId("lager-form-title");
    form.addContent(title);

    // Eingabe: Reihe, Kiste, Position, Block, Kategorie, Inhalt (Zeile 4)
    this.rowInput = this.field("lagermod.placeholder.row", "lager-field", this.keptRow);
    this.chestInput = this.field("lagermod.placeholder.chest", "lager-field", this.keptChest);
    this.positionButton = ButtonWidget.component(this.positionLabel(), () -> {
      this.keepForm();
      this.positionIndex = (this.positionIndex + 1) % POSITIONS.length;
      this.reload();
    });
    this.positionButton.addId("lager-btn-position");
    form.addContent(this.row("lager-form-row", this.column(this.rowInput),
        this.column(this.chestInput), this.column(this.positionButton)));
    this.addPickRow(form, "lagermod.signs.block", SIGN_BLOCKS, this.keptSignBlock,
        value -> this.keptSignBlock = value);
    if (this.addon.configuration().categories().get()) {
      List<String> all = this.lager().categories();
      for (int start = 0; start < all.size(); start += 7) {
        this.addPickRow(form, start == 0 ? "lagermod.scan.category_pick"
                : "lagermod.scan.category_more",
            all.subList(start, Math.min(all.size(), start + 7)), this.keptCategory,
            value -> this.keptCategory = value);
      }
    }
    this.nameInput = this.field("lagermod.placeholder.sign_content", "lager-field",
        this.keptName);
    form.addContent(this.row("lager-form-row", this.column(this.nameInput)));

    // Vorschau aus dem Formular (ändert sich bei jedem Klick)
    StorageChest preview = new StorageChest(this.keptRow, this.keptChest,
        POSITIONS[this.positionIndex]);
    preview.setBlockType(this.keptSignBlock);
    preview.setCategory(this.keptCategory);
    preview.setName(this.keptName);
    if (selected != null) {
      preview.getItems().addAll(selected.getItems());
    }
    List<String> lines = this.signLines(preview);
    FlexibleContentWidget sign = new FlexibleContentWidget();
    sign.orientation().set(FlexibleContentOrientation.VERTICAL);
    sign.addId("lager-sign");
    for (String line : lines) {
      // Klick auf eine Zeile kopiert nur diese Zeile (zum Einfügen ins Schild)
      ButtonWidget lineWidget = ButtonWidget.component(Component.text(line), () -> {
        this.keepForm();
        this.addon.labyAPI().minecraft().setClipboard(line);
        this.say(Component.translatable("lagermod.feedback.sign_line_copied",
            Component.text(line)), false);
        this.reload();
      });
      lineWidget.addId("lager-sign-line");
      sign.addContent(lineWidget);
    }
    form.addContent(sign);
    form.addContent(this.hint("lagermod.signs.hint"));

    ButtonWidget save = ButtonWidget.component(Component.translatable(selected == null
        ? "lagermod.btn.sign_save_new" : "lagermod.btn.sign_save"), () -> {
          this.keepForm();
          if (this.keptRow.isBlank() && this.keptChest.isBlank()) {
            this.say(Component.translatable("lagermod.feedback.scan_needs_place"), true);
            this.reload();
            return;
          }
          StorageChest current = this.selectedSignChestId == null ? null
              : this.lager().activeStorage().findChestById(this.selectedSignChestId);
          StorageChest saved = this.lager().saveSignChest(current, this.keptRow,
              this.keptChest, POSITIONS[this.positionIndex], this.keptSignBlock,
              this.keptCategory, this.keptName);
          if (saved == null) {
            this.say(Component.translatable("lagermod.feedback.sign_place_taken"), true);
            this.reload();
            return;
          }
          if (current == null) {
            // Neues Schild eingetragen: gleich das nächste mit der nächsten Nummer anbieten
            this.selectedSignChestId = null;
            this.loadedSignChestId = null;
          } else {
            this.selectedSignChestId = saved.getId();
            this.loadedSignChestId = saved.getId();
          }
          this.say(Component.translatable("lagermod.feedback.sign_saved", chestLabel(saved)),
              false);
          this.reload();
        });
    save.addId("lager-btn-add");
    ButtonWidget fresh = ButtonWidget.component(Component.translatable("lagermod.btn.sign_new"),
        () -> {
          this.selectedSignChestId = null;
          this.loadedSignChestId = null;
          this.feedback = null;
          this.reload();
        });
    fresh.addId("lager-btn-position");
    ButtonWidget copy = ButtonWidget.component(Component.translatable("lagermod.btn.sign_copy"),
        () -> {
          this.keepForm();
          this.addon.labyAPI().minecraft().setClipboard(String.join("\n", lines));
          this.say(Component.translatable("lagermod.feedback.sign_copied"), false);
          this.reload();
        });
    copy.addId("lager-btn-position");
    form.addContent(this.row("lager-form-row", save, fresh, copy));

    if (selected != null) {
      StorageChest chest = selected;
      ButtonWidget done = ButtonWidget.component(Component.translatable(chest.isSignDone()
          ? "lagermod.btn.sign_undone" : "lagermod.btn.sign_done"), () -> {
            this.keepForm();
            this.lager().setSignDone(chest, !chest.isSignDone());
            this.reload();
          });
      done.addId("lager-btn-position");
      ButtonWidget next = ButtonWidget.component(Component.translatable("lagermod.btn.sign_next"),
          () -> {
            int index = chests.indexOf(chest);
            StorageChest following = null;
            // Nächste Kiste ohne Schild, sonst einfach die nächste
            for (int i = 1; i <= chests.size(); i++) {
              StorageChest candidate = chests.get((index + i) % chests.size());
              if (!candidate.isSignDone()) {
                following = candidate;
                break;
              }
            }
            if (following == null && !chests.isEmpty()) {
              following = chests.get((index + 1) % chests.size());
            }
            this.selectedSignChestId = following == null ? null : following.getId();
            this.feedback = null;
            this.reload();
          });
      next.addId("lager-btn-position");
      form.addContent(this.row("lager-form-row", done, next));
    }
    root.addContent(form);
    this.addFeedback(root);

    int doneCount = 0;
    for (StorageChest chest : chests) {
      if (chest.isSignDone()) {
        doneCount++;
      }
    }
    HorizontalListWidget bar = new HorizontalListWidget();
    bar.addId("lager-list-bar");
    ComponentWidget barTitle = ComponentWidget.component(Component.translatable(
        "lagermod.signs.list", Component.text(chests.size()), Component.text(doneCount)));
    barTitle.addId("lager-list-bar-title");
    bar.addEntry(barTitle);
    root.addContent(bar);

    VerticalListWidget<Widget> rows = new VerticalListWidget<>();
    rows.addId("lager-list");
    if (chests.isEmpty()) {
      DivWidget emptyPanel = new DivWidget();
      emptyPanel.addId("lager-empty-panel");
      ComponentWidget empty = ComponentWidget.component(Component.translatable(
          "lagermod.empty.signs"));
      empty.addId("lager-empty");
      emptyPanel.addChild(empty);
      rows.addChild(emptyPanel);
    }
    for (StorageChest chest : chests) {
      boolean active = chest.getId().equals(this.selectedSignChestId);
      DivWidget row = new DivWidget();
      row.addId(active ? "lager-place-selected" : "lager-place");
      List<String> rowLines = this.signLines(chest);
      ComponentWidget label = ComponentWidget.component(Component.empty()
          .append(locationLabel(chest))
          .append(Component.text(rowLines.size() > 1
              ? "  ·  " + String.join(" · ", rowLines.subList(1, rowLines.size())) : "")));
      label.addId("lager-place-label");
      ComponentWidget state = ComponentWidget.component(Component.translatable(
          chest.isSignDone() ? "lagermod.signs.done" : "lagermod.signs.open"));
      state.addId(chest.isSignDone() ? "lager-place-amount-up" : "lager-place-amount");
      row.addChild(label);
      row.addChild(state);
      row.setPressable(() -> {
        this.selectedSignChestId = chest.getId();
        this.feedback = null;
        this.reload();
      });
      rows.addChild(row);
    }
    ScrollWidget scroll = new ScrollWidget(rows);
    scroll.addId("lager-scroll");
    root.addFlexibleContent(scroll);
  }

  // ----- Schematics -----

  private void buildSchematicView(FlexibleContentWidget root) {
    this.list = null;
    java.nio.file.Path selected = selectedSchematic == null ? null
        : java.nio.file.Paths.get(selectedSchematic);
    if (selected != null && !java.nio.file.Files.isRegularFile(selected)) {
      selected = null;
      selectedSchematic = null;
    }
    if (selected != null) {
      this.buildSchematicDetail(root, selected);
      return;
    }
    List<java.nio.file.Path> files = SchematicLibrary.list();
    String query = this.searchQuery == null ? "" : this.searchQuery.trim()
        .toLowerCase(java.util.Locale.ROOT);
    if (!query.isEmpty()) {
      files.removeIf(file -> !file.getFileName().toString().toLowerCase(java.util.Locale.ROOT)
          .contains(query));
    }

    FlexibleContentWidget form = new FlexibleContentWidget();
    form.orientation().set(FlexibleContentOrientation.VERTICAL);
    form.addId("lager-form");
    ComponentWidget title = ComponentWidget.component(Component.translatable(
        "lagermod.schematics.title"));
    title.addId("lager-form-title");
    form.addContent(title);
    ButtonWidget add = ButtonWidget.component(Component.translatable(
        "lagermod.btn.schematic_add"), this::pickSchematic);
    add.addId("lager-btn-add");
    ButtonWidget open = ButtonWidget.component(Component.translatable(
        "lagermod.btn.schematic_folder"), this::openSchematicFolder);
    open.addId("lager-btn-position");
    ButtonWidget refresh = ButtonWidget.component(Component.translatable(
        "lagermod.btn.schematic_refresh"), () -> {
          this.feedback = null;
          this.reload();
        });
    refresh.addId("lager-btn-position");
    form.addContent(this.row("lager-form-row", add, open, refresh));
    form.addContent(this.hint("lagermod.schematics.hint"));
    root.addContent(form);
    this.addFeedback(root);

    HorizontalListWidget bar = new HorizontalListWidget();
    bar.addId("lager-list-bar");
    ComponentWidget barTitle = ComponentWidget.component(Component.translatable(
        "lagermod.schematics.list", Component.text(files.size())));
    barTitle.addId("lager-list-bar-title");
    bar.addEntry(barTitle);
    root.addContent(bar);

    boolean images = this.addon.configuration().schematicImages().get();
    VerticalListWidget<Widget> rows = new VerticalListWidget<>();
    rows.addId("lager-list");
    if (files.isEmpty()) {
      DivWidget emptyPanel = new DivWidget();
      emptyPanel.addId("lager-empty-panel");
      ComponentWidget empty = ComponentWidget.component(Component.translatable(
          "lagermod.empty.schematics"));
      empty.addId("lager-empty");
      emptyPanel.addChild(empty);
      rows.addChild(emptyPanel);
    }
    Map<String, Integer> sameName = new java.util.HashMap<>();
    for (java.nio.file.Path file : files) {
      sameName.merge(SchematicLibrary.displayName(file).toLowerCase(java.util.Locale.ROOT), 1,
          Integer::sum);
    }
    for (java.nio.file.Path file : files) {
      DivWidget row = new DivWidget();
      row.addId("lager-schem-row");
      if (images) {
        net.labymod.api.client.gui.icon.Icon icon = SchematicImages.icon(
            SchematicLibrary.imageFor(file));
        if (icon != null) {
          net.labymod.api.client.gui.screen.widget.widgets.renderer.IconWidget thumb =
              new net.labymod.api.client.gui.screen.widget.widgets.renderer.IconWidget(icon);
          thumb.setCleanupOnDispose(false);
          thumb.addId("lager-schem-thumb");
          row.addChild(thumb);
        } else {
          boolean making = this.addon.configuration().schematicAutoImage().get()
              && SchematicImages.generate(file, this.addon.logger(),
              this::reloadSchematics);
          ComponentWidget none = ComponentWidget.component(Component.translatable(making
              ? "lagermod.schematics.making_image" : "lagermod.schematics.no_image"));
          none.addId("lager-schem-thumb-empty");
          row.addChild(none);
        }
      }
      String shown = SchematicLibrary.displayName(file);
      if (sameName.getOrDefault(shown.toLowerCase(java.util.Locale.ROOT), 0) > 1) {
        // Gleicher Name, andere Endung: Endung dazuschreiben
        shown += " (" + file.getFileName().toString().substring(
            SchematicLibrary.baseName(file).length()) + ")";
      }
      Component labelText = Component.text(shown);
      if (images && this.addon.configuration().schematicImageTag().get()) {
        SchematicLibrary.ImageSource source = SchematicLibrary.imageSource(file);
        if (source != null) {
          labelText = Component.empty().append(labelText).append(Component.text("  "))
              .append(Component.translatable("lagermod.schematics.source."
                  + source.name().toLowerCase(java.util.Locale.ROOT)).color(net.labymod.api.client.component.format.TextColor.color(
                  source == SchematicLibrary.ImageSource.PRO_SCHEMATIC_TOOL ? 0x22D3EE
                      : source == SchematicLibrary.ImageSource.LAGERMOD ? 0xC084FC : 0xB4B4C4)));
        }
      }
      ComponentWidget label = ComponentWidget.component(labelText);
      label.addId("lager-schem-label");
      ComponentWidget info = ComponentWidget.component(Component.text(this.schematicInfo(file)));
      info.addId("lager-schem-info");
      row.addChild(label);
      row.addChild(info);
      ButtonWidget save = ButtonWidget.component(Component.translatable(
          "lagermod.btn.schematic_save"), () -> this.exportSchematic(file));
      save.addId("lager-schem-save");
      row.addChild(save);
      row.setPressable(() -> {
        selectedSchematic = file.toAbsolutePath().toString();
        this.feedback = null;
        this.reload();
      });
      rows.addChild(row);
    }
    ScrollWidget scroll = new ScrollWidget(rows);
    scroll.addId("lager-scroll");
    root.addFlexibleContent(scroll);
  }

  /** Ein neues Schematic-Bild ist fertig: Reiter neu aufbauen, wenn er noch offen ist. */
  private void reloadSchematics() {
    if (this.tab == Tab.SCHEMATICS) {
      this.reload();
    }
  }

  private void buildSchematicDetail(FlexibleContentWidget root, java.nio.file.Path file) {
    Map<String, Integer> counts;
    String error = null;
    try {
      counts = SchematicLibrary.counts(file);
    } catch (Exception e) {
      counts = Map.of();
      error = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
    }
    Map<String, Integer> materials = counts;
    long total = 0;
    for (int amount : counts.values()) {
      total += amount;
    }

    HorizontalListWidget top = new HorizontalListWidget();
    top.addId("lager-schem-top");
    if (this.addon.configuration().schematicImages().get()) {
      net.labymod.api.client.gui.icon.Icon icon = SchematicImages.icon(
          SchematicLibrary.imageFor(file));
      if (icon != null) {
        net.labymod.api.client.gui.screen.widget.widgets.renderer.IconWidget picture =
            new net.labymod.api.client.gui.screen.widget.widgets.renderer.IconWidget(icon);
        picture.setCleanupOnDispose(false);
        picture.addId("lager-schem-image");
        top.addEntry(picture);
      } else if (this.addon.configuration().schematicAutoImage().get()
          && SchematicImages.generate(file, this.addon.logger(),
              this::reloadSchematics)) {
        ComponentWidget making = ComponentWidget.component(Component.translatable(
            "lagermod.schematics.making_image"));
        making.addId("lager-schem-thumb-empty");
        top.addEntry(making);
      }
    }
    FlexibleContentWidget side = new FlexibleContentWidget();
    side.orientation().set(FlexibleContentOrientation.VERTICAL);
    side.addId("lager-form");
    ComponentWidget title = ComponentWidget.component(Component.text(
        SchematicLibrary.displayName(file)));
    title.addId("lager-form-title");
    side.addContent(title);
    side.addContent(this.hintText(this.schematicInfo(file)));
    side.addContent(this.hintText(error != null
        ? I18n.translate("lagermod.schematics.read_error", error)
        : I18n.translate("lagermod.schematics.total", StackFormat.number((int) Math.min(Integer.MAX_VALUE, total)),
            StackFormat.number(counts.size()))));

    ButtonWidget toProject = ButtonWidget.component(Component.translatable(
        "lagermod.btn.schematic_project"), () -> {
          if (materials.isEmpty()) {
            this.say(Component.translatable("lagermod.schematics.nothing"), true);
            this.reload();
            return;
          }
          Map<String, String> labels = new LinkedHashMap<>();
          for (String id : materials.keySet()) {
            labels.put(id, this.itemLabel(id));
          }
          Project project = this.lager().createProjectFromItems(
              SchematicLibrary.displayName(file), materials, labels);
          selectedProjectId = project.getId();
          noProjectSelected = false;
          this.say(Component.translatable("lagermod.schematics.project_created",
              Component.text(project.getName())), false);
          this.tab = Tab.PROJECTS;
          this.reload();
        });
    toProject.addId("lager-btn-add");
    ButtonWidget image = ButtonWidget.component(Component.translatable(
        "lagermod.btn.schematic_image"), () -> this.pickSchematicImage(file));
    image.addId("lager-btn-position");
    ButtonWidget open = ButtonWidget.component(Component.translatable(
        "lagermod.btn.schematic_folder"), this::openSchematicFolder);
    open.addId("lager-btn-position");
    ButtonWidget back = ButtonWidget.component(Component.translatable("lagermod.btn.back"),
        () -> {
          selectedSchematic = null;
          this.feedback = null;
          this.reload();
        });
    back.addId("lager-btn-position");
    if (this.addon.configuration().projects().get()) {
      side.addContent(this.row("lager-form-row", toProject));
    }
    ButtonWidget save = ButtonWidget.component(Component.translatable(
        "lagermod.btn.schematic_save"), () -> this.exportSchematic(file));
    save.addId("lager-btn-position");
    side.addContent(this.row("lager-form-row", save, image, open, back));
    top.addEntry(side);
    root.addContent(top);
    this.addFeedback(root);

    HorizontalListWidget bar = new HorizontalListWidget();
    bar.addId("lager-list-bar");
    ComponentWidget barTitle = ComponentWidget.component(Component.translatable(
        "lagermod.schematics.materials"));
    barTitle.addId("lager-list-bar-title");
    bar.addEntry(barTitle);
    root.addContent(bar);

    Map<String, Long> stock = new java.util.HashMap<>();
    for (ItemSummary summary : this.lager().summaries("")) {
      stock.merge(summary.key(), (long) summary.total(), Long::sum);
    }
    VerticalListWidget<Widget> rows = new VerticalListWidget<>();
    rows.addId("lager-list");
    for (Map.Entry<String, Integer> entry : counts.entrySet()) {
      long have = stock.getOrDefault(entry.getKey(), 0L);
      long missing = Math.max(0, entry.getValue() - have);
      DivWidget row = new DivWidget();
      row.addId("lager-place");
      ItemStackWidget icon = new ItemStackWidget(ItemNames.resolve(entry.getKey()));
      icon.addId("lager-place-icon");
      ComponentWidget label = ComponentWidget.text(this.itemLabel(entry.getKey()));
      label.addId("lager-place-label");
      String text = I18n.translate("lagermod.schematics.row",
          StackFormat.number(entry.getValue()),
          StackFormat.number((int) Math.min(Integer.MAX_VALUE, have)))
          + (missing > 0 ? "   -" + StackFormat.number((int) Math.min(Integer.MAX_VALUE, missing)) : "   ✔");
      ComponentWidget amount = ComponentWidget.text(text);
      amount.addId(missing > 0 ? "lager-place-amount-down" : "lager-place-amount-up");
      row.addChild(icon);
      row.addChild(label);
      row.addChild(amount);
      rows.addChild(row);
    }
    ScrollWidget scroll = new ScrollWidget(rows);
    scroll.addId("lager-scroll");
    root.addFlexibleContent(scroll);
  }

  private String schematicInfo(java.nio.file.Path file) {
    long size = SchematicLibrary.size(file);
    String sizeText = size >= 1024 * 1024
        ? String.format(java.util.Locale.GERMANY, "%.1f MB", size / (1024.0 * 1024.0))
        : Math.max(1, size / 1024) + " KB";
    String date = new java.text.SimpleDateFormat("dd.MM.yyyy").format(
        new java.util.Date(SchematicLibrary.modified(file)));
    return file.getFileName() + " · " + sizeText + " · " + date;
  }

  private ComponentWidget hintText(String text) {
    ComponentWidget hint = ComponentWidget.component(Component.text(text));
    hint.addId("lager-chip-label");
    return hint;
  }

  private String itemLabel(String id) {
    try {
      String name = ItemNames.readableName(ItemNames.resolve(id));
      if (name != null && !name.isBlank()) {
        return name;
      }
    } catch (RuntimeException ignored) {
      // Name unbekannt
    }
    return id.substring(id.indexOf(':') + 1).replace('_', ' ');
  }

  private void exportSchematic(java.nio.file.Path file) {
    try {
      java.nio.file.Path saved = SchematicLibrary.export(file);
      this.say(Component.translatable("lagermod.schematics.saved",
          Component.text(saved.toString())), false);
    } catch (Exception e) {
      this.say(Component.translatable("lagermod.schematics.save_error"), true);
    }
    this.reload();
  }

  private void openSchematicFolder() {
    try {
      SchematicLibrary.openFolder();
      this.say(Component.translatable("lagermod.schematics.folder_opened",
          Component.text(SchematicLibrary.folder().toString())), false);
    } catch (Exception e) {
      this.say(Component.translatable("lagermod.schematics.folder_error",
          Component.text(SchematicLibrary.folder().toString())), true);
    }
    this.reload();
  }

  /** Datei-Auswahl von LabyMod; die Antwort kommt evtl. auf einem anderen Thread. */
  private void pickFile(String titleKey, String[] patterns, String descriptionKey,
      java.util.function.Consumer<java.nio.file.Path> picked) {
    try {
      net.labymod.api.Laby.references().fileDialogs().open(I18n.translate(titleKey),
          SchematicLibrary.folder(), I18n.translate(descriptionKey), patterns, false, paths -> {
            if (paths == null || paths.length == 0 || paths[0] == null) {
              return;
            }
            this.addon.labyAPI().minecraft().executeOnRenderThread(() -> {
              picked.accept(paths[0]);
              this.reload();
            });
          });
    } catch (Exception | LinkageError e) {
      this.say(Component.translatable("lagermod.schematics.dialog_error"), true);
      this.reload();
    }
  }

  private void pickSchematic() {
    this.pickFile("lagermod.schematics.pick_title", new String[] {"*.litematic", "*.schematic", "*.schem", "*.nbt"},
        "lagermod.schematics.pick_description", path -> {
          try {
            java.nio.file.Path copied = SchematicLibrary.importSchematic(path);
            selectedSchematic = copied.toAbsolutePath().toString();
            this.say(Component.translatable("lagermod.schematics.added",
                Component.text(copied.getFileName().toString())), false);
          } catch (Exception e) {
            this.say(Component.translatable("lagermod.schematics.wrong_file"), true);
          }
        });
  }

  private void pickSchematicImage(java.nio.file.Path file) {
    this.pickFile("lagermod.schematics.image_title", new String[] {"*.png", "*.jpg", "*.jpeg"},
        "lagermod.schematics.image_description", path -> {
          try {
            SchematicLibrary.setImage(file, path);
            this.say(Component.translatable("lagermod.schematics.image_set"), false);
          } catch (Exception e) {
            this.say(Component.translatable("lagermod.schematics.wrong_image"), true);
          }
        });
  }

  // ----- Werkzeuge -----

  /** Eine Zeile mit Beschriftung und Knöpfen zum Auswählen. */
  private void addPickRow(FlexibleContentWidget form, String labelKey, List<String> values,
      String current, java.util.function.Consumer<String> pick) {
    HorizontalListWidget row = new HorizontalListWidget();
    row.addId("lager-chip-row");
    row.addEntry(this.hint(labelKey));
    for (String value : values) {
      boolean active = value.equalsIgnoreCase(current);
      ButtonWidget chip = ButtonWidget.component(mark(Component.text(value), active), () -> {
        this.keepForm();
        // Art bleibt gewählt; Material und Ort lassen sich mit zweitem Klick abwählen
        pick.accept(active && !"lagermod.tools.type".equals(labelKey) ? "" : value);
        this.reload();
      });
      chip.addId(active ? "lager-chip-active" : "lager-chip");
      chip.addId(widthId(value, 6.0F, 24));
      row.addEntry(chip);
    }
    form.addContent(row);
  }

  private void buildToolView(FlexibleContentWidget root) {
    this.list = null;
    Tool selected = this.selectedToolId == null ? null
        : this.lager().findTool(this.selectedToolId);
    if (selected == null) {
      this.selectedToolId = null;
    }

    FlexibleContentWidget form = new FlexibleContentWidget();
    form.orientation().set(FlexibleContentOrientation.VERTICAL);
    form.addId("lager-form");
    ComponentWidget title = ComponentWidget.component(Component.translatable(
        selected == null ? "lagermod.tools.title" : "lagermod.tools.title_edit"));
    title.addId("lager-form-title");
    form.addContent(title);

    this.addPickRow(form, "lagermod.tools.type", LagerService.TOOL_TYPES, this.keptToolType,
        value -> this.keptToolType = value);
    this.addPickRow(form, "lagermod.tools.material", LagerService.TOOL_MATERIALS,
        this.keptToolMaterial, value -> this.keptToolMaterial = value);

    this.toolNameInput = this.field("lagermod.placeholder.tool_name", "lager-field",
        this.keptToolName);
    this.amountInput = this.field("lagermod.placeholder.amount", "lager-field-amount",
        this.keptAmount);
    form.addContent(this.row("lager-form-row", this.column(this.toolNameInput),
        this.column(this.amountInput)));
    this.toolEnchantInput = this.field("lagermod.placeholder.enchantments", "lager-field",
        this.keptToolEnchant);
    form.addContent(this.row("lager-form-row", this.column(this.toolEnchantInput)));

    List<String> places = new ArrayList<>();
    places.add("Inventar");
    places.add("Endertruhe");
    int chestCount = 0;
    for (StorageChest chest : this.lager().chests("")) {
      if (chestCount++ >= 9) {
        continue;
      }
      places.add("Kiste " + chest.getRow() + " " + chest.getNumber());
    }
    if (!this.keptToolPlace.isEmpty()
        && places.stream().noneMatch(place -> place.equalsIgnoreCase(this.keptToolPlace))) {
      places.add(this.keptToolPlace);
    }
    this.addPickRow(form, "lagermod.tools.place", places, this.keptToolPlace,
        value -> this.keptToolPlace = value);

    ButtonWidget save = ButtonWidget.component(Component.translatable(
        selected == null ? "lagermod.btn.tool_add" : "lagermod.btn.tool_save"), () -> {
          this.keepForm();
          int amount = this.keptAmount.isBlank() ? 1 : StackFormat.parse(this.keptAmount);
          if (this.keptToolType.isBlank()) {
            this.say(Component.translatable("lagermod.feedback.tool_type_missing"), true);
          } else if (amount <= 0) {
            this.say(Component.translatable("lagermod.feedback.invalid_amount"), true);
          } else {
            Tool saved = this.lager().saveTool(selected, this.keptToolType,
                this.keptToolMaterial, this.keptToolName, this.keptToolEnchant,
                this.keptToolPlace, amount);
            this.say(Component.translatable("lagermod.feedback.tool_saved",
                Component.text(saved.displayName())), false);
            this.selectedToolId = null;
            this.keptToolName = "";
            this.keptToolEnchant = "";
            this.keptAmount = "";
          }
          this.reload();
        });
    save.addId("lager-btn-add");
    ButtonWidget delete = ButtonWidget.component(Component.translatable(
        selected == null ? "lagermod.btn.tool_delete" : "lagermod.btn.tool_delete_selected"),
        () -> {
          this.keepForm();
          if (selected == null) {
            this.say(Component.translatable("lagermod.feedback.tool_pick_first"), true);
          } else {
            this.lager().deleteTool(selected);
            this.say(Component.translatable("lagermod.feedback.tool_deleted",
                Component.text(selected.displayName())), false);
            this.selectedToolId = null;
            this.keptToolName = "";
            this.keptToolEnchant = "";
            this.keptAmount = "";
          }
          this.reload();
        });
    delete.addId("lager-btn-remove");
    form.addContent(this.row("lager-form-row", save, delete));
    root.addContent(form);
    this.addFeedback(root);

    // Liste mit Filter nach Art
    List<Tool> all = this.lager().tools(null);
    HorizontalListWidget bar = new HorizontalListWidget();
    bar.addId("lager-list-bar");
    ComponentWidget barTitle = ComponentWidget.component(Component.translatable(
        "lagermod.tools.list", Component.text(all.size())));
    barTitle.addId("lager-list-bar-title");
    bar.addEntry(barTitle);
    HorizontalListWidget controls = new HorizontalListWidget();
    controls.addId("lager-list-bar-controls");
    java.util.LinkedHashSet<String> usedTypes = new java.util.LinkedHashSet<>();
    for (Tool tool : all) {
      usedTypes.add(tool.getType());
    }
    if (toolFilter != null && !usedTypes.contains(toolFilter)) {
      toolFilter = null;
    }
    if (usedTypes.size() > 1) {
      List<String> filters = new ArrayList<>();
      filters.add(null);
      filters.addAll(usedTypes);
      for (String type : filters) {
        String text = type == null
            ? net.labymod.api.util.I18n.translate("lagermod.category.all") : type;
        boolean active = java.util.Objects.equals(type, toolFilter);
        ButtonWidget chip = ButtonWidget.component(mark(Component.text(text), active), () -> {
          this.keepForm();
          toolFilter = type;
          this.reload();
        });
        chip.addId(active ? "lager-chip-active" : "lager-chip");
        chip.addId(widthId(text, 6.0F, 24));
        controls.addEntry(chip);
      }
    }
    bar.addEntry(controls);
    root.addContent(bar);

    VerticalListWidget<Widget> tools = new VerticalListWidget<>();
    tools.addId("lager-list");
    List<Tool> shown = this.lager().tools(toolFilter);
    if (shown.isEmpty()) {
      DivWidget emptyPanel = new DivWidget();
      emptyPanel.addId("lager-empty-panel");
      ComponentWidget empty = ComponentWidget.component(Component.translatable(
          "lagermod.empty.tools"));
      empty.addId("lager-empty");
      emptyPanel.addChild(empty);
      tools.addChild(emptyPanel);
    }
    for (Tool tool : shown) {
      tools.addChild(this.toolRow(tool));
    }
    ScrollWidget scroll = new ScrollWidget(tools);
    scroll.addId("lager-scroll");
    root.addFlexibleContent(scroll);
  }

  private DivWidget toolRow(Tool tool) {
    boolean selected = tool.getId().equals(this.selectedToolId);
    DivWidget row = new DivWidget();
    row.addId(selected ? "lager-low-row-selected" : "lager-low-row");
    ItemStackWidget icon = new ItemStackWidget(ItemNames.resolve(toolItemId(tool)));
    icon.addId("lager-card-icon");
    ComponentWidget name = ComponentWidget.text(tool.displayName());
    name.addId("lager-card-name");
    String detail = tool.getEnchantments().isEmpty()
        ? net.labymod.api.util.I18n.translate("lagermod.tools.no_enchant")
        : tool.getEnchantments();
    if (!tool.getPlace().isEmpty()) {
      detail += "  ·  " + tool.getPlace();
    }
    ComponentWidget detailWidget = ComponentWidget.text(detail);
    detailWidget.addId("lager-card-detail");
    ComponentWidget amount = ComponentWidget.text(tool.getAmount() + "×");
    amount.addId("lager-card-amount-ok");
    row.addChild(icon);
    row.addChild(name);
    row.addChild(detailWidget);
    row.addChild(amount);
    row.setPressable(() -> {
      this.keepForm();
      if (selected) {
        this.selectedToolId = null;
        this.keptToolName = "";
        this.keptToolEnchant = "";
        this.keptAmount = "";
      } else {
        // Zum Ändern oder Entfernen: alles oben in die Felder
        this.selectedToolId = tool.getId();
        this.keptToolType = tool.getType();
        this.keptToolMaterial = tool.getMaterial();
        this.keptToolName = tool.getName();
        this.keptToolEnchant = tool.getEnchantments();
        this.keptToolPlace = tool.getPlace();
        this.keptAmount = String.valueOf(tool.getAmount());
      }
      this.reload();
    });
    return row;
  }

  /** Minecraft-ID fürs Bild, z. B. minecraft:diamond_pickaxe. */
  private static String toolItemId(Tool tool) {
    String type = switch (tool.getType()) {
      case "Spitzhacke" -> "pickaxe";
      case "Axt" -> "axe";
      case "Schaufel" -> "shovel";
      case "Schwert" -> "sword";
      case "Hacke" -> "hoe";
      case "Angel" -> "fishing_rod";
      case "Bogen" -> "bow";
      case "Schere" -> "shears";
      default -> null;
    };
    if (type == null) {
      return "minecraft:iron_pickaxe";
    }
    if (type.equals("fishing_rod") || type.equals("bow") || type.equals("shears")) {
      return "minecraft:" + type;
    }
    String material = switch (tool.getMaterial()) {
      case "Holz" -> "wooden";
      case "Stein" -> "stone";
      case "Kupfer" -> "copper";
      case "Gold" -> "golden";
      case "Diamant" -> "diamond";
      case "Netherit" -> "netherite";
      default -> "iron";
    };
    return "minecraft:" + material + "_" + type;
  }

  // ----- Bauprojekte -----

  private Project selectedProject() {
    List<Project> projects = this.lager().projects();
    Project project = selectedProjectId == null ? null
        : this.lager().activeStorage().findProject(selectedProjectId);
    if (project == null && !projects.isEmpty() && !noProjectSelected) {
      project = projects.get(0);
    }
    selectedProjectId = project == null ? null : project.getId();
    return project;
  }

  private void buildProjectView(FlexibleContentWidget root) {
    this.list = null;
    Project project = this.selectedProject();

    FlexibleContentWidget form = new FlexibleContentWidget();
    form.orientation().set(FlexibleContentOrientation.VERTICAL);
    form.addId("lager-form");
    ComponentWidget title = ComponentWidget.component(Component.translatable(
        "lagermod.project.title"));
    title.addId("lager-form-title");
    form.addContent(title);

    // Projekt anlegen oder umbenennen
    this.projectNameInput = this.field("lagermod.placeholder.project_name", "lager-field",
        this.keptProjectName);
    ButtonWidget create = ButtonWidget.component(Component.translatable(
        "lagermod.btn.new_project"), () -> {
          this.keepForm();
          if (this.keptProjectName.isBlank()) {
            this.say(Component.translatable("lagermod.feedback.name_missing"), true);
          } else {
            Project created = this.lager().createProject(this.keptProjectName);
            selectedProjectId = created.getId();
            noProjectSelected = false;
            this.selectedEntryKey = null;
            this.keptProjectName = "";
            this.say(Component.translatable("lagermod.feedback.project_created",
                Component.text(created.getName())), false);
          }
          this.reload();
        });
    create.addId("lager-btn-add");
    if (project != null) {
      ButtonWidget rename = ButtonWidget.component(Component.translatable("lagermod.btn.rename"),
          () -> {
            this.keepForm();
            if (this.keptProjectName.isBlank()) {
              this.say(Component.translatable("lagermod.feedback.name_missing"), true);
            } else {
              this.lager().renameProject(project, this.keptProjectName);
              this.keptProjectName = "";
              this.say(Component.translatable("lagermod.feedback.renamed"), false);
            }
            this.reload();
          });
      rename.addId("lager-btn-small");
      form.addContent(this.row("lager-form-row", this.column(this.projectNameInput), create,
          rename));
    } else {
      form.addContent(this.row("lager-form-row", this.column(this.projectNameInput), create));
    }

    if (project != null) {
      // Item mit Anzahl eintragen
      this.itemInput = this.field("lagermod.placeholder.item", "lager-field", this.keptItem);
      this.amountInput = this.field("lagermod.placeholder.project_amount", "lager-field-amount",
          this.keptAmount);
      ButtonWidget add = ButtonWidget.component(Component.translatable(
          "lagermod.btn.project_add"), () -> {
            this.keepForm();
            int amount = StackFormat.parse(this.keptAmount);
            if (this.keptItem.isBlank()) {
              this.say(Component.translatable("lagermod.feedback.invalid_name"), true);
            } else if (amount <= 0) {
              this.say(Component.translatable("lagermod.feedback.invalid_amount"), true);
            } else if (this.lager().setProjectEntry(project, this.keptItem, amount)) {
              this.say(Component.translatable("lagermod.feedback.project_entry",
                  Component.text(StackFormat.number(amount)),
                  Component.text(capitalize(this.keptItem))), false);
              this.keptItem = "";
              this.keptAmount = "";
              this.selectedEntryKey = null;
            }
            this.reload();
          });
      add.addId("lager-btn-small");
      form.addContent(this.row("lager-form-row", this.column(this.itemInput),
          this.column(this.amountInput), add));

      ButtonWidget copy = ButtonWidget.component(Component.translatable(
          "lagermod.btn.project_copy"), () -> {
            this.keepForm();
            String text = this.lager().projectMissingText(project);
            if (text == null) {
              this.say(Component.translatable("lagermod.feedback.project_complete"), false);
            } else {
              this.addon.labyAPI().minecraft().setClipboard(text);
              this.say(Component.translatable("lagermod.feedback.missing_copied"), false);
            }
            this.reload();
          });
      copy.addId("lager-btn-small");
      String token = "project:" + project.getId();
      ButtonWidget delete = ButtonWidget.component(Component.translatable(
          token.equals(this.confirmToken) ? "lagermod.btn.confirm"
              : "lagermod.btn.delete_project"), () -> {
            this.keepForm();
            if (!token.equals(this.confirmToken)) {
              this.confirmToken = token;
            } else {
              this.confirmToken = null;
              String deletedName = project.getName();
              this.lager().deleteProject(project);
              selectedProjectId = null;
              noProjectSelected = true;
              this.selectedEntryKey = null;
              this.say(Component.translatable("lagermod.feedback.project_deleted",
                  Component.text(deletedName)), false);
            }
            this.reload();
          });
      delete.addId("lager-btn-danger");
      Project.Entry selectedEntry = this.selectedEntryKey == null ? null
          : project.findEntry(this.selectedEntryKey);
      if (selectedEntry != null) {
        ButtonWidget removeEntry = ButtonWidget.component(Component.translatable(
            "lagermod.btn.project_remove"), () -> {
              this.keepForm();
              this.lager().removeProjectEntry(project, selectedEntry);
              this.selectedEntryKey = null;
              this.reload();
            });
        removeEntry.addId("lager-btn-small");
        form.addContent(this.row("lager-form-row", copy, removeEntry, delete));
      } else {
        form.addContent(this.row("lager-form-row", copy, delete));
      }
    }
    root.addContent(form);
    this.addFeedback(root);

    // Projekte als Chips zum Umschalten
    HorizontalListWidget bar = new HorizontalListWidget();
    bar.addId("lager-list-bar");
    ComponentWidget barTitle = ComponentWidget.component(project == null
        ? Component.translatable("lagermod.section.projects")
        : this.projectProgress(project));
    barTitle.addId("lager-list-bar-title");
    bar.addEntry(barTitle);
    HorizontalListWidget controls = new HorizontalListWidget();
    controls.addId("lager-list-bar-controls");
    int shown = 0;
    for (Project each : this.lager().projects()) {
      if (shown++ >= 6) {
        break;
      }
      ButtonWidget chip = ButtonWidget.component(mark(Component.text(each.getName()),
          project != null && each.getId().equals(project.getId())), () -> {
        this.keepForm();
        selectedProjectId = each.getId();
        noProjectSelected = false;
        this.selectedEntryKey = null;
        this.confirmToken = null;
        this.reload();
      });
      chip.addId(project != null && each.getId().equals(project.getId()) ? "lager-chip-active"
          : "lager-chip");
      chip.addId(widthId(each.getName(), 6.0F, 24));
      controls.addEntry(chip);
    }
    bar.addEntry(controls);
    root.addContent(bar);

    VerticalListWidget<Widget> entries = new VerticalListWidget<>();
    entries.addId("lager-list");
    if (project == null || project.getEntries().isEmpty()) {
      DivWidget emptyPanel = new DivWidget();
      emptyPanel.addId("lager-empty-panel");
      ComponentWidget empty = ComponentWidget.component(Component.translatable(
          project == null ? (this.lager().projects().isEmpty() ? "lagermod.empty.no_projects"
              : "lagermod.empty.pick_project") : "lagermod.empty.project_empty"));
      empty.addId("lager-empty");
      emptyPanel.addChild(empty);
      entries.addChild(emptyPanel);
    } else {
      for (Project.Status status : this.lager().projectStatus(project)) {
        entries.addChild(this.projectRow(status));
      }
    }
    ScrollWidget scroll = new ScrollWidget(entries);
    scroll.addId("lager-scroll");
    root.addFlexibleContent(scroll);
  }

  /** "Haus: 3 von 5 fertig". */
  private Component projectProgress(Project project) {
    List<Project.Status> statuses = this.lager().projectStatus(project);
    int done = 0;
    for (Project.Status status : statuses) {
      if (status.enough()) {
        done++;
      }
    }
    return Component.translatable("lagermod.project.progress", Component.text(project.getName()),
        Component.text(done), Component.text(statuses.size()));
  }

  private DivWidget projectRow(Project.Status status) {
    Project.Entry entry = status.entry();
    boolean selected = entry.getKey().equals(this.selectedEntryKey);
    DivWidget row = new DivWidget();
    row.addId(selected ? "lager-low-row-selected" : "lager-low-row");
    ItemStackWidget icon = new ItemStackWidget(ItemNames.resolve(entry.getKey()));
    icon.addId("lager-card-icon");
    ComponentWidget name = ComponentWidget.text(capitalize(entry.getLabel()));
    name.addId("lager-card-name");
    ComponentWidget detail = ComponentWidget.component(status.enough()
        ? Component.translatable("lagermod.project.detail_ok",
            Component.text(StackFormat.number(entry.getAmount())),
            Component.text(StackFormat.number(status.have())))
        : Component.translatable("lagermod.project.detail",
            Component.text(StackFormat.number(entry.getAmount())),
            Component.text(StackFormat.number(status.have())),
            Component.text(StackFormat.number(status.missing())),
            Component.text(StackFormat.stacks(status.missing()))));
    detail.addId("lager-card-detail");
    ComponentWidget amount = ComponentWidget.text(status.enough() ? "✔ "
        + StackFormat.number(entry.getAmount())
        : StackFormat.number(status.have()) + " / " + StackFormat.number(entry.getAmount()));
    amount.addId(status.enough() ? "lager-card-amount-ok"
        : status.have() > 0 ? "lager-card-amount-warn" : "lager-card-amount-low");
    row.addChild(icon);
    row.addChild(name);
    row.addChild(detail);
    row.addChild(amount);
    row.setPressable(() -> {
      this.keepForm();
      if (selected) {
        this.selectedEntryKey = null;
      } else {
        // Zum Ändern: Name und Anzahl ins Feld, neu eintragen ersetzt die Anzahl
        this.selectedEntryKey = entry.getKey();
        this.keptItem = entry.getLabel();
        this.keptAmount = String.valueOf(entry.getAmount());
      }
      this.reload();
    });
    return row;
  }

  // ----- Lager verwalten, Export, Import -----

  private void buildStorageView(FlexibleContentWidget root) {
    this.list = null;
    FlexibleContentWidget panel = new FlexibleContentWidget();
    panel.orientation().set(FlexibleContentOrientation.VERTICAL);
    panel.addId("lager-form");

    ComponentWidget title = ComponentWidget.component(Component.translatable(
        "lagermod.storage.title"));
    title.addId("lager-form-title");
    panel.addContent(title);

    this.nameInput = this.field("lagermod.placeholder.storage_name", "lager-field",
        this.keptName);
    ButtonWidget create = ButtonWidget.component(Component.translatable("lagermod.btn.new_storage"),
        () -> {
          this.keepForm();
          Storage storage = this.lager().createStorage(this.keptName);
          this.keptName = "";
          this.say(Component.translatable("lagermod.feedback.storage_created",
              Component.text(storage.getName())), false);
          this.reload();
        });
    create.addId("lager-btn-add");
    ButtonWidget rename = ButtonWidget.component(Component.translatable("lagermod.btn.rename"),
        () -> {
          this.keepForm();
          if (this.keptName.isBlank()) {
            this.say(Component.translatable("lagermod.feedback.name_missing"), true);
          } else {
            this.lager().renameStorage(this.keptName);
            this.keptName = "";
            this.say(Component.translatable("lagermod.feedback.renamed"), false);
          }
          this.reload();
        });
    rename.addId("lager-btn-small");
    panel.addContent(this.row("lager-form-row", this.column(this.nameInput), create, rename));

    // Eigener Name für den Server, auf dem man gerade ist (2.18.0)
    String server = this.lager().currentServer();
    ComponentWidget serverLabel = ComponentWidget.component(Component.translatable(
        "lagermod.server.address", "local".equals(server)
            ? Component.translatable("lagermod.gui.singleplayer") : Component.text(server)));
    serverLabel.addId("lager-form-title");
    panel.addContent(serverLabel);
    if (this.keptServerName == null) {
      String saved = this.lager().serverName();
      this.keptServerName = saved == null ? "" : saved;
    }
    this.serverNameInput = this.field("lagermod.placeholder.server_name", "lager-field",
        this.keptServerName);
    ButtonWidget saveServer = ButtonWidget.component(Component.translatable("lagermod.btn.save"),
        () -> {
          this.keepForm();
          if (this.keptServerName.isBlank()) {
            this.say(Component.translatable("lagermod.feedback.name_missing"), true);
          } else {
            this.lager().setServerName(this.keptServerName);
            this.say(Component.translatable("lagermod.feedback.server_named",
                Component.text(this.keptServerName)), false);
          }
          this.reload();
        });
    saveServer.addId("lager-btn-add");
    ButtonWidget resetServer = ButtonWidget.component(
        Component.translatable("lagermod.btn.reset_name"), () -> {
          this.keepForm();
          this.lager().setServerName(null);
          this.keptServerName = "";
          this.say(Component.translatable("lagermod.feedback.server_name_reset"), false);
          this.reload();
        });
    resetServer.addId("lager-btn-small");
    panel.addContent(this.row("lager-form-row", this.column(this.serverNameInput), saveServer,
        resetServer));

    ButtonWidget export = ButtonWidget.component(Component.translatable("lagermod.btn.export"),
        () -> {
          this.keepForm();
          this.addon.labyAPI().minecraft().setClipboard(this.lager().exportActive());
          this.say(Component.translatable("lagermod.feedback.exported"), false);
          this.reload();
        });
    export.addId("lager-btn-small");
    ButtonWidget importButton = ButtonWidget.component(
        Component.translatable("lagermod.btn.import"), () -> {
          this.keepForm();
          String clipboard = this.addon.labyAPI().minecraft().getClipboard();
          Storage imported = clipboard == null ? null : this.lager().importStorage(clipboard);
          this.say(imported == null
              ? Component.translatable("lagermod.feedback.import_failed")
              : Component.translatable("lagermod.feedback.imported",
                  Component.text(imported.getName())), imported == null);
          this.reload();
        });
    importButton.addId("lager-btn-small");
    String token = "storage:" + this.lager().activeStorage().getId();
    ButtonWidget delete = ButtonWidget.component(Component.translatable(
        token.equals(this.confirmToken) ? "lagermod.btn.confirm" : "lagermod.btn.delete_storage"),
        () -> {
          this.keepForm();
          if (!token.equals(this.confirmToken)) {
            this.confirmToken = token;
          } else if (this.lager().deleteActiveStorage()) {
            this.confirmToken = null;
            this.clearSelection();
            this.say(Component.translatable("lagermod.feedback.storage_deleted"), false);
          } else {
            this.confirmToken = null;
            this.say(Component.translatable("lagermod.feedback.last_storage"), true);
          }
          this.reload();
        });
    delete.addId("lager-btn-danger");
    panel.addContent(this.row("lager-form-row", export, importButton, delete));
    if (this.categoryPagesOn()) {
      this.newCategoryInput = this.field("lagermod.placeholder.new_category", "lager-field",
          this.keptNewCategory);
      ButtonWidget addCategory = ButtonWidget.component(Component.translatable(
          "lagermod.btn.add_category"), () -> {
            this.keepForm();
            if (this.lager().addCustomCategory(this.keptNewCategory)) {
              this.say(Component.translatable("lagermod.feedback.category_added",
                  Component.text(this.keptNewCategory.trim())), false);
              this.keptNewCategory = "";
            } else {
              this.say(Component.translatable(this.keptNewCategory.isBlank()
                  ? "lagermod.feedback.name_missing" : "lagermod.feedback.category_exists"), true);
            }
            this.reload();
          });
      addCategory.addId("lager-btn-add");
      panel.addContent(this.row("lager-form-row", this.column(this.newCategoryInput),
          addCategory));
    }
    root.addContent(panel);
    this.addFeedback(root);

    ComponentWidget listTitle = ComponentWidget.component(Component.translatable(
        "lagermod.section.storages"));
    listTitle.addId("lager-section-title");
    root.addContent(listTitle);

    VerticalListWidget<Widget> storages = new VerticalListWidget<>();
    storages.addId("lager-list");
    String activeId = this.lager().activeStorage().getId();
    for (Storage storage : this.lager().storages()) {
      boolean active = storage.getId().equals(activeId);
      DivWidget row = new DivWidget();
      row.addId(active ? "lager-place-selected" : "lager-place");
      int items = 0;
      for (StorageChest chest : storage.getChests()) {
        items += chest.getItems().size();
      }
      ComponentWidget label = ComponentWidget.component(Component.translatable(
          active ? "lagermod.storage.row_active" : "lagermod.storage.row",
          Component.text(storage.getName()), Component.text(storage.getChests().size()),
          Component.text(items)));
      label.addId("lager-storage-label");
      row.addChild(label);
      row.setPressable(() -> {
        this.keepForm();
        this.lager().switchStorage(storage.getId());
        this.clearSelection();
        this.reload();
      });
      storages.addChild(row);
      if (active && this.categoryPagesOn()) {
        for (String category : this.lager().categories()) {
          storages.addChild(this.categoryListRow(category));
        }
      }
    }
    ScrollWidget scroll = new ScrollWidget(storages);
    scroll.addId("lager-scroll");
    root.addFlexibleContent(scroll);
  }

  // ----- Kategorien: Liste im Reiter "Lager" und eigene Seite -----

  private boolean categoryPagesOn() {
    return this.addon.configuration().categories().get()
        && this.addon.configuration().categoryPages().get();
  }

  /** "● Miner · 3 Kisten, 12 Items      öffnen ▶" unter dem aktiven Lager. */
  private DivWidget categoryListRow(String category) {
    DivWidget row = new DivWidget();
    row.addId("lager-cat-row");
    int chests = this.lager().chestsIn(category).size();
    int items = this.lager().summaries("", category).size();
    ComponentWidget label = ComponentWidget.component(Component.text("     ")
        .append(this.categoryDotLabel(category))
        .append(Component.translatable(chests == 1 ? "lagermod.category.count_one"
            : "lagermod.category.count", Component.text(chests), Component.text(items))));
    label.addId("lager-storage-label");
    ComponentWidget open = ComponentWidget.component(Component.translatable(
        "lagermod.category.open"));
    open.addId("lager-cat-open");
    row.addChild(label);
    row.addChild(open);
    row.setPressable(() -> {
      this.keepForm();
      openCategory = category;
      this.clearSelection();
      this.keptItem = "";
      this.keptAmount = "";
      this.feedback = null;
      this.reload();
    });
    return row;
  }

  /** Name mit Punkt, farbig wenn Farben an sind und eine Farbe gewählt ist. */
  private Component categoryDotLabel(String category) {
    Integer rgb = this.addon.configuration().categoryColors().get()
        ? this.lager().categoryColor(category) : null;
    if (rgb == null) {
      return Component.text("● " + category);
    }
    return this.categoryLabel(category);
  }

  /** Seite einer Kategorie: einlagern und sehen, was schon drin liegt. */
  private void buildCategoryPage(FlexibleContentWidget root, String category) {
    this.list = null;
    FlexibleContentWidget form = new FlexibleContentWidget();
    form.orientation().set(FlexibleContentOrientation.VERTICAL);
    form.addId("lager-form");

    ButtonWidget back = ButtonWidget.component(Component.translatable("lagermod.btn.back"),
        () -> {
          this.keepForm();
          openCategory = null;
          this.clearSelection();
          this.feedback = null;
          this.reload();
        });
    back.addId("lager-btn-small");
    back.addId(widthId(net.labymod.api.util.I18n.translate("lagermod.btn.back"), 7.0F, 18));
    ComponentWidget title = ComponentWidget.component(Component.translatable(
        "lagermod.category.page_title", this.categoryDotLabel(category)));
    title.addId("lager-form-title");
    form.addContent(this.row("lager-chip-row", back, title));

    // 1. Item anklicken oder eintippen
    List<String> suggestions = this.lager().categoryItemSuggestions(category);
    if (!suggestions.isEmpty()) {
      form.addContent(this.hint("lagermod.category.pick_item"));
      HorizontalListWidget items = null;
      int inRow = 0;
      for (String name : suggestions) {
        // Höchstens 5 pro Zeile, damit lange Namen nicht aus dem Fenster laufen
        if (items == null || inRow++ >= 5) {
          items = new HorizontalListWidget();
          items.addId("lager-chip-row");
          form.addContent(items);
          inRow = 1;
        }
        boolean active = name.equalsIgnoreCase(this.keptItem);
        ButtonWidget chip = ButtonWidget.component(mark(Component.text(name), active), () -> {
          this.keepForm();
          this.keptItem = name;
          this.reload();
        });
        chip.addId(active ? "lager-chip-active" : "lager-chip");
        chip.addId(widthId(name, 6.0F, 24));
        items.addEntry(chip);
      }
    }
    this.itemInput = this.field("lagermod.placeholder.item", "lager-field", this.keptItem);
    this.amountInput = this.field("lagermod.placeholder.amount", "lager-field-amount",
        this.keptAmount);
    form.addContent(this.row("lager-form-row", this.column(this.itemInput),
        this.column(this.amountInput)));

    // 2. Kiste anklicken oder neue eintragen
    List<StorageChest> chests = this.lager().chestsIn(category);
    if (!chests.isEmpty()) {
      form.addContent(this.hint("lagermod.category.pick_chest"));
      HorizontalListWidget chestRow = null;
      int shown = 0;
      for (StorageChest chest : chests) {
        if (shown >= 12) {
          break;
        }
        if (shown++ % 6 == 0) {
          chestRow = new HorizontalListWidget();
          chestRow.addId("lager-chip-row");
          form.addContent(chestRow);
        }
        boolean active = chest.isAt(this.keptRow, this.keptChest,
            POSITIONS[this.positionIndex]);
        ButtonWidget chip = ButtonWidget.component(mark(locationLabel(chest), active), () -> {
          this.keepForm();
          this.keptRow = chest.getRow();
          this.keptChest = chest.getNumber();
          this.setPositionIndex(chest.getPosition());
          this.reload();
        });
        chip.addId(active ? "lager-chip-active" : "lager-chip");
        chip.addId(widthId(chest.getRow() + " " + chest.getNumber() + " oben", 6.0F, 24));
        chestRow.addEntry(chip);
      }
    }
    this.rowInput = this.field("lagermod.placeholder.row", "lager-field", this.keptRow);
    this.chestInput = this.field("lagermod.placeholder.chest", "lager-field", this.keptChest);
    this.positionButton = ButtonWidget.component(this.positionLabel(), this::cyclePosition);
    this.positionButton.addId("lager-btn-position");
    form.addContent(this.row("lager-form-row", this.column(this.rowInput),
        this.column(this.chestInput), this.column(this.positionButton)));

    // 3. Einlagern
    ButtonWidget store = ButtonWidget.component(Component.translatable("lagermod.btn.store"),
        () -> this.storeInCategory(category, true));
    store.addId("lager-btn-add");
    ButtonWidget takeOut = ButtonWidget.component(Component.translatable(
        "lagermod.btn.take_out"), () -> this.storeInCategory(category, false));
    takeOut.addId("lager-btn-remove");
    form.addContent(this.row("lager-form-row", store, takeOut));

    // Farbe und Notiz
    if (this.addon.configuration().categoryColors().get()) {
      form.addContent(this.buildCategoryColorRow(category));
    }
    form.addContent(this.buildCategoryNoteRow(category));
    if (!this.lager().isJobCategory(category)) {
      String token = "category:" + category.toLowerCase(java.util.Locale.ROOT);
      ButtonWidget delete = ButtonWidget.component(Component.translatable(
          token.equals(this.confirmToken) ? "lagermod.btn.confirm"
              : "lagermod.btn.delete_category"), () -> {
            this.keepForm();
            if (!token.equals(this.confirmToken)) {
              this.confirmToken = token;
            } else {
              this.confirmToken = null;
              this.lager().deleteCategory(category);
              openCategory = null;
              this.say(Component.translatable("lagermod.feedback.category_deleted",
                  Component.text(category)), false);
            }
            this.reload();
          });
      delete.addId("lager-btn-danger");
      form.addContent(this.row("lager-form-row", delete));
    }
    root.addContent(form);
    this.addFeedback(root);

    ComponentWidget listTitle = ComponentWidget.component(Component.translatable(
        "lagermod.category.contents", Component.text(category)));
    listTitle.addId("lager-section-title");
    root.addContent(listTitle);

    VerticalListWidget<Widget> contents = new VerticalListWidget<>();
    contents.addId("lager-list");
    List<StockRow> rows = this.lager().rows("", category);
    if (rows.isEmpty()) {
      DivWidget emptyPanel = new DivWidget();
      emptyPanel.addId("lager-empty-panel");
      ComponentWidget empty = ComponentWidget.component(Component.translatable(
          "lagermod.empty.category"));
      empty.addId("lager-empty");
      emptyPanel.addChild(empty);
      contents.addChild(emptyPanel);
    }
    for (StockRow place : rows) {
      DivWidget row = new DivWidget();
      row.addId("lager-place");
      ItemStackWidget icon = new ItemStackWidget(iconFor(place.item()));
      icon.addId("lager-place-icon");
      ComponentWidget label = ComponentWidget.component(Component.translatable(
          "lagermod.category.content_row", Component.text(place.item().getLabel()),
          locationLabel(place.chest())));
      label.addId("lager-place-label");
      ComponentWidget amount = ComponentWidget.text(StackFormat.number(place.item().getAmount())
          + "×");
      amount.addId("lager-place-amount");
      row.addChild(icon);
      row.addChild(label);
      row.addChild(amount);
      row.setPressable(() -> {
        // Zum Nachlegen: Item und Kiste in die Felder
        this.keepForm();
        this.keptItem = place.item().getLabel();
        this.keptRow = place.chest().getRow();
        this.keptChest = place.chest().getNumber();
        this.setPositionIndex(place.chest().getPosition());
        this.reload();
      });
      contents.addChild(row);
    }
    ScrollWidget scroll = new ScrollWidget(contents);
    scroll.addId("lager-scroll");
    root.addFlexibleContent(scroll);
  }

  private ComponentWidget hint(String key) {
    ComponentWidget hint = ComponentWidget.component(Component.translatable(key));
    hint.addId("lager-chip-label");
    return hint;
  }

  /** Einlagern auf der Kategorie-Seite: wie "Hinzufügen", die Kiste bekommt die Kategorie. */
  private void storeInCategory(String category, boolean add) {
    this.keepForm();
    ChestPosition position = POSITIONS[this.positionIndex];
    int amount = StackFormat.parse(this.keptAmount);
    if (!add) {
      // Auslagern: wie "Entfernen"
      ChangeResult removed = this.lager().remove(this.keptItem, amount, this.keptRow,
          this.keptChest, position);
      this.say(this.describe(removed, this.keptItem), !removed.success());
      if (removed.success()) {
        this.keptAmount = "";
      }
      this.reload();
      return;
    }
    ChangeResult result = this.lager().add(this.keptItem, amount, this.keptRow, this.keptChest,
        position);
    if (result.success()) {
      StorageChest chest = this.lager().activeStorage().findChest(this.keptRow, this.keptChest,
          position);
      String other = chest == null ? null : chest.getCategory();
      if (chest != null && other == null) {
        this.lager().assignCategory(chest, category);
      }
      Component stored = Component.translatable("lagermod.feedback.stored",
          Component.text(StackFormat.number(result.amount())),
          Component.text(capitalize(this.keptItem)),
          chest == null ? Component.text("") : locationLabel(chest));
      if (other != null && !other.equalsIgnoreCase(category)) {
        // Kiste gehört schon zu einer anderen Kategorie: nicht still umhängen
        stored = Component.empty().append(stored).append(Component.translatable(
            "lagermod.feedback.other_category", Component.text(other)));
      }
      this.say(stored, false);
      this.keptAmount = "";
      this.keptItem = "";
    } else {
      this.say(this.describe(result, this.keptItem), true);
    }
    this.reload();
  }

  // ----- Kisten-Scan -----

  private void buildScanView(FlexibleContentWidget root) {
    ScanSession session = this.scan;
    FlexibleContentWidget form = new FlexibleContentWidget();
    form.orientation().set(FlexibleContentOrientation.VERTICAL);
    form.addId("lager-form");

    ComponentWidget title = ComponentWidget.component(session.ender()
        ? Component.translatable("lagermod.scan.ender")
        : session.known() != null
            ? Component.translatable("lagermod.scan.update", chestLabel(session.known()))
            : Component.translatable("lagermod.scan.new"));
    title.addId("lager-form-title");
    form.addContent(title);
    if (session.ender()) {
      ComponentWidget hint = ComponentWidget.component(Component.translatable(
          "lagermod.scan.ender_hint"));
      hint.addId("lager-hint-info");
      form.addContent(hint);
    } else {
      this.buildScanPlaceFields(form);
    }
    this.finishScanForm(form, root, session);
  }

  private void buildScanPlaceFields(FlexibleContentWidget form) {

    this.rowInput = this.field("lagermod.placeholder.row", "lager-field", this.keptRow);
    this.chestInput = this.field("lagermod.placeholder.chest", "lager-field", this.keptChest);
    this.positionButton = ButtonWidget.component(this.positionLabel(), this::cyclePosition);
    this.positionButton.addId("lager-btn-position");
    this.nameInput = this.field("lagermod.placeholder.chest_name", "lager-field", this.keptName);
    this.categoryInput = this.field("lagermod.placeholder.category_new", "lager-field",
        this.keptCategory);
    form.addContent(this.row("lager-form-row", this.column(this.rowInput),
        this.column(this.chestInput), this.column(this.positionButton)));
    if (this.addon.configuration().categories().get()) {
      form.addContent(this.row("lager-form-row", this.column(this.nameInput)));
      // Kategorie anklicken statt eintippen: Werkzeug, Jobs, dann eigene (max. 7 pro Zeile)
      List<String> all = this.lager().categories();
      for (int start = 0; start < all.size(); start += 7) {
        this.addPickRow(form, start == 0 ? "lagermod.scan.category_pick"
                : "lagermod.scan.category_more",
            all.subList(start, Math.min(all.size(), start + 7)), this.keptCategory,
            value -> this.keptCategory = value);
      }
      form.addContent(this.row("lager-form-row", this.column(this.categoryInput)));
    } else {
      this.categoryInput = null;
      form.addContent(this.row("lager-form-row", this.column(this.nameInput)));
    }
  }

  private void finishScanForm(FlexibleContentWidget form, FlexibleContentWidget root,
      ScanSession session) {
    ButtonWidget save = ButtonWidget.component(Component.translatable("lagermod.btn.save_scan"),
        this::saveScan);
    save.addId("lager-btn-add");
    ButtonWidget cancel = ButtonWidget.component(Component.translatable("lagermod.btn.cancel"),
        this::closeLagerUi);
    cancel.addId("lager-btn-small");
    form.addContent(this.row("lager-form-row", save, cancel));
    root.addContent(form);
    this.addFeedback(root);

    Component contentsTitle = Component.translatable(
        "lagermod.scan.contents", Component.text(session.items().size()),
        Component.text(StackFormat.number(session.totalAmount())));
    if (session.slots() > 0) {
      contentsTitle = Component.empty().append(contentsTitle).append(Component.translatable(
          "lagermod.scan.slots", Component.text(session.slots() - session.usedSlots()),
          Component.text(session.slots())));
    }
    ComponentWidget listTitle = ComponentWidget.component(contentsTitle);
    listTitle.addId("lager-section-title");
    root.addContent(listTitle);

    // Vergleich mit dem gespeicherten Stand dieser Kiste
    Map<String, Integer> before = session.known() == null ? null
        : LagerService.amountsByKey(session.known());
    if (before != null) {
      String changes = this.diffText(session, before, 6);
      ComponentWidget diff = ComponentWidget.component(changes.isEmpty()
          ? Component.translatable("lagermod.scan.no_changes")
          : Component.translatable("lagermod.scan.changes", Component.text(changes)));
      diff.addId(changes.isEmpty() ? "lager-section-title" : "lager-hint-info");
      root.addContent(diff);
    }

    VerticalListWidget<Widget> contents = new VerticalListWidget<>();
    contents.addId("lager-list");
    Map<String, Integer> remaining = before == null ? new LinkedHashMap<>()
        : new LinkedHashMap<>(before);
    for (ScanSession.ScannedStack stack : session.items()) {
      String key = LagerService.scanKey(stack.itemId(), stack.name(), stack.custom());
      Integer old = remaining.remove(key);
      int change = before == null ? 0 : stack.amount() - (old == null ? 0 : old);
      DivWidget row = new DivWidget();
      row.addId("lager-place");
      ItemStackWidget icon = new ItemStackWidget(stack.icon());
      icon.addId("lager-place-icon");
      ComponentWidget label = stack.inShulker() > 0
          ? ComponentWidget.component(Component.translatable("lagermod.scan.in_shulker",
              Component.text(stack.name()), Component.text(StackFormat.number(stack.inShulker()))))
          : ComponentWidget.text(stack.name());
      label.addId("lager-place-label");
      ComponentWidget amount = ComponentWidget.text(StackFormat.number(stack.amount()) + "×  ("
          + StackFormat.stacks(stack.amount()) + ")" + signed(change));
      amount.addId(change > 0 ? "lager-place-amount-up"
          : change < 0 ? "lager-place-amount-down" : "lager-place-amount");
      row.addChild(icon);
      row.addChild(label);
      row.addChild(amount);
      contents.addChild(row);
    }
    // Was vorher in der Kiste lag und jetzt fehlt
    for (Map.Entry<String, Integer> gone : remaining.entrySet()) {
      StoredItem item = this.findItemByKey(session.known(), gone.getKey());
      DivWidget row = new DivWidget();
      row.addId("lager-place");
      ItemStackWidget icon = new ItemStackWidget(item == null
          ? ItemNames.placeholder() : iconFor(item));
      icon.addId("lager-place-icon");
      ComponentWidget label = ComponentWidget.text(item == null ? gone.getKey() : item.getLabel());
      label.addId("lager-place-label");
      ComponentWidget amount = ComponentWidget.text("0×" + signed(-gone.getValue()));
      amount.addId("lager-place-amount-down");
      row.addChild(icon);
      row.addChild(label);
      row.addChild(amount);
      contents.addChild(row);
    }
    if (session.items().isEmpty() && remaining.isEmpty()) {
      DivWidget emptyPanel = new DivWidget();
      emptyPanel.addId("lager-empty-panel");
      ComponentWidget empty = ComponentWidget.component(Component.translatable(
          "lagermod.scan.empty"));
      empty.addId("lager-empty");
      emptyPanel.addChild(empty);
      contents.addChild(emptyPanel);
    }
    ScrollWidget scroll = new ScrollWidget(contents);
    scroll.addId("lager-scroll");
    root.addFlexibleContent(scroll);
  }

  private void saveScan() {
    this.keepForm();
    ScanSession session = this.scan;
    if (!session.ender() && session.known() == null && this.keptRow.isBlank()
        && this.keptChest.isBlank()) {
      this.say(Component.translatable("lagermod.feedback.scan_needs_place"), true);
      this.reload();
      return;
    }
    Map<String, LagerService.ScannedItem> contents = new LinkedHashMap<>();
    for (ScanSession.ScannedStack stack : session.items()) {
      contents.merge(stack.itemId() + "|" + StoredItem.normalizeName(stack.name()),
          new LagerService.ScannedItem(stack.itemId(), stack.name(), stack.amount(), stack.custom()),
          (a, b) -> new LagerService.ScannedItem(a.itemId(), a.name(), a.amount() + b.amount(),
              a.custom()));
    }
    StorageChest chest = session.known();
    String changes = chest == null ? ""
        : this.diffText(session, LagerService.amountsByKey(chest), 4);
    if (session.ender()) {
      // Endertruhe: eigenes Lager, keine Reihe oder Nummer nötig
      chest = this.lager().applyEnderScan(contents, session.slots(), session.usedSlots());
    } else {
      if (chest != null) {
        chest.moveTo(this.keptRow, this.keptChest, POSITIONS[this.positionIndex]);
      }
      chest = this.lager().applyScan(chest, session.location(), this.keptRow, this.keptChest,
          POSITIONS[this.positionIndex], contents, session.slots(), session.usedSlots());
      chest.setBlockType(session.block());
      if (de.amando.lagermod.core.server.CityBuild.enabled()) {
        chest.setCb(de.amando.lagermod.core.server.CityBuild.current());
      }
      this.lager().updateChest(chest, this.keptName, this.keptCategory);
    }

    // Nach dem Speichern die normale Ansicht mit dieser Kiste zeigen
    this.scan = null;
    this.tab = Tab.CHESTS;
    this.clearSelection();
    this.selectedChestId = chest.getId();
    Component saved = Component.translatable("lagermod.feedback.scan_saved", chestLabel(chest),
        Component.text(session.items().size()));
    if (!changes.isEmpty()) {
      saved = Component.empty().append(saved).append(Component.text(" · " + changes));
    }
    this.say(saved, false);
    this.reload();
  }

  /** Kurzer Text wie "Glas −64, Sand +128" mit höchstens so vielen Einträgen. */
  private String diffText(ScanSession session, Map<String, Integer> before, int max) {
    Map<String, Integer> remaining = new LinkedHashMap<>(before);
    List<String> parts = new ArrayList<>();
    int more = 0;
    for (ScanSession.ScannedStack stack : session.items()) {
      Integer old = remaining.remove(LagerService.scanKey(stack.itemId(), stack.name(),
          stack.custom()));
      int change = stack.amount() - (old == null ? 0 : old);
      if (change != 0) {
        if (parts.size() < max) {
          parts.add(stack.name() + signed(change).replace("  ", " "));
        } else {
          more++;
        }
      }
    }
    for (Map.Entry<String, Integer> gone : remaining.entrySet()) {
      if (parts.size() < max) {
        StoredItem item = this.findItemByKey(session.known(), gone.getKey());
        parts.add((item == null ? gone.getKey() : item.getLabel())
            + signed(-gone.getValue()).replace("  ", " "));
      } else {
        more++;
      }
    }
    String text = String.join(", ", parts);
    return more > 0 ? text + " … (+" + more + ")" : text;
  }

  private StoredItem findItemByKey(StorageChest chest, String key) {
    if (chest != null) {
      for (StoredItem item : chest.getItems()) {
        if (item.totalKey().equals(key)) {
          return item;
        }
      }
    }
    return null;
  }

  /** "  +64" oder "  −64", leer bei 0. */
  private static String signed(int change) {
    if (change == 0) {
      return "";
    }
    return (change > 0 ? "  +" : "  −") + StackFormat.number(Math.abs(change));
  }

  /** Ältester Prüfzeitpunkt aller Kisten mit diesem Item. */
  private static long oldestCheck(ItemSummary summary) {
    long oldest = Long.MAX_VALUE;
    for (StockRow place : summary.places()) {
      oldest = Math.min(oldest, place.chest().getLastChecked());
    }
    return oldest;
  }

  // =====================================================================================
  // Aktionen
  // =====================================================================================

  private void applyChange(boolean add) {
    this.keepForm();
    ChestPosition position = POSITIONS[this.positionIndex];
    int amount = StackFormat.parse(this.keptAmount);
    ChangeResult result = add
        ? this.lager().add(this.keptItem, amount, this.keptRow, this.keptChest, position)
        : this.lager().remove(this.keptItem, amount, this.keptRow, this.keptChest, position);
    this.say(this.describe(result, this.keptItem), !result.success());
    if (result.success()) {
      this.keptAmount = "";
    }
    this.reload();
  }

  private Component describe(ChangeResult result, String itemInput) {
    Component item = Component.text(capitalize(itemInput == null ? "" : itemInput.trim()));
    Component amount = Component.text(StackFormat.number(result.amount()));
    StorageChest other = result.chest();
    return switch (result.type()) {
      case ADDED -> Component.translatable("lagermod.feedback.added", amount, item);
      case REMOVED -> Component.translatable("lagermod.feedback.removed", amount, item);
      case INVALID_NAME -> Component.translatable("lagermod.feedback.invalid_name");
      case INVALID_AMOUNT -> Component.translatable("lagermod.feedback.invalid_amount");
      case NOT_ENOUGH -> Component.translatable("lagermod.feedback.not_enough", amount, item);
      case CHEST_NOT_FOUND -> other == null
          ? Component.translatable("lagermod.feedback.chest_not_found")
          : Component.translatable("lagermod.feedback.chest_not_found_hint", item,
              locationLabel(other));
      case ITEM_NOT_IN_CHEST -> other == null
          ? Component.translatable("lagermod.feedback.item_not_in_chest", item)
          : Component.translatable("lagermod.feedback.item_not_in_chest_hint", item,
              locationLabel(other));
    };
  }

  private void say(Component message, boolean error) {
    this.feedback = message;
    this.feedbackIsError = error;
  }

  private void addFeedback(FlexibleContentWidget root) {
    if (this.feedback == null) {
      return;
    }
    ComponentWidget widget = ComponentWidget.component(this.feedback);
    widget.addId(this.feedbackIsError ? "lager-feedback-error" : "lager-feedback-ok");
    root.addContent(widget);
  }

  /** Liest die Eingabefelder, damit ihr Inhalt ein Neuladen übersteht. */
  private void keepForm() {
    this.keptItem = textOf(this.itemInput, this.keptItem);
    this.keptAmount = textOf(this.amountInput, this.keptAmount);
    this.keptRow = textOf(this.rowInput, this.keptRow);
    this.keptChest = textOf(this.chestInput, this.keptChest);
    this.keptName = textOf(this.nameInput, this.keptName);
    this.keptServerName = textOf(this.serverNameInput, this.keptServerName);
    this.keptCategory = textOf(this.categoryInput, this.keptCategory);
    this.keptNote = textOf(this.noteInput, this.keptNote);
    this.keptProjectName = textOf(this.projectNameInput, this.keptProjectName);
    this.keptNewCategory = textOf(this.newCategoryInput, this.keptNewCategory);
    this.keptToolName = textOf(this.toolNameInput, this.keptToolName);
    this.keptToolEnchant = textOf(this.toolEnchantInput, this.keptToolEnchant);
  }

  private static String textOf(TextFieldWidget field, String fallback) {
    return field == null ? fallback : field.getText().trim();
  }

  private void clearSelection() {
    this.selectedKey = null;
    this.selectedChestId = null;
    this.selectedPlaceItem = null;
    this.selectedEntryKey = null;
    this.selectedToolId = null;
    this.confirmToken = null;
  }

  private ItemSummary findSummary(String key) {
    for (ItemSummary summary : this.lager().summaries("")) {
      if (summary.key().equals(key)) {
        return summary;
      }
    }
    return null;
  }

  private boolean isSelectedPlace(StockRow place) {
    return place.chest().getId().equals(this.selectedChestId)
        && place.item().getName().equals(this.selectedPlaceItem);
  }

  private StockRow findSelectedPlace(List<StockRow> places) {
    for (StockRow place : places) {
      if (this.isSelectedPlace(place)) {
        return place;
      }
    }
    return null;
  }

  // =====================================================================================
  // Bausteine
  // =====================================================================================

  /**
   * Feste Breite für einen Knopf aus der Textlänge. "fit-content" misst die Schrift kleiner, als
   * sie gezeichnet wird, deshalb stand sie links über.
   */
  /** Gewählter Knopf: grünes ✔ davor, denn das Design färbt Knöpfe nicht sichtbar um. */
  private static Component mark(Component label, boolean active) {
    if (!active) {
      return label;
    }
    return Component.text("✔ ").color(
        net.labymod.api.client.component.format.TextColor.color(0x22C55E)).append(label);
  }

  private static String widthId(String text, float perChar, int extra) {
    int width = Math.round((text == null ? 0 : text.length()) * perChar) + extra;
    width = Math.max(30, Math.min(200, (width + 9) / 10 * 10));
    return "lager-w" + width;
  }

  private TextFieldWidget field(String placeholderKey, String id, String text) {
    TextFieldWidget field = new TextFieldWidget();
    field.placeholder(Component.translatable(placeholderKey));
    field.addId(id);
    field.setText(text == null ? "" : text);
    return field;
  }

  private FlexibleContentWidget column(Widget child) {
    FlexibleContentWidget column = new FlexibleContentWidget();
    column.orientation().set(FlexibleContentOrientation.VERTICAL);
    column.addId("lager-form-col");
    column.addContent(child);
    return column;
  }

  private HorizontalListWidget row(String id, Widget... children) {
    HorizontalListWidget row = new HorizontalListWidget();
    row.addId(id);
    for (Widget child : children) {
      row.addEntry(child);
    }
    return row;
  }

  private void cyclePosition() {
    this.positionIndex = (this.positionIndex + 1) % POSITIONS.length;
    this.positionButton.updateComponent(this.positionLabel());
  }

  private Component positionLabel() {
    return Component.translatable("kistenlagermod.screen.position.label",
        Component.translatable(POSITIONS[this.positionIndex].translationKey()));
  }

  private void setPositionIndex(ChestPosition position) {
    for (int i = 0; i < POSITIONS.length; i++) {
      if (POSITIONS[i] == position) {
        this.positionIndex = i;
        return;
      }
    }
  }

  private static Component locationLabel(StorageChest chest) {
    return Labels.location(chest);
  }

  private static Component chestLabel(StorageChest chest) {
    return Labels.chest(chest);
  }

  /** Icon über die Minecraft-ID, damit auch umbenannte Server-Items das richtige Bild haben. */
  private static ItemStack iconFor(StoredItem item) {
    String id = item.getItemId();
    return ItemNames.resolve(id != null && !id.isBlank() ? id : item.getName());
  }

  private static ItemStack iconFor(ItemSummary summary) {
    return summary.places().isEmpty() ? ItemNames.resolve(summary.name())
        : iconFor(summary.places().get(0).item());
  }

  private static String capitalize(String name) {
    return Labels.capitalize(name);
  }

  // =====================================================================================
  // Schließen mit Escape
  // =====================================================================================

  @Subscribe(Priority.FIRST)
  public void onKey(KeyEvent event) {
    if (event.key() != Key.ESCAPE) {
      return;
    }
    event.setCancelled(true);
    if (event.state() == KeyEvent.State.PRESS) {
      this.closeLagerUi();
    }
  }

  @Override
  public boolean keyPressed(Key key, InputType type) {
    if (key == Key.ESCAPE) {
      this.closeLagerUi();
      return true;
    }
    return super.keyPressed(key, type);
  }

  @Override
  public boolean keyReleased(Key key, InputType type) {
    if (key == Key.ESCAPE) {
      return true;
    }
    return super.keyReleased(key, type);
  }

  private void closeLagerUi() {
    if (this.closing) {
      return;
    }
    this.closing = true;
    this.addon.suppressEscapeBriefly();
    if (this.openedFromContainer) {
      this.addon.labyAPI().minecraft().minecraftWindow().displayScreenRaw(null);
    } else {
      this.displayPreviousScreen();
    }
  }
}
