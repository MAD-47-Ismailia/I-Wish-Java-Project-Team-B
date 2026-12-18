package iwish.client.core.presentation;

import iwish.client.features.auth.application.BirthDateValidator;
import java.time.LocalDate;
import java.time.Month;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.time.format.DecimalStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.skin.DatePickerSkin;
import javafx.scene.layout.Pane;
import javafx.util.StringConverter;

public final class BirthDatePickerHelper {

    private static final String JUMPERS_KEY = "iwish.calendarJumpers";

    private BirthDatePickerHelper() {
    }

    public static void configure(DatePicker picker, Consumer<String> onValidationError) {
        picker.setPromptText("yyyy-mm-dd");
        picker.setDayCellFactory(p -> new DateCell() {
            @Override
            public void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                if (!empty && item != null && item.isAfter(LocalDate.now())) {
                    setDisable(true);
                }
            }
        });

        AtomicReference<String> lastRawTyped = new AtomicReference<>("");
        AtomicBoolean internalSync = new AtomicBoolean(false);

        picker.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalDate date) {
                if (date == null) {
                    String preserved = lastRawTyped.get();
                    return preserved != null ? preserved : "";
                }
                return BirthDateValidator.format(date);
            }

            @Override
            public LocalDate fromString(String text) {
                String trimmed = text == null ? "" : text.trim();
                if (trimmed.isEmpty()) {
                    lastRawTyped.set("");
                    return null;
                }
                try {
                    LocalDate parsed = BirthDateValidator.parseStrict(trimmed);
                    lastRawTyped.set("");
                    return parsed;
                } catch (IllegalArgumentException ex) {
                    lastRawTyped.set(text);
                    return null;
                }
            }
        });

        picker.getEditor().textProperty().addListener((obs, oldText, newText) -> {
            if (internalSync.get()) {
                return;
            }
            lastRawTyped.set(newText == null ? "" : newText);
            if (newText == null || newText.trim().isEmpty()) {
                onValidationError.accept(null);
                return;
            }
            if (BirthDateValidator.isPotentiallyInProgress(newText)) {
                onValidationError.accept(null);
                return;
            }
            BirthDateValidator.Result result = BirthDateValidator.parseAndValidate(newText);
            if (result.isValid()) {
                onValidationError.accept(null);
            }
        });

        picker.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                internalSync.set(true);
                try {
                    lastRawTyped.set("");
                    picker.getEditor().setText(BirthDateValidator.format(newVal));
                } finally {
                    internalSync.set(false);
                }
                onValidationError.accept(BirthDateValidator.validateDate(newVal));
            }
        });

        picker.focusedProperty().addListener((obs, wasFocused, focused) -> {
            if (!focused) {
                validate(picker, onValidationError);
            }
        });

        picker.showingProperty().addListener((obs, was, showing) -> {
            if (showing && picker.getSkin() instanceof DatePickerSkin skin) {
                installJumpers(skin.getPopupContent());
            }
        });
    }

    /**
     * Swaps the calendar's month and year labels for dropdowns. Picking one presses the
     * calendar's own arrow buttons until it lands there, so the popup keeps its normal behaviour.
     */
    private static void installJumpers(Node popup) {
        if (popup == null || popup.getProperties().containsKey(JUMPERS_KEY)) {
            return;
        }
        Node header = popup.lookup(".month-year-pane");
        if (!(header instanceof Pane headerPane)) {
            return;
        }
        List<Node> spinners = headerPane.getChildren().stream()
                .filter(n -> n instanceof Pane && n.getStyleClass().contains("spinner"))
                .toList();
        if (spinners.size() != 2) {
            return;
        }
        popup.getProperties().put(JUMPERS_KEY, Boolean.TRUE);

        Locale locale = Locale.getDefault(Locale.Category.FORMAT);
        DateTimeFormatter monthFmt = DateTimeFormatter.ofPattern("LLLL", locale);
        DateTimeFormatter yearFmt = DateTimeFormatter.ofPattern("y", locale).withDecimalStyle(DecimalStyle.of(locale));

        List<String> months = new ArrayList<>();
        for (Month m : Month.values()) {
            months.add(monthFmt.format(m));
        }
        List<String> years = new ArrayList<>();
        int thisYear = Year.now().getValue();
        for (int y = thisYear; y >= thisYear - 120; y--) {
            years.add(yearFmt.format(Year.of(y)));
        }

        // Months count up (index + 1); years are listed newest first, so they count down.
        installJumper((Pane) spinners.get(0), months, 1, "Month");
        installJumper((Pane) spinners.get(1), years, -1, "Year");
    }

    private static void installJumper(Pane spinner, List<String> items, int direction, String name) {
        Label label = (Label) spinner.lookup(".spinner-label");
        ButtonBase back = (ButtonBase) spinner.lookup(".left-button");
        ButtonBase forward = (ButtonBase) spinner.lookup(".right-button");
        if (label == null || back == null || forward == null) {
            return;
        }
        ComboBox<String> combo = new ComboBox<>(FXCollections.observableArrayList(items));
        combo.getStyleClass().add("calendar-jump");
        combo.setAccessibleText(name);
        combo.setVisibleRowCount(10);
        combo.setValue(label.getText());

        AtomicBoolean syncing = new AtomicBoolean(false);
        label.textProperty().addListener((obs, o, text) -> {
            syncing.set(true);
            try {
                combo.setValue(text);
            } finally {
                syncing.set(false);
            }
        });
        combo.valueProperty().addListener((obs, o, target) -> {
            if (syncing.get() || target == null) {
                return;
            }
            int from = items.indexOf(label.getText());
            int to = items.indexOf(target);
            if (from < 0 || to < 0) {
                return;
            }
            int steps = (to - from) * direction;
            ButtonBase arrow = steps > 0 ? forward : back;
            for (int i = 0; i < Math.abs(steps); i++) {
                arrow.fire();
            }
        });

        label.setVisible(false);
        label.setManaged(false);
        spinner.getChildren().add(spinner.getChildren().indexOf(label), combo);
    }

    public static BirthDateValidator.Result validate(DatePicker picker, Consumer<String> onValidationError) {
        String editorText = picker.getEditor() != null ? picker.getEditor().getText() : null;
        if (editorText != null && !editorText.trim().isEmpty()) {
            BirthDateValidator.Result result = BirthDateValidator.parseAndValidate(editorText);
            if (result.isValid() && result.date() != null) {
                picker.setValue(result.date());
            }
            onValidationError.accept(result.errorMessage());
            return result;
        }
        LocalDate value = picker.getValue();
        if (value == null) {
            onValidationError.accept(null);
            return new BirthDateValidator.Result(null, null);
        }
        String err = BirthDateValidator.validateDate(value);
        onValidationError.accept(err);
        return new BirthDateValidator.Result(value, err);
    }
}
