package iwish.client.core.presentation;

import iwish.client.features.auth.application.BirthDateValidator;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.util.StringConverter;

public final class BirthDatePickerHelper {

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
