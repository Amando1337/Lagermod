package de.amando.lagermod.core.ui;

import de.amando.lagermod.core.LagerAddon;
import de.amando.lagermod.core.data.ChangeResult;
import de.amando.lagermod.core.data.ChestPosition;
import de.amando.lagermod.core.data.StockRow;
import de.amando.lagermod.core.data.StorageChest;
import de.amando.lagermod.core.item.ItemNames;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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
import net.labymod.api.client.world.item.ItemStack;
import net.labymod.api.event.Priority;
import net.labymod.api.event.Subscribe;
import net.labymod.api.event.client.input.KeyEvent;

@AutoActivity
@Link("lager.lss")
public class LagerScreen extends SimpleActivity {

  private static final ChestPosition[] POSITIONS = {
      ChestPosition.TOP, ChestPosition.MIDDLE, ChestPosition.BOTTOM
  };

  private final LagerAddon addon;
  private boolean closing;

  private String searchQuery = "";
  /** Formularwerte, damit sie ein Neuladen des Fensters überstehen. */
  private String keptItem = "";
  private String keptRow = "";
  private String keptChest = "";
  /** Letzte Meldung an den Nutzer, oder null. */
  private Component feedback;
  private boolean feedbackIsError;

  private TextFieldWidget itemInput;
  private TextFieldWidget amountInput;
  private TextFieldWidget rowInput;
  private TextFieldWidget chestInput;

  private ButtonWidget positionDropdownButton;
  private int currentPositionIndex = 0;

  private VerticalListWidget<Widget> itemList;
  private ScrollWidget scrollWidget;
  private ComponentWidget badgeText;

  public LagerScreen(LagerAddon addon) {
    this.addon = addon;
  }

