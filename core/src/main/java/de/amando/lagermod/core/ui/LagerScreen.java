package de.amando.lagermod.core.ui;

import de.amando.lagermod.core.LagerAddon;
import de.amando.lagermod.core.data.ChangeResult;
import de.amando.lagermod.core.data.ChestPosition;
import de.amando.lagermod.core.data.ItemSummary;
import de.amando.lagermod.core.data.LagerService;
import de.amando.lagermod.core.data.StackFormat;
import de.amando.lagermod.core.data.StockRow;
import de.amando.lagermod.core.data.Storage;
import de.amando.lagermod.core.data.StorageChest;
import de.amando.lagermod.core.data.StoredItem;
import de.amando.lagermod.core.item.ItemNames;
import de.amando.lagermod.core.scan.ScanSession;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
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
    CHESTS("lagermod.tab.chests"),
    LOW("lagermod.tab.low"),
    STORAGES("lagermod.tab.storages");

    private final String key;

    Tab(String key) {
      this.key = key;
    }
  }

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
      this.setPositionIndex(scan.known().getPosition());
    }
  }

  private LagerService lager() {
    return this.addon.lager();
  }

  // =====================================================================================
  // Aufbau
  // =====================================================================================

  @Override
  public void initialize(Parent parent) {
    super.initialize(parent);

    FlexibleContentWidget root = new FlexibleContentWidget();
    root.orientation().set(FlexibleContentOrientation.VERTICAL);
    root.addId("lager-root");

    root.addContent(this.buildHeader());

    DivWidget headerLine = new DivWidget();
    headerLine.addId("lager-header-line");
    root.addContent(headerLine);

    if (this.scan != null) {
      this.buildScanView(root);
    } else {
      root.addContent(this.buildTabs());
      switch (this.tab) {
        case ITEMS, CHESTS -> this.buildStockView(root);
        case LOW -> this.buildLowView(root);
        case STORAGES -> this.buildStorageView(root);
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
    ComponentWidget subtitle = ComponentWidget.component(Component.translatable(
        "lagermod.gui.subtitle_storage", Component.text(this.lager().activeStorage().getName())));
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
        this.refreshList();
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
    for (Tab value : Tab.values()) {
      Component label = Component.translatable(value.key);
      if (value == Tab.LOW) {
        int low = this.lager().lowStock().size();
        if (low > 0) {
          label = Component.translatable("lagermod.tab.low_count", Component.text(low));
        }
      }
      ButtonWidget button = ButtonWidget.component(label, () -> {
        this.keepForm();
        this.tab = value;
        this.clearSelection();
        this.feedback = null;
        this.reload();
      });
      button.addId(value == this.tab ? "lager-tab-active" : "lager-tab");
      tabs.addEntry(button);
    }
    return tabs;
  }

  // ----- Items und Kisten -----

  private void buildStockView(FlexibleContentWidget root) {
    root.addContent(this.buildForm());
    Widget selection = this.buildSelectionPanel();
    if (selection != null) {
      root.addContent(selection);
    }
    this.addFeedback(root);

    ComponentWidget listTitle = ComponentWidget.component(Component.translatable(
        this.tab == Tab.ITEMS ? "lagermod.section.stock" : "lagermod.section.chests"));
    listTitle.addId("lager-section-title");
    root.addContent(listTitle);

    this.list = new VerticalListWidget<>();
    this.list.addId("lager-list");
    this.populateList();
    this.scrollWidget = new ScrollWidget(this.list);
    this.scrollWidget.addId("lager-scroll");
    root.addFlexibleContent(this.scrollWidget);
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

    if (this.tab == Tab.ITEMS && this.selectedKey != null) {
      ItemSummary summary = this.findSummary(this.selectedKey);
      if (summary == null) {
        this.clearSelection();
        return null;
      }
      places = summary.places();
      headline = Component.translatable("lagermod.selection.item",
          Component.text(capitalize(summary.name())),
          Component.text(StackFormat.number(summary.total())),
          Component.text(StackFormat.stacks(summary.total())),
          Component.text(StackFormat.chests(summary.total())));

      ButtonWidget pin = ButtonWidget.component(Component.translatable(
          summary.pinned() ? "lagermod.btn.unpin" : "lagermod.btn.pin"), () -> {
            this.keepForm();
            this.lager().togglePinned(summary.key());
            this.reload();
          });
      pin.addId(summary.pinned() ? "lager-btn-active" : "lager-btn-small");
      topButtons.add(pin);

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
    return panel;
  }

  private DivWidget buildPlaceRow(StockRow place) {
    boolean selected = this.isSelectedPlace(place);
    DivWidget row = new DivWidget();
    row.addId(selected ? "lager-place-selected" : "lager-place");

    ItemStackWidget icon = new ItemStackWidget(ItemNames.resolve(place.item().getName()));
    icon.addId("lager-place-icon");
    ComponentWidget label = ComponentWidget.component(this.tab == Tab.ITEMS
        ? locationLabel(place.chest())
        : Component.text(capitalize(place.item().getName())));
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
                Component.text(capitalize(place.item().getName())),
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
              Component.text(capitalize(place.item().getName())),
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
                Component.text(capitalize(place.item().getName()))), false);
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
      for (ItemSummary summary : this.lager().summaries(this.searchQuery)) {
        cards.add(this.buildItemCard(summary));
      }
    } else {
      for (StorageChest chest : this.lager().chests(this.searchQuery)) {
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
  }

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

    ItemStackWidget icon = new ItemStackWidget(ItemNames.resolve(summary.name()));
    icon.addId("lager-card-icon");

    ComponentWidget name = ComponentWidget.text(capitalize(summary.name())
        + (summary.pinned() ? "  ★" : ""));
    name.addId("lager-card-name");

    ComponentWidget detail = ComponentWidget.component(Component.translatable(
        "lagermod.card.item_detail", Component.text(StackFormat.stacks(summary.total())),
        Component.text(summary.places().size())));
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
        : ItemNames.resolve(first.getName()));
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
      contents.append(capitalize(item.getName())).append(' ').append(item.getAmount());
    }
    ComponentWidget detail = ComponentWidget.text(contents.length() == 0 ? "-"
        : contents.toString());
    detail.addId("lager-card-detail");

    long age = chest.ageDays();
    ComponentWidget amount = ComponentWidget.component(age == 0
        ? Component.translatable("lagermod.card.checked_today")
        : Component.translatable("lagermod.card.checked_days", Component.text(age)));
    amount.addId(age > 7 ? "lager-card-age-old" : "lager-card-age");

    card.addChild(icon);
    card.addChild(name);
    card.addChild(detail);
    card.addChild(amount);
    card.setPressable(() -> {
      this.keepForm();
      boolean wasSelected = chest.getId().equals(this.selectedChestId);
      this.clearSelection();
      if (!wasSelected) {
        this.selectedChestId = chest.getId();
        this.keptRow = chest.getRow();
        this.keptChest = chest.getNumber();
        this.setPositionIndex(chest.getPosition());
      }
      this.reload();
    });
    return card;
  }

  // ----- Wird knapp -----

  private void buildLowView(FlexibleContentWidget root) {
    this.addFeedback(root);
    ComponentWidget title = ComponentWidget.component(Component.translatable(
        "lagermod.section.low"));
    title.addId("lager-section-title");
    root.addContent(title);

    this.list = null;
    VerticalListWidget<Widget> lowList = new VerticalListWidget<>();
    lowList.addId("lager-list");
    List<ItemSummary> low = this.lager().lowStock();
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
      ItemStackWidget icon = new ItemStackWidget(ItemNames.resolve(summary.name()));
      icon.addId("lager-card-icon");
      ComponentWidget name = ComponentWidget.text(capitalize(summary.name()));
      name.addId("lager-card-name");
      ComponentWidget detail = ComponentWidget.component(Component.translatable(
          "lagermod.low.detail", Component.text(StackFormat.number(summary.total())),
          Component.text(StackFormat.number(summary.minimum())),
          Component.text(StackFormat.number(Math.max(0, summary.minimum() - summary.total())))));
      detail.addId("lager-card-detail");
      ComponentWidget amount = ComponentWidget.text(StackFormat.number(summary.total()) + " / "
          + StackFormat.number(summary.minimum()));
      amount.addId(summary.isLow() || summary.total() == 0 ? "lager-card-amount-low"
          : "lager-card-amount-warn");
      row.addChild(icon);
      row.addChild(name);
      row.addChild(detail);
      row.addChild(amount);
      row.setPressable(() -> {
        this.tab = Tab.ITEMS;
        this.clearSelection();
        this.selectedKey = summary.key();
        this.keptItem = summary.name();
        this.reload();
      });
      lowList.addChild(row);
    }
    ScrollWidget scroll = new ScrollWidget(lowList);
    scroll.addId("lager-scroll");
    root.addFlexibleContent(scroll);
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
            this.say(Component.translatable("lagermod.feedback.storage_deleted"), false);
          } else {
            this.confirmToken = null;
            this.say(Component.translatable("lagermod.feedback.last_storage"), true);
          }
          this.reload();
        });
    delete.addId("lager-btn-danger");
    panel.addContent(this.row("lager-form-row", export, importButton, delete));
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
      label.addId("lager-place-label");
      row.addChild(label);
      row.setPressable(() -> {
        this.keepForm();
        this.lager().switchStorage(storage.getId());
        this.clearSelection();
        this.reload();
      });
      storages.addChild(row);
    }
    ScrollWidget scroll = new ScrollWidget(storages);
    scroll.addId("lager-scroll");
    root.addFlexibleContent(scroll);
  }

  // ----- Kisten-Scan -----

  private void buildScanView(FlexibleContentWidget root) {
    ScanSession session = this.scan;
    FlexibleContentWidget form = new FlexibleContentWidget();
    form.orientation().set(FlexibleContentOrientation.VERTICAL);
    form.addId("lager-form");

    ComponentWidget title = ComponentWidget.component(session.known() != null
        ? Component.translatable("lagermod.scan.update", chestLabel(session.known()))
        : Component.translatable("lagermod.scan.new"));
    title.addId("lager-form-title");
    form.addContent(title);

    this.rowInput = this.field("lagermod.placeholder.row", "lager-field", this.keptRow);
    this.chestInput = this.field("lagermod.placeholder.chest", "lager-field", this.keptChest);
    this.positionButton = ButtonWidget.component(this.positionLabel(), this::cyclePosition);
    this.positionButton.addId("lager-btn-position");
    this.nameInput = this.field("lagermod.placeholder.chest_name", "lager-field", this.keptName);
    form.addContent(this.row("lager-form-row", this.column(this.rowInput),
        this.column(this.chestInput), this.column(this.positionButton)));
    form.addContent(this.row("lager-form-row", this.column(this.nameInput)));

    ButtonWidget save = ButtonWidget.component(Component.translatable("lagermod.btn.save_scan"),
        this::saveScan);
    save.addId("lager-btn-add");
    ButtonWidget cancel = ButtonWidget.component(Component.translatable("lagermod.btn.cancel"),
        this::closeLagerUi);
    cancel.addId("lager-btn-small");
    form.addContent(this.row("lager-form-row", save, cancel));
    root.addContent(form);
    this.addFeedback(root);

    ComponentWidget listTitle = ComponentWidget.component(Component.translatable(
        "lagermod.scan.contents", Component.text(session.items().size()),
        Component.text(StackFormat.number(session.totalAmount()))));
    listTitle.addId("lager-section-title");
    root.addContent(listTitle);

    VerticalListWidget<Widget> contents = new VerticalListWidget<>();
    contents.addId("lager-list");
    for (ScanSession.ScannedStack stack : session.items()) {
      DivWidget row = new DivWidget();
      row.addId("lager-place");
      ItemStackWidget icon = new ItemStackWidget(stack.icon());
      icon.addId("lager-place-icon");
      ComponentWidget label = ComponentWidget.text(capitalize(stack.name()));
      label.addId("lager-place-label");
      ComponentWidget amount = ComponentWidget.text(StackFormat.number(stack.amount()) + "×  ("
          + StackFormat.stacks(stack.amount()) + ")");
      amount.addId("lager-place-amount");
      row.addChild(icon);
      row.addChild(label);
      row.addChild(amount);
      contents.addChild(row);
    }
    if (session.items().isEmpty()) {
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
    if (session.known() == null && this.keptRow.isBlank() && this.keptChest.isBlank()) {
      this.say(Component.translatable("lagermod.feedback.scan_needs_place"), true);
      this.reload();
      return;
    }
    Map<String, LagerService.ScannedItem> contents = new LinkedHashMap<>();
    for (ScanSession.ScannedStack stack : session.items()) {
      contents.put(stack.itemId(), new LagerService.ScannedItem(stack.name(), stack.amount()));
    }
    StorageChest chest = session.known();
    if (chest != null) {
      chest.moveTo(this.keptRow, this.keptChest, POSITIONS[this.positionIndex]);
    }
    chest = this.lager().applyScan(chest, session.location(), this.keptRow, this.keptChest,
        POSITIONS[this.positionIndex], contents);
    this.lager().updateChest(chest, this.keptName, chest.getCategory());

    // Nach dem Speichern die normale Ansicht mit dieser Kiste zeigen
    this.scan = null;
    this.tab = Tab.CHESTS;
    this.clearSelection();
    this.selectedChestId = chest.getId();
    this.say(Component.translatable("lagermod.feedback.scan_saved", chestLabel(chest),
        Component.text(session.items().size())), false);
    this.reload();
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
  }

  private static String textOf(TextFieldWidget field, String fallback) {
    return field == null ? fallback : field.getText().trim();
  }

  private void clearSelection() {
    this.selectedKey = null;
    this.selectedChestId = null;
    this.selectedPlaceItem = null;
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

  static Component locationLabel(StorageChest chest) {
    ChestPosition position = chest.getPosition();
    Component positionComponent = position == ChestPosition.NONE
        ? Component.text("-")
        : Component.translatable(position.translationKey());
    return Component.translatable("lagermod.label.location",
        Component.text(chest.getRow()), Component.text(chest.getNumber()), positionComponent);
  }

  static Component chestLabel(StorageChest chest) {
    Component location = locationLabel(chest);
    return chest.getName() == null ? location
        : Component.translatable("lagermod.label.named_chest", Component.text(chest.getName()),
            location);
  }

  static String capitalize(String name) {
    if (name == null || name.isEmpty()) {
      return "";
    }
    return name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1);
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
