package com.edwardnigma.videodownloader.ui;

import com.edwardnigma.videodownloader.service.ApplicationUpdateService;
import com.edwardnigma.videodownloader.service.ApplicationUpdateService.ReleaseInfo;
import com.edwardnigma.videodownloader.service.DownloaderService;
import com.edwardnigma.videodownloader.service.SettingsService;
import com.edwardnigma.videodownloader.service.ToolUpdateService;
import com.edwardnigma.videodownloader.service.UpdateInfo;
import com.edwardnigma.videodownloader.service.VideoInfoService;
import javafx.animation.PauseTransition;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;

public class MainWindow {

    private final BorderPane root;
    private final TextField urlField;
    private final ToggleButton quality360Button;
    private final ToggleButton quality480Button;
    private final ToggleButton quality720Button;
    private final ToggleButton quality1080Button;
    private final ToggleButton quality1440Button;
    private final ToggleButton quality2160Button;
    private final ProgressBar progressBar;
    private final TextField savePathField;
    private final Button chooseFolderButton;
    private final Button downloadButton;
    private final Button cancelButton;
    private final Label downloadInfoLabel;
    private boolean checkingUpdates;
    private boolean installingUpdate;
    private UpdateInfo pendingUpdate;
    private final DownloaderService downloaderService = new DownloaderService();
    private QualityVideo qualityVideo = QualityVideo.P480;
    private Task<Void> currentTask;
    private final CheckBox openFolderCheckBox;
    private final VideoInfoService videoInfoService = new VideoInfoService();
    private final ToolUpdateService toolUpdateService = new ToolUpdateService();
    private final ApplicationUpdateService applicationUpdateService = new ApplicationUpdateService();
    private final Label videoSizeLabel = new Label();
    private Task<String> sizeTask;
    private final Button updateButton = new Button("↻");

    public MainWindow() {
        this.root = new BorderPane();
        root.setPadding(new Insets(20));
        Label urlLabel = new Label("URL");
        this.urlField = new TextField();
        this.quality360Button = new ToggleButton("360p");
        this.quality480Button = new ToggleButton("480p");
        this.quality720Button = new ToggleButton("720p");
        this.quality1080Button = new ToggleButton("1080p");
        this.quality1440Button = new ToggleButton("1440p");
        this.quality2160Button = new ToggleButton("2160p");
        ToggleGroup toggleGroup = new ToggleGroup();
        quality360Button.setToggleGroup(toggleGroup);
        quality480Button.setToggleGroup(toggleGroup);
        quality720Button.setToggleGroup(toggleGroup);
        quality1080Button.setToggleGroup(toggleGroup);
        quality1440Button.setToggleGroup(toggleGroup);
        quality2160Button.setToggleGroup(toggleGroup);
        quality480Button.setSelected(true);
        Label savePathLabel = new Label("Save folder");
        this.savePathField = new TextField();
        this.chooseFolderButton = new Button("Choose");
        this.downloadButton = new Button("Download");
        this.cancelButton = new Button("Cancel");
        this.progressBar = new ProgressBar(0);
        progressBar.setMaxWidth(Double.MAX_VALUE);
        this.downloadInfoLabel = new Label();
        downloadInfoLabel.setWrapText(true);
        this.openFolderCheckBox = new CheckBox("Open folder");

        HBox qualityHBox = new HBox(10);
        qualityHBox.getChildren().addAll(
                quality360Button,
                quality480Button,
                quality720Button,
                quality1080Button,
                quality1440Button,
                quality2160Button
        );

        HBox savePathHBox = new HBox(20);
        savePathHBox.getChildren().addAll(
                savePathLabel,
                savePathField,
                chooseFolderButton,
                openFolderCheckBox
        );

        HBox.setHgrow(savePathField, Priority.ALWAYS);
        savePathField.setMaxWidth(Double.MAX_VALUE);

        HBox buttonsBox = new HBox();
        buttonsBox.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        buttonsBox.setSpacing(15);
        buttonsBox.getChildren().addAll(
                downloadButton,
                videoSizeLabel,
                spacer,
                cancelButton,
                updateButton
        );

        VBox vBox = new VBox(15);
        vBox.getChildren().addAll(
                urlLabel,
                urlField,
                qualityHBox,
                savePathHBox,
                buttonsBox,
                progressBar,
                downloadInfoLabel
        );

        root.setCenter(vBox);

        initialize();
    }

