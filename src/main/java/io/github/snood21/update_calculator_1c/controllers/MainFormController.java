/*
 * Copyright 2025 snood21
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.github.snood21.update_calculator_1c.controllers;

import io.github.snood21.update_calculator_1c.UpdateCalculator;
import io.github.snood21.update_calculator_1c.Version;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.*;

import java.awt.*;
import java.io.*;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.FileChooser;

import java.util.List;
import java.util.stream.Collectors;

import javafx.stage.Stage;

public class MainFormController implements Initializable {
    @FXML
    private TextField filePathField;
    @FXML
    private Button chooseFileButton;
    @FXML
    private ComboBox<String> firstVersionComboBox;
    @FXML
    private ComboBox<String> lastVersionComboBox;
    @FXML
    private Spinner<Integer> columnVersionSpinner;
    @FXML
    private Spinner<Integer> columnFromVersionsSpinner;
    @FXML
    private Label statusLabel;
    @FXML
    private ListView<String> resultListView;
    private static final String GITHUB_URL = "https://github.com/snood21/update-calculator-1c";
    private static final String BOOSTY_URL = "https://boosty.to/snood21/donate";
    private static final String DONATTY_URL = "https://donatty.com/snood21";

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        filePathField.setText(System.getProperty("user.home"));

        SpinnerValueFactory<Integer> valueFactory = new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 10, 1, 1);
        columnVersionSpinner.setValueFactory(valueFactory);
        SpinnerValueFactory<Integer> valueFactoryFrom = new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 10, 3, 1);
        columnFromVersionsSpinner.setValueFactory(valueFactoryFrom);

        resultListView.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
    }

    @FXML
    protected void firstVersionComboBoxOnKeyPressed(KeyEvent event) {
        versionComboBoxOnKeyPressed(firstVersionComboBox, event);
    }

    @FXML
    protected void lastVersionComboBoxOnKeyPressed(KeyEvent event) {
        versionComboBoxOnKeyPressed(lastVersionComboBox, event);
    }

    private void versionComboBoxOnKeyPressed(ComboBox<String> versionComboBox, KeyEvent event) {
        int index = versionComboBox.getSelectionModel().getSelectedIndex();
        int size = versionComboBox.getItems().size();

        switch (event.getCode()) {
            case PAGE_UP:
                index = Math.max(index - 10, 0);
                versionComboBox.getSelectionModel().select(index);
                break;
            case PAGE_DOWN:
                index = Math.min(index + 10, size - 1);
                versionComboBox.getSelectionModel().select(index);
                break;
            case HOME:
                versionComboBox.getSelectionModel().selectFirst();
                break;
            case END:
                versionComboBox.getSelectionModel().selectLast();
                break;
        }
    }

    @FXML
    protected void resultListViewOnKeyPressed(KeyEvent event) {
        if (event.isControlDown()) {
            if (event.getCode() == KeyCode.A) {
                resultListView.getSelectionModel().selectAll();
                event.consume();
            } else if (event.getCode() == KeyCode.C) {
                ObservableList<String> selectedItems = resultListView.getSelectionModel().getSelectedItems();
                if (!selectedItems.isEmpty()) {
                    String copiedText = String.join("\n", selectedItems);
                    Clipboard clipboard = Clipboard.getSystemClipboard();
                    ClipboardContent content = new ClipboardContent();
                    content.putString(copiedText);
                    clipboard.setContent(content);
                }
                event.consume();
            }
        }
    }

    @FXML
    protected void showFileChooserDialog() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Выберите файл");

        File selectedFile = new File(filePathField.getText());
        if (selectedFile.exists())
        {
            if (selectedFile.isFile())
            {
                fileChooser.setInitialDirectory(selectedFile.getParentFile());
            } else
            {
                fileChooser.setInitialDirectory(selectedFile);
            }
        } else {
            fileChooser.setInitialDirectory(new File(System.getProperty("user.home")));
        }

        fileChooser.getExtensionFilters().addAll(new FileChooser.ExtensionFilter("Таблица excel (.xlsx)", "*.xlsx"),
                new FileChooser.ExtensionFilter("Таблица excel 97-2003 (.xls)", "*.xls"));

        selectedFile = fileChooser.showOpenDialog(getStage(chooseFileButton));

        if (selectedFile != null) {
            filePathField.setText(selectedFile.getAbsolutePath());
        }

    }

    @FXML
    protected void readFile() {
        changeStatus("Выполняется чтение файла...", true);

        Task<Void> loadFileTask = new Task<>() {
            @Override
            protected Void call() {
                UpdateCalculator.getInstance().readFile(filePathField.getText(),
                        columnVersionSpinner.getValue() - 1,
                        columnFromVersionsSpinner.getValue() - 1);
                List<String> versionStrings = UpdateCalculator.getInstance().getVersions().values().stream()
                        .map(Version::toString)
                        .collect(Collectors.toList());

                ObservableList<String> observableVersions = FXCollections.observableArrayList(versionStrings);

                Platform.runLater(() -> {
                    firstVersionComboBox.setItems(observableVersions);
                    lastVersionComboBox.setItems(observableVersions);
                });

                return null;
            }

            @Override
            protected void succeeded() {
                changeStatus("Файл успешно загружен", false);
            }

            @Override
            protected void failed() {
                changeStatus("Ошибка при чтении файла", true);

                Throwable ex = getException();
                showErrorDialog("Ошибка загрузки", "Ошибка при чтении файла", ex.getMessage());
            }
        };

        new Thread(loadFileTask).start();
    }

    private Stage getStage(Node control) {
        if (control != null && control.getScene() != null) {
            return (Stage) control.getScene().getWindow();
        }
        throw new IllegalStateException("Контрол не прикреплён к сцене");
    }

    private void changeStatus(String text, boolean visible) {
        statusLabel.setText(text);
        statusLabel.setVisible(visible);
    }

    private void showErrorDialog(String title, String header, String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle(title);
            alert.setHeaderText(header);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }

    @FXML
    protected void calculateUpdates() {
        String strFirstVersion = firstVersionComboBox.getValue();
        String strLastVersion = lastVersionComboBox.getValue();

        if (strFirstVersion != null && strLastVersion != null) {
            changeStatus("Выполняется вычисление цепочки обновлений...", true);

            Task<Optional<LinkedList<String>>> calculateUpdatesTask = new Task<>() {
                @Override
                protected Optional<LinkedList<String>> call() {
                    return UpdateCalculator.getInstance().calculateUpdates(
                            UpdateCalculator.getInstance().getVersions().get(strFirstVersion),
                            UpdateCalculator.getInstance().getVersions().get(strLastVersion));
                }

                @Override
                protected void succeeded() {
                    resultListView.getItems().clear();
                    Optional<LinkedList<String>> updateChain = getValue();
                    if (updateChain.isEmpty()) {
                        changeStatus("Не существует цепочек обновлений с версии " + strFirstVersion + " до версии " + strLastVersion, true);
                        return;
                    }
                    resultListView.getItems().addAll(updateChain.get());
                    changeStatus("", false);
                }

                @Override
                protected void failed() {
                    changeStatus("Ошибка при вычислении цепочки обновлений", true);

                    Throwable ex = getException();
                    showErrorDialog("Ошибка вычисления", "Ошибка при вычислении цепочки обновлений", ex.getMessage());
                }
            };
            new Thread(calculateUpdatesTask).start();
        }
    }

    @FXML
    protected void saveResult() {
        ObservableList<String> items = resultListView.getItems();
        if (items.isEmpty()) {
            changeStatus("Нечего сохранять", true);
            return;
        }

        File initialDir = new File(filePathField.getText()).getParentFile();
        if (initialDir == null || !initialDir.exists()) {
            initialDir = new File(System.getProperty("user.home"));
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Сохранить файл");
        fileChooser.setInitialDirectory(initialDir);

        FileChooser.ExtensionFilter txtFilter = new FileChooser.ExtensionFilter("Текстовый файл (*.txt)", "*.txt");
        FileChooser.ExtensionFilter xlsxFilter = new FileChooser.ExtensionFilter("Таблица excel (*.xlsx)", "*.xlsx");
        FileChooser.ExtensionFilter xlsFilter = new FileChooser.ExtensionFilter("Таблица excel 97-2003 (*.xls)", "*.xls");

        fileChooser.getExtensionFilters().addAll(txtFilter, xlsxFilter, xlsFilter);

        File file = fileChooser.showSaveDialog(getStage(chooseFileButton));

        if (file != null) {
            String fileName = file.getName();
            String extension = "";

            FileChooser.ExtensionFilter selectedFilter = fileChooser.getSelectedExtensionFilter();

            if (selectedFilter == txtFilter) {
                extension = ".txt";
            } else if (selectedFilter == xlsxFilter) {
                extension = ".xlsx";
            } else if (selectedFilter == xlsFilter) {
                extension = ".xls";
            }

            if (!fileName.toLowerCase().endsWith(extension)) {
                file = new File(file.getParent(), fileName + extension);
            }

            UpdateCalculator.getInstance().saveToFile(file, items);
        }
    }

    @FXML
    protected void showAboutDialog() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/io/github/snood21/update_calculator_1c/forms/aboutDialog.fxml"));

        DialogPane dialogPane;
        try {
            dialogPane = loader.load();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        Label versionLabel = (Label) dialogPane.lookup("#versionLabel");
        versionLabel.setText("Версия: " + getAppVersion());

        Hyperlink githubLink = (Hyperlink) dialogPane.lookup("#githubLink");
        Hyperlink boostyLink = (Hyperlink) dialogPane.lookup("#boostyLink");
        Hyperlink donattyLink = (Hyperlink) dialogPane.lookup("#donattyLink");

        githubLink.setOnAction(e -> openUrl(GITHUB_URL));
        boostyLink.setOnAction(e -> openUrl(BOOSTY_URL));
        donattyLink.setOnAction(e -> openUrl(DONATTY_URL));

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("О программе");
        alert.setHeaderText(null);
        alert.setDialogPane(dialogPane);

        ButtonType licenseButton = new ButtonType("LICENSE");
        ButtonType noticeButton = new ButtonType("NOTICE");

        alert.getButtonTypes().setAll(licenseButton, noticeButton, ButtonType.CLOSE);

        Optional<ButtonType> result = alert.showAndWait();

        result.ifPresent(button -> {
            if (button == licenseButton) {
                showLegalFile(
                        "/io/github/snood21/update_calculator_1c/legal/LICENSE",
                        "LICENSE"
                );
            } else if (button == noticeButton) {
                showLegalFile(
                        "/io/github/snood21/update_calculator_1c/legal/NOTICE",
                        "NOTICE"
                );
            }
        });
    }

    private void openUrl(String url) {
        new Thread(() -> {
            try {
                Desktop.getDesktop().browse(new URI(url));
            } catch (IOException | URISyntaxException | UnsupportedOperationException e) {
                Platform.runLater(() ->
                        showErrorDialog("Ошибка открытия браузера", "Ошибка открытия ссылки", e.getMessage())
                );
            }
        }).start();
    }

    private String getAppVersion() {
        try (InputStream is = getClass().getResourceAsStream("/io/github/snood21/update_calculator_1c/application.properties")) {
            if (is == null) return "unknown";
            Properties props = new Properties();
            props.load(is);
            return props.getProperty("version", "unknown");
        } catch (IOException e) {
            return "unknown";
        }
    }

    private void showLegalFile(String resourcePath, String title) {
        try (InputStream in = getClass().getResourceAsStream(resourcePath)) {
            if (in == null) {
                showErrorDialog("Ошибка чтения файла", "Файл не найден: " + resourcePath, "");
                return;
            }

            String content = new String(in.readAllBytes(), StandardCharsets.UTF_8);

            TextArea textArea = new TextArea(content);
            textArea.setWrapText(true);
            textArea.setEditable(false);
            textArea.setPrefWidth(600);
            textArea.setPrefHeight(400);

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle(title);
            alert.setHeaderText(title);
            alert.getDialogPane().setContent(textArea);
            alert.getDialogPane().setPrefSize(640, 480);
            alert.showAndWait();
        } catch (IOException e) {
            showErrorDialog("Ошибка чтения файла", "Ошибка при чтении файла", e.getMessage());
        }
    }

}
