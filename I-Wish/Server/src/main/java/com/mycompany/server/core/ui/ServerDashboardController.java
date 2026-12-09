package com.mycompany.server.core.ui;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;

public class ServerDashboardController {

    @FXML
    private Label statusLabel;

    @FXML
    private Label lanAddressLabel;

    @FXML
    private Button catalogButton;

    @FXML
    private Label portLabel;

    @FXML
    private Label socketStatusLabel;

    @FXML
    private Label dbStatusLabel;

    @FXML
    private Label dbMetaLabel;

    @FXML
    private Label clientsCountLabel;

    @FXML
    private Label catalogCountLabel;

    @FXML
    private Button startButton;

    @FXML
    private Button stopButton;

    @FXML
    private Label clientsBadgeLabel;

    @FXML
    private Label tablePortLabel;

    @FXML
    private TableView<?> clientsTableView;

    @FXML
    private TableColumn<?, ?> clientIdColumn;

    @FXML
    private TableColumn<?, ?> clientUserColumn;

    @FXML
    private TableColumn<?, ?> clientIpColumn;

    @FXML
    private TableColumn<?, ?> clientEnvColumn;

    @FXML
    private TableColumn<?, ?> clientLatencyColumn;

    @FXML
    private TableColumn<?, ?> clientStatusColumn;

    @FXML
    private TableColumn<?, ?> clientActionColumn;

    @FXML
    private Label logPortBadgeLabel;

    @FXML
    private ToggleButton logAllToggleButton;

    @FXML
    private ToggleGroup logFilterToggleGroup;

    @FXML
    private ToggleButton logInfoToggleButton;

    @FXML
    private ToggleButton logWarnToggleButton;

    @FXML
    private ToggleButton logErrToggleButton;

    @FXML
    private Button clearLogButton;

    @FXML
    private TextArea logTextArea;

    @FXML
    private void initialize() {
        clientsTableView.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
    }

    @FXML
    private void onStartButtonClicked(ActionEvent event) {
    }

    @FXML
    private void onStopButtonClicked(ActionEvent event) {
    }

    @FXML
    private void onCatalogButtonClicked(ActionEvent event) {
    }

    @FXML
    private void onClearLogButtonClicked(ActionEvent event) {
    }
}