    public Parent getRoot() {
        return root;
    }

    public String getUrl() {
        return urlField.getText();
    }

    public String getSavePath() {
        return savePathField.getText();
    }

    public QualityVideo getQualityVideo() {
        return qualityVideo;
    }

    public boolean isInstallingUpdate() {
        return installingUpdate;
    }

    private void updateVideoSize() {

        if (sizeTask != null) {
            sizeTask.cancel();
            sizeTask = null;
        }

        if (getUrl().isBlank()) {
            videoSizeLabel.setText("");
            return;
        }

        videoSizeLabel.setText("Checking size...");

        Task<String> task = videoInfoService.checkSize(
                getUrl(),
                getQualityVideo()
        );

        sizeTask = task;

        task.setOnSucceeded(event -> {
            if (sizeTask == task) {
                videoSizeLabel.setText(task.getValue());
            }
            showPendingUpdate();
        });

        task.setOnFailed(event -> {
            if (sizeTask == task) {
                videoSizeLabel.setText("Size unavailable");
                task.getException().printStackTrace();
            }
            showPendingUpdate();
        });
        task.setOnCancelled(event -> showPendingUpdate());
        showPendingUpdate();
        task.setOnCancelled(event -> showPendingUpdate());
        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.setName("yt-dlp - size check");
        thread.start();
    }

    private void initialize() {
        savePathField.setText(SettingsService.getLastFolder());
        PauseTransition urlPause = new PauseTransition(Duration.millis(400));

        urlField.textProperty().addListener((observable, oldValue, newValue) -> {
            urlPause.stop();
            urlPause.setOnFinished(event -> updateVideoSize());
            urlPause.playFromStart();
        });
        urlField.textProperty().addListener(
                (observable, oldValue, newValue) -> {
                    if (!newValue.isBlank()) {
                        urlField.setStyle("");
                    }
                });
        savePathField.textProperty().addListener(
                (observable, oldValue, newValue) -> {
                    if (!newValue.isBlank()) {
                        savePathField.setStyle("");
                    }
                }
        );

        initializeChooseFolderButton();
        initializeQualityButtons();
        initializeDownloadButton();
        initializeCancelButton();
        openFolderCheckBox.setSelected(SettingsService.isOpenFolderAfterDownload());
        openFolderCheckBox
                .selectedProperty()
                .addListener((observable, oldValue, newValue)
                        -> SettingsService.saveOpenFolderAfterDownload(newValue));
        updateButton.setTooltip(new Tooltip("Check for yt-dlp updates"));
        updateButton.setFocusTraversable(false);
        updateButton.setOnAction(event -> checkForUpdates(true));
    }