  @Override
  public void initialize(Parent parent) {
    super.initialize(parent);

    int itemCount = this.addon.lager().itemRowCount();

    FlexibleContentWidget root = new FlexibleContentWidget();
    root.orientation().set(FlexibleContentOrientation.VERTICAL);
    root.addId("lager-root");

    this.itemInput = new TextFieldWidget();
    this.itemInput.placeholder(Component.translatable("lagermod.placeholder.item"));
    this.itemInput.addId("lager-field-item");

    this.amountInput = new TextFieldWidget();
    this.amountInput.placeholder(Component.translatable("lagermod.placeholder.amount"));
    this.amountInput.addId("lager-field-amount");

    this.rowInput = new TextFieldWidget();
    this.rowInput.placeholder(Component.translatable("lagermod.placeholder.row"));
    this.rowInput.addId("lager-field-row");

    this.chestInput = new TextFieldWidget();
    this.chestInput.placeholder(Component.translatable("lagermod.placeholder.chest"));
    this.chestInput.addId("lager-field-chest");

    this.itemInput.setText(this.keptItem);
    this.rowInput.setText(this.keptRow);
    this.chestInput.setText(this.keptChest);

    this.positionDropdownButton = ButtonWidget.component(
        this.getPositionButtonComponent(),
        this::cyclePosition
    );
    this.positionDropdownButton.addId("lager-btn-position");

    HorizontalListWidget header = new HorizontalListWidget();
    header.addId("lager-header");

    FlexibleContentWidget headerText = new FlexibleContentWidget();
    headerText.orientation().set(FlexibleContentOrientation.VERTICAL);
    headerText.addId("lager-header-text");

    ComponentWidget title = ComponentWidget.component(Component.translatable("lagermod.gui.title"));
    title.addId("lager-title");

    ComponentWidget subtitle = ComponentWidget.component(Component.translatable("lagermod.gui.subtitle"));
    subtitle.addId("lager-subtitle");

    headerText.addContent(title);
    headerText.addContent(subtitle);

    HorizontalListWidget headerActions = new HorizontalListWidget();
    headerActions.addId("lager-header-actions");

    TextFieldWidget searchField = new TextFieldWidget();
    searchField.placeholder(Component.translatable("lagermod.placeholder.search"));
    searchField.addId("lager-search");
    searchField.setText(this.searchQuery);
    searchField.updateListener(query -> {
      this.searchQuery = query == null ? "" : query;
      this.refreshItemList();
    });

    DivWidget badge = new DivWidget();
    badge.addId("lager-badge");

    Component badgeComp = itemCount == 1 
        ? Component.translatable("lagermod.badge.single") 
        : Component.translatable("lagermod.badge.multiple", Component.text(itemCount));
    this.badgeText = ComponentWidget.component(badgeComp);
    this.badgeText.addId("lager-badge-text");
    badge.addChild(this.badgeText);

    headerActions.addEntry(searchField);
    headerActions.addEntry(badge);

    header.addEntry(headerText);
    header.addEntry(headerActions);
    root.addContent(header);

    DivWidget headerLine = new DivWidget();
    headerLine.addId("lager-header-line");
    root.addContent(headerLine);

    FlexibleContentWidget form = new FlexibleContentWidget();
    form.orientation().set(FlexibleContentOrientation.VERTICAL);
    form.addId("lager-form");

    ComponentWidget formTitle = ComponentWidget.component(Component.translatable("lagermod.form.title"));
    formTitle.addId("lager-form-title");
    form.addContent(formTitle);

    HorizontalListWidget formRow1 = new HorizontalListWidget();
    formRow1.addId("lager-form-row");
    formRow1.addEntry(this.formColumn(this.itemInput));
    formRow1.addEntry(this.formColumn(this.amountInput));
    form.addContent(formRow1);

    HorizontalListWidget formRow2 = new HorizontalListWidget();
    formRow2.addId("lager-form-row");
    formRow2.addEntry(this.formColumn(this.rowInput));
    formRow2.addEntry(this.formColumn(this.chestInput));
    form.addContent(formRow2);

    HorizontalListWidget formRowPosition = new HorizontalListWidget();
    formRowPosition.addId("lager-form-row-position");
    formRowPosition.addEntry(this.positionDropdownButton);
    form.addContent(formRowPosition);

    HorizontalListWidget formRowActions = new HorizontalListWidget();
    formRowActions.addId("lager-form-row-actions");

    ButtonWidget addButton = ButtonWidget.component(Component.translatable("lagermod.btn.add"), () -> this.applyChange(true));
    addButton.addId("lager-btn-add");

    ButtonWidget removeButton = ButtonWidget.component(Component.translatable("lagermod.btn.remove"), () -> this.applyChange(false));
    removeButton.addId("lager-btn-remove");

    formRowActions.addEntry(addButton);
    formRowActions.addEntry(removeButton);
    form.addContent(formRowActions);

    root.addContent(form);

    if (this.feedback != null) {
      ComponentWidget feedbackWidget = ComponentWidget.component(this.feedback);
      feedbackWidget.addId(this.feedbackIsError ? "lager-feedback-error" : "lager-feedback-ok");
      root.addContent(feedbackWidget);
    }

    ComponentWidget listTitle = ComponentWidget.component(Component.translatable("lagermod.section.stock"));
    listTitle.addId("lager-section-title");
    root.addContent(listTitle);

    this.itemList = new VerticalListWidget<>();
    this.itemList.addId("lager-list");
    this.populateItemList();

    this.scrollWidget = new ScrollWidget(this.itemList);
    this.scrollWidget.addId("lager-scroll");
    root.addFlexibleContent(this.scrollWidget);

    ComponentWidget footer = ComponentWidget.component(
        Component.translatable("lagermod.footer.text")
    );
    footer.addId("lager-footer");
    root.addContent(footer);

    this.document().addChild(root);
  }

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
    this.displayPreviousScreen();
  }

  private void cyclePosition() {
    this.currentPositionIndex = (this.currentPositionIndex + 1) % POSITIONS.length;
    this.positionDropdownButton.updateComponent(this.getPositionButtonComponent());
  }

  private Component getPositionButtonComponent() {
    return Component.translatable("kistenlagermod.screen.position.label",
        Component.translatable(POSITIONS[this.currentPositionIndex].translationKey()));
  }

  private void setPosition(ChestPosition position) {
    for (int i = 0; i < POSITIONS.length; i++) {
      if (POSITIONS[i] == position) {
        this.currentPositionIndex = i;
        this.positionDropdownButton.updateComponent(this.getPositionButtonComponent());
        return;
      }
    }
  }

  private FlexibleContentWidget formColumn(Widget child) {
    FlexibleContentWidget column = new FlexibleContentWidget();
    column.orientation().set(FlexibleContentOrientation.VERTICAL);
    column.addId("lager-form-col");
    column.addContent(child);
    return column;
  }

  private void refreshItemList() {
    if (this.itemList == null) {
      return;
    }

    List<Widget> existing = new ArrayList<>(this.itemList.getChildren());
    for (Widget child : existing) {
      this.itemList.removeChild(child);
    }

    this.populateItemList();
  }

  private void populateItemList() {
    List<StockRow> filtered = this.addon.lager().rows(this.searchQuery);
    String query = this.searchQuery.trim();

    if (filtered.isEmpty()) {
      if (this.scrollWidget != null) {
        this.scrollWidget.removeId("lager-scroll");
        this.scrollWidget.addId("lager-scroll-empty");
      }

      DivWidget emptyPanel = new DivWidget();
      emptyPanel.addId("lager-empty-panel");

      Component emptyComp = query.isEmpty()
          ? Component.translatable("lagermod.empty.no_items")
          : Component.translatable("kistenlagermod.screen.search.not_found",
              Component.text(this.searchQuery));

      ComponentWidget empty = ComponentWidget.component(emptyComp);
      empty.addId("lager-empty");
      emptyPanel.addChild(empty);

      this.itemList.addChildInitialized(emptyPanel);
      return;
    }

    if (this.scrollWidget != null) {
      this.scrollWidget.removeId("lager-scroll-empty");
      this.scrollWidget.addId("lager-scroll");
    }

    for (int index = 0; index < filtered.size(); index += 2) {
      HorizontalListWidget gridRow = new HorizontalListWidget();
      gridRow.addId("lager-grid-row");

      for (int column = 0; column < 2; column++) {
        int itemIndex = index + column;
        if (itemIndex < filtered.size()) {
          gridRow.addEntry(this.createItemRow(filtered.get(itemIndex)));
        } else {
          DivWidget spacer = new DivWidget();
          spacer.addId("lager-item-spacer");
          gridRow.addEntry(spacer);
        }
      }

      this.itemList.addChildInitialized(gridRow);
    }
  }

  private DivWidget createItemRow(StockRow stockRow) {
    StorageChest chest = stockRow.chest();
    String itemName = stockRow.item().getName();

    DivWidget row = new DivWidget();
    row.addId("lager-item-row");

    ItemStack iconStack = ItemNames.resolve(itemName);
    ItemStackWidget icon = new ItemStackWidget(iconStack);
    icon.addId("lager-item-icon");

    ComponentWidget name = ComponentWidget.text(capitalize(itemName));
    name.addId("lager-item-name");

    ComponentWidget location = ComponentWidget.component(locationLabel(chest));
    location.addId("lager-item-location");

    ComponentWidget amountLabel = ComponentWidget.text(stockRow.item().getAmount() + "×");
    amountLabel.addId("lager-item-amount");

    row.addChild(icon);
    row.addChild(name);
    row.addChild(location);
    row.addChild(amountLabel);

    row.setPressable(() -> {
      this.itemInput.setText(itemName);
      this.amountInput.setText(String.valueOf(stockRow.item().getAmount()));
      this.rowInput.setText(chest.getRow());
      this.chestInput.setText(chest.getNumber());
      this.setPosition(chest.getPosition());
    });

    return row;
  }

  private void applyChange(boolean add) {
    String item = this.itemInput.getText();
    String row = this.rowInput.getText();
    String chest = this.chestInput.getText();
    ChestPosition position = POSITIONS[this.currentPositionIndex];
    int amount = parseAmount(this.amountInput.getText());

    ChangeResult result = add
        ? this.addon.lager().add(item, amount, row, chest, position)
        : this.addon.lager().remove(item, amount, row, chest, position);

    this.feedback = this.describe(result, item);
    this.feedbackIsError = !result.success();
    this.keptItem = item == null ? "" : item.trim();
    this.keptRow = row == null ? "" : row.trim();
    this.keptChest = chest == null ? "" : chest.trim();
    this.reload();
  }

  /** "1.240", "1 240" und "1240" sind gleich. Ungültig ergibt -1. */
  private static int parseAmount(String input) {
    if (input == null) {
      return -1;
    }
    String digits = input.trim().replace(".", "").replace(" ", "");
    if (digits.isEmpty() || !digits.chars().allMatch(Character::isDigit)) {
      return -1;
    }
    try {
      return Integer.parseInt(digits);
    } catch (NumberFormatException e) {
      return -1;
    }
  }

  private Component describe(ChangeResult result, String itemInput) {
    Component item = Component.text(capitalize(itemInput == null ? "" : itemInput.trim()));
    Component amount = Component.text(result.amount());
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

  private static Component locationLabel(StorageChest chest) {
    ChestPosition position = chest.getPosition();
    Component positionComponent = position == ChestPosition.NONE
        ? Component.text("-")
        : Component.translatable(position.translationKey());
    return Component.translatable("lagermod.label.location",
        Component.text(chest.getRow()), Component.text(chest.getNumber()), positionComponent);
  }

  private static String capitalize(String name) {
    if (name == null || name.isEmpty()) {
      return "";
    }
    return name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1);
  }
}
