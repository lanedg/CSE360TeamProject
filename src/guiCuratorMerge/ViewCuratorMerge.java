package guiCuratorMerge;

import database.LessonsLearnedHelper;
import entityClasses.LessonsLearned;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import java.util.ArrayList;
import java.util.List;

/**
 * <p> Title: ViewCuratorMerge Class. </p>
 *
 * <p> Description: JavaFX window allowing a Curator to select two or more lessons,
 * merge their time and effort data into a statistical summary, toggle Contributor
 * visibility, and save the result to a target lesson. </p>
 *
 * <p> Validated by: Manual Tests.pdf (MT-1: Merge Time & Effort, MT-2: Visibility Toggle) </p>
 *
 * @author Koushik Sai Chintha
 */
public class ViewCuratorMerge {

	/**
	 * <p> Method: display </p>
	 * <p> Description: Opens the Curator Merge Time & Effort window. </p>
	 * <p> Validated by: Manual Tests.pdf (MT-1, MT-2) </p>
	 */
	public static void display() {
		Stage stage = new Stage();
		stage.setTitle("Curator - Merge Time & Effort Data");

		ObservableList<LessonsLearned> allLessons =
				FXCollections.observableArrayList(LessonsLearnedHelper.getAllLessons());

		Label selectLabel = new Label("1. Select 2 or more lessons to merge (Ctrl/Cmd + Click):");
		ListView<LessonsLearned> lessonListView = new ListView<>(allLessons);
		lessonListView.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
		lessonListView.setPrefHeight(160);
		// Custom cell factory avoids altering LessonsLearned.toString() for other team modules
		lessonListView.setCellFactory(lv -> new ListCell<>() {
			@Override
			protected void updateItem(LessonsLearned item, boolean empty) {
				super.updateItem(item, empty);
				setText(empty || item == null ? null
						: "ID " + item.getId() + " - " + item.getLessonTitle() + " (" + item.getHoursSpent() + " hrs)");
			}
		});

		Label targetLabel = new Label("2. Select target lesson to attach merged statistics:");
		ComboBox<LessonsLearned> targetComboBox = new ComboBox<>(allLessons);
		targetComboBox.setPrefWidth(400);
		targetComboBox.setConverter(new StringConverter<>() {
			@Override
			public String toString(LessonsLearned l) {
				return l == null ? "" : "ID " + l.getId() + " - " + l.getLessonTitle();
			}
			@Override
			public LessonsLearned fromString(String s) { return null; }
		});

		Button mergeButton = new Button("Merge Selected Lessons");
		TextArea statsArea = new TextArea();
		statsArea.setEditable(false);
		statsArea.setPrefHeight(140);
		statsArea.setPromptText("Merged statistical summary will appear here...");

		CheckBox visibleCheckBox = new CheckBox("Make merged statistics visible to Contributor");
		Button saveButton = new Button("Save Merged Data");
		Button closeButton = new Button("Close");

		mergeButton.setOnAction(e -> {
			List<LessonsLearned> selected = new ArrayList<>(lessonListView.getSelectionModel().getSelectedItems());
			try {
				String summary = ControllerCuratorMerge.performMerge(selected);
				statsArea.setText(summary);
			} catch (IllegalArgumentException ex) {
				showAlert(stage, Alert.AlertType.ERROR, "Merge Error", ex.getMessage());
			}
		});

		saveButton.setOnAction(e -> {
			LessonsLearned target = targetComboBox.getValue();
			String summary = statsArea.getText();
			if (target == null) {
				showAlert(stage, Alert.AlertType.ERROR, "Save Error", "Select a target lesson first.");
				return;
			}
			if (summary == null || summary.trim().isEmpty()) {
				showAlert(stage, Alert.AlertType.ERROR, "Save Error", "Run a merge before saving.");
				return;
			}
			boolean saved = ControllerCuratorMerge.saveMergedStats(target, summary, visibleCheckBox.isSelected());
			if (saved) {
				showAlert(stage, Alert.AlertType.INFORMATION, "Saved",
						"Merged statistics saved to Lesson ID " + target.getId() + ".");
			} else {
				showAlert(stage, Alert.AlertType.ERROR, "Database Error", "Failed to save merged statistics.");
			}
		});

		closeButton.setOnAction(e -> stage.close());

		HBox actionBar = new HBox(10, saveButton, closeButton);
		VBox root = new VBox(10, selectLabel, lessonListView, mergeButton,
				statsArea, targetLabel, targetComboBox, visibleCheckBox, actionBar);
		root.setPadding(new Insets(15));

		stage.setScene(new Scene(root, 520, 520));
		stage.show();
	}

	private static void showAlert(Stage owner, Alert.AlertType type, String title, String message) {
		Alert alert = new Alert(type);
		alert.initOwner(owner);
		alert.setTitle(title);
		alert.setHeaderText(null);
		alert.setContentText(message);
		alert.showAndWait();
	}
}