    public void checkForUpdates(boolean manual) {

        if (checkingUpdates || installingUpdate || pendingUpdate != null
                || (manual && currentTask != null)) {
            return;
        }

        checkingUpdates = true;
        refreshUpdateButton();

        Task<UpdateInfo> task = new Task<>() {
            @Override
            protected UpdateInfo call() throws Exception {
                return toolUpdateService.checkForUpdates();
            }
        };

        task.setOnSucceeded(event -> {
            checkingUpdates = false;

            UpdateInfo info = task.getValue();

            if (info.updateAvailable()) {
                pendingUpdate = info;
                showPendingUpdate();
            } else if (manual) {
                UpdateDialog.showMessage(
                        root.getScene().getWindow(),
                        Alert.AlertType.INFORMATION,
                        "No updates available",
                        "Your yt-dlp version is up to date."
                );
            }

            refreshUpdateButton();
        });

        task.setOnFailed(event -> {
            checkingUpdates = false;
            refreshUpdateButton();

            task.getException().printStackTrace();

            if (manual) {
                UpdateDialog.showMessage(
                        root.getScene().getWindow(),
                        Alert.AlertType.WARNING,
                        "Update check failed",
                        "Could not check for updates. Please check your internet connection."
                );
            }
        });

        Thread thread = new Thread(task, "yt-dlp-update-check");
        thread.setDaemon(true);
        thread.start();
    }
    public void checkForApplicationUpdates() {

        Task<ReleaseInfo> task = new Task<>() {
            @Override
            protected ReleaseInfo call() throws Exception {
                return applicationUpdateService.checkForUpdates();
            }
        };

        task.setOnSucceeded(event -> {
            ReleaseInfo info = task.getValue();

            if (info.updateAvailable()) {
                boolean viewRelease = UpdateDialog.confirmApplicationUpdate(
                        root.getScene().getWindow(),
                        info
                );

                if (viewRelease) {
                    try {
                        Desktop.getDesktop().browse(info.releaseUrl());
                    } catch (IOException | UnsupportedOperationException e) {
                        e.printStackTrace();

                        UpdateDialog.showMessage(
                                root.getScene().getWindow(),
                                Alert.AlertType.ERROR,
                                "Cannot open browser",
                                "Release page: " + info.releaseUrl()
                        );
                    }
                }
            }

            checkForUpdates(false);
        });

        task.setOnFailed(event -> {
            task.getException().printStackTrace();
            checkForUpdates(false);
        });

        Thread thread = new Thread(task, "application-update-check");
        thread.setDaemon(true);
        thread.start();
    }

    private void refreshUpdateButton() {
        updateButton.setDisable(
                checkingUpdates
                        || installingUpdate
                        || pendingUpdate != null
                        || currentTask != null
        );
    }

    private void showPendingUpdate() {

        if (pendingUpdate == null
                || checkingUpdates
                || installingUpdate
                || currentTask != null
                || (sizeTask != null && !sizeTask.isDone())) {
            return;
        }

        UpdateInfo info = pendingUpdate;
        pendingUpdate = null;

        if (UpdateDialog.confirmUpdate(
                root.getScene().getWindow(),
                info
        )) {
            installUpdate(info);
        }

        refreshUpdateButton();
    }

    private void installUpdate(UpdateInfo info) {
        installingUpdate = true;
        refreshUpdateButton();

        Stage progressStage = UpdateDialog.showProgress(
                root.getScene().getWindow()
        );

        Task<String> task = new Task<>() {
            @Override
            protected String call() throws Exception {
                return toolUpdateService.update();
            }
        };

        task.setOnSucceeded(event -> {
            progressStage.close();
            installingUpdate = false;
            refreshUpdateButton();

            String installedVersion = task.getValue();

            boolean stillOutdated = new UpdateInfo(
                    installedVersion,
                    info.latestVersion(),
                    info.downloadSize()
            ).updateAvailable();

            if (stillOutdated) {
                UpdateDialog.showMessage(
                        root.getScene().getWindow(),
                        Alert.AlertType.WARNING,
                        "Update incomplete",
                        "The installed version is still older than the available release."
                );
            } else {
                UpdateDialog.showMessage(
                        root.getScene().getWindow(),
                        Alert.AlertType.INFORMATION,
                        "Update completed",
                        "yt-dlp has been updated to version " + installedVersion
                );
            }

            if (!getUrl().isBlank()) {
                updateVideoSize();
            }
        });

        task.setOnFailed(event -> {
            progressStage.close();
            installingUpdate = false;
            refreshUpdateButton();

            task.getException().printStackTrace();
            UpdateDialog.showMessage(
                    root.getScene().getWindow(),
                    Alert.AlertType.ERROR,
                    "Update failed",
                    "Could not update yt-dlp:\n" + task.getException().getMessage()
            );
        });

        Thread thread = new Thread(task, "yt-dlp-update");
        thread.setDaemon(true);
        thread.start();
    }


    private void initializeQualityButtons() {
        quality360Button.setOnAction(event -> {
            qualityVideo = QualityVideo.P360;
            updateVideoSize();
        });

        quality480Button.setOnAction(event -> {
            qualityVideo = QualityVideo.P480;
            updateVideoSize();
        });

        quality720Button.setOnAction(event -> {
            qualityVideo = QualityVideo.P720;
            updateVideoSize();
        });

        quality1080Button.setOnAction(event -> {
            qualityVideo = QualityVideo.P1080;
            updateVideoSize();
        });

        quality1440Button.setOnAction(event -> {
            qualityVideo = QualityVideo.P1440;
            updateVideoSize();
        });

        quality2160Button.setOnAction(event -> {
            qualityVideo = QualityVideo.P2160;
            updateVideoSize();
        });
    }

    private void initializeChooseFolderButton() {
        chooseFolderButton.setOnAction(event -> {
            DirectoryChooser directoryChooser = new DirectoryChooser();
            directoryChooser.setInitialDirectory(new File(SettingsService.getLastFolder())); // стартовая папка
            File selectedDirectory = directoryChooser.showDialog(root.getScene().getWindow());//окно + выбор

            if (selectedDirectory != null) {
                savePathField.setText(selectedDirectory.getAbsolutePath());
                SettingsService.saveLastFolder(selectedDirectory.getAbsolutePath());
            }
        });
    }

    private void initializeDownloadButton() {
        downloadButton.setOnAction(event -> {

            if (getUrl().isBlank()) {
                urlField.setStyle("-fx-border-color: red;");
                return;
            }
            if (getSavePath().isBlank()) {
                savePathField.setStyle("-fx-border-color: red;");
                return;
            }
            if (sizeTask != null) {
                sizeTask.cancel();
                sizeTask = null;
            }

            lockInterface();

            currentTask = downloaderService.download(
                    getUrl(),
                    getSavePath(),
                    getQualityVideo()
            );
            downloadInfoLabel.textProperty().bind(currentTask.messageProperty()); // для доп информации
            progressBar.progressProperty().bind(currentTask.progressProperty());

            currentTask.setOnSucceeded(e -> {
                downloadInfoLabel.textProperty().unbind();
                downloadInfoLabel.setText("Download complete.");

                if (openFolderCheckBox.isSelected()) {
                    try {
                        Desktop.getDesktop().open(new File(getSavePath()));
                    } catch (IOException ex) {
                        ex.printStackTrace();
                    }
                }

                unlockInterface();
            });
            currentTask.setOnFailed(e -> {
                downloadInfoLabel.textProperty().unbind();

                Throwable exception = currentTask.getException();
                String message = exception.getMessage();

                downloadInfoLabel.setText(
                        message == null || message.isBlank()
                                ? "Download error"
                                : "Download error: " + message
                );

                unlockInterface();
            });
            currentTask.setOnCancelled(e -> {
                downloadInfoLabel.textProperty().unbind();
                downloadInfoLabel.setText("Download cancelled.");
                unlockInterface();
            });

            Thread thread = new Thread(currentTask);
            thread.setName("yt-dlp - download thread");
            thread.setDaemon(true);
            thread.start();
        });
    }

    private void initializeCancelButton() {
        cancelButton.setOnAction(event -> {
            if (currentTask != null) {
                currentTask.cancel();
            }
            try {
                downloaderService.cancelDownload();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException(e);
            }
        });
    }

    private void lockInterface() {
        downloadButton.setDisable(true);
        chooseFolderButton.setDisable(true);
        urlField.setDisable(true);
        savePathField.setDisable(true);
        quality360Button.setDisable(true);
        quality480Button.setDisable(true);
        quality720Button.setDisable(true);
        quality1080Button.setDisable(true);
        quality1440Button.setDisable(true);
        quality2160Button.setDisable(true);
        cancelButton.setDisable(false);

    }

    private void unlockInterface() {
        downloadButton.setDisable(false);
        chooseFolderButton.setDisable(false);
        urlField.setDisable(false);
        savePathField.setDisable(false);
        quality360Button.setDisable(false);
        quality480Button.setDisable(false);
        quality720Button.setDisable(false);
        quality1080Button.setDisable(false);
        quality1440Button.setDisable(false);
        quality2160Button.setDisable(false);
        cancelButton.setDisable(true);
        progressBar.progressProperty().unbind();
        progressBar.setProgress(0);
        currentTask = null; // чтобы не оставалась ссылка на старую задачу
        refreshUpdateButton();
        showPendingUpdate();

    }

}