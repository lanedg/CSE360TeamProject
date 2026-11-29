package guiCuratorSearchTerms;

import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.Pane;
import javafx.scene.shape.Line;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import java.util.ArrayList;
import database.LessonsLearnedHelper;
import entityClasses.LessonsLearned;
import entityClasses.User;

/*******
 * <p> Title: ViewCuratorSearchTerms Class. </p>
 *
 * <p> Description: The Java/FX-based page on which a curator builds the list of search terms for
 * a lesson learned, with the help of an AI tool.
 *
 * This page exists because a viewer searching for a lesson rarely uses the same words as the
 * contributor who wrote it.  A lesson about a build failure might be searched for as a
 * "dependency error", a phrase that appears nowhere in the lesson.  The AI proposes alternative
 * wording, and the curator decides which of those proposals are worth attaching, so the terms a
 * lesson carries are always approved by a person rather than generated unchecked.
 *
 * The page is laid out in the three areas used by every other page in this application, and the
 * curator chooses a lesson from a drop-down rather than typing an identifier, so only a lesson
 * that exists can be selected.</p>
 *
 * <p> Copyright: Beck 2026 </p>
 *
 * @author Beck
 *
 * @version 1.00		2026-11-28 Initial version
 *
 */

public class ViewCuratorSearchTerms {

	/*-*******************************************************************************************

	Attributes

	*/

	/** The width of the application window, taken from the main application class */
	private static double width = applicationMain.FoundationsMain.WINDOW_WIDTH;

	/** The height of the application window, taken from the main application class */
	private static double height = applicationMain.FoundationsMain.WINDOW_HEIGHT;

	// GUI Area 1: the page title, the current user, and the account update button

	/** The title shown at the top of the page */
	protected static Label label_PageTitle = new Label("Curator Search Terms Page");

	/** The line that states which user is currently logged in */
	protected static Label label_UserDetails = new Label();

	/** The button that takes this user to the account update page */
	protected static Button button_UpdateThisUser = new Button("Account Update");

	/** The separator that partitions the title area from the rest of the page */
	protected static Line line_Separator1 = new Line(20, 95, width-20, 95);

	// GUI Area 2: choosing a lesson and working on its terms

	/** The prompt that asks the curator to choose a lesson */
	protected static Label label_SelectLesson = new Label("Select a lesson:");

	/** The list of every lesson in the system, from which one is chosen */
	protected static ComboBox<String> combobox_SelectLesson = new ComboBox<String>();

	/** Shows the chosen lesson's text, so the curator can judge the AI's proposals against it */
	protected static TextArea textarea_LessonText = new TextArea();

	/** Heading for the list of terms the lesson already carries */
	protected static Label label_CurrentHeading = new Label("Approved search terms");

	/** The terms already attached to the chosen lesson */
	protected static ListView<String> listview_CurrentTerms = new ListView<String>();

	/** Withdraws the term selected in the list of approved terms */
	protected static Button button_RemoveTerm = new Button("Remove Selected");

	/** Asks the AI tool to propose search terms for the chosen lesson */
	protected static Button button_SuggestTerms = new Button("Suggest Terms");

	/** Heading for the list of terms the AI has proposed */
	protected static Label label_SuggestedHeading = new Label("AI suggestions");

	/** The terms the AI has proposed and the curator has not yet ruled on */
	protected static ListView<String> listview_Suggestions = new ListView<String>();

	/** Attaches the selected suggestion to the lesson */
	protected static Button button_AcceptTerm = new Button("Accept");

	/** Discards the selected suggestion without attaching it */
	protected static Button button_RejectTerm = new Button("Reject");

	/** Where the curator types a term the AI did not propose */
	protected static TextField textfield_NewTerm = new TextField();

	/** Attaches the term the curator typed */
	protected static Button button_AddTerm = new Button("Add");

	/** Reports the outcome of the last action to the curator */
	protected static Label label_Status = new Label();

	/** The separator that partitions the page from the buttons at the bottom */
	protected static Line line_Separator4 = new Line(20, 525, width-20, 525);

	// GUI Area 3: returning, logging out and quitting

	/** The button that returns the curator to the curator home page */
	protected static Button button_Return = new Button("Return");

	/** The button that logs this user out and returns to the login page */
	protected static Button button_Logout = new Button("Logout");

	/** The button that terminates the application */
	protected static Button button_Quit = new Button("Quit");

	/** The singleton instance of this class, used to determine if instantiation is needed */
	private static ViewCuratorSearchTerms theView;

	/** The Stage that JavaFX has established for us */
	protected static Stage theStage;

	/** The Pane that holds all the GUI widgets */
	protected static Pane theRootPane;

	/** The current logged in User */
	protected static User theUser;

	/** The Scene each invocation populates */
	protected static Scene theSearchTermsScene = null;

	/** Every lesson in the system, held so the Controller can match a chosen entry back to the
	 * lesson it names without querying the database again */
	protected static ArrayList<LessonsLearned> theLessons = new ArrayList<LessonsLearned>();

	/** The first entry of the lesson list is a prompt rather than a lesson */
	protected static final String SELECT_PROMPT = "<Select a Lesson>";


	/*-*******************************************************************************************

	Constructors

	*/

	/**********
	 * <p> Method: displaySearchTerms(Stage ps, User user) </p>
	 *
	 * <p> Description: The single entry point from outside this package to cause the Curator
	 * Search Terms page to be displayed.  It establishes the shared attributes, creates the
	 * singleton if this is the first use, refreshes the list of lessons because lessons may have
	 * been added or removed since the page was last shown, and then displays the page.</p>
	 *
	 * @param ps specifies the JavaFX Stage to be used for this GUI and its methods
	 *
	 * @param user specifies the curator using the page
	 *
	 * <p> Validated by: Manual Tests.pdf (MT-ST1) </p>
	 *
	 */
	public static void displaySearchTerms(Stage ps, User user) {

		theStage = ps;
		theUser = user;

		if (theView == null) theView = new ViewCuratorSearchTerms();

		label_UserDetails.setText("User: " + theUser.getUserName());

		refreshLessonList();
		combobox_SelectLesson.getSelectionModel().select(0);
		ControllerCuratorSearchTerms.doSelectLesson();

		theStage.setTitle("CSE 360 Foundations: Curator Search Terms Page");
		theStage.setScene(theSearchTermsScene);
		theStage.show();
	}


	/**********
	 * <p> Method: ViewCuratorSearchTerms() </p>
	 *
	 * <p> Description: Initializes every element of the graphical user interface: the position,
	 * size, font and event handler of each widget.  This is a singleton, so this work is done
	 * once and the changeable fields are filled in by displaySearchTerms on each use.</p>
	 *
	 */
	private ViewCuratorSearchTerms() {

		theRootPane = new Pane();
		theSearchTermsScene = new Scene(theRootPane, width, height);

		// GUI Area 1
		setupLabelUI(label_PageTitle, "Arial", 28, width, Pos.CENTER, 0, 5);
		setupLabelUI(label_UserDetails, "Arial", 20, width, Pos.BASELINE_LEFT, 20, 55);

		setupButtonUI(button_UpdateThisUser, "Dialog", 18, 170, Pos.CENTER, 610, 45);
		button_UpdateThisUser.setOnAction((_) ->
			{guiUserUpdate.ViewUserUpdate.displayUserUpdate(theStage, theUser); });

		// GUI Area 2: choosing the lesson
		setupLabelUI(label_SelectLesson, "Arial", 16, 140, Pos.BASELINE_LEFT, 20, 110);

		setupComboBoxUI(combobox_SelectLesson, "Dialog", 14, 430, 160, 107);
		combobox_SelectLesson.getSelectionModel().selectedItemProperty().addListener(
				(_, _, _) -> {ControllerCuratorSearchTerms.doSelectLesson();});

		// The lesson's text is shown so the curator can judge the proposals against it.  It is
		// not editable here: changing a lesson's wording is a different curator task
		textarea_LessonText.setEditable(false);
		textarea_LessonText.setWrapText(true);
		textarea_LessonText.setFont(Font.font("Arial", 13));
		textarea_LessonText.setLayoutX(20);
		textarea_LessonText.setLayoutY(145);
		textarea_LessonText.setPrefSize(width-40, 70);

		// Approved terms, on the left
		setupLabelUI(label_CurrentHeading, "Arial", 15, 300, Pos.BASELINE_LEFT, 20, 225);
		listview_CurrentTerms.setLayoutX(20);
		listview_CurrentTerms.setLayoutY(250);
		listview_CurrentTerms.setPrefSize(350, 150);

		setupButtonUI(button_RemoveTerm, "Dialog", 14, 160, Pos.CENTER, 20, 410);
		button_RemoveTerm.setOnAction((_) -> {ControllerCuratorSearchTerms.performRemoveTerm(); });

		// AI suggestions, on the right
		setupLabelUI(label_SuggestedHeading, "Arial", 15, 300, Pos.BASELINE_LEFT, 410, 225);
		listview_Suggestions.setLayoutX(410);
		listview_Suggestions.setLayoutY(250);
		listview_Suggestions.setPrefSize(350, 150);

		setupButtonUI(button_SuggestTerms, "Dialog", 14, 160, Pos.CENTER, 600, 218);
		button_SuggestTerms.setOnAction((_) -> {ControllerCuratorSearchTerms.performSuggest(); });

		setupButtonUI(button_AcceptTerm, "Dialog", 14, 120, Pos.CENTER, 410, 410);
		button_AcceptTerm.setOnAction((_) -> {ControllerCuratorSearchTerms.performAccept(); });

		setupButtonUI(button_RejectTerm, "Dialog", 14, 120, Pos.CENTER, 545, 410);
		button_RejectTerm.setOnAction((_) -> {ControllerCuratorSearchTerms.performReject(); });

		// Adding a term the AI did not propose
		textfield_NewTerm.setFont(Font.font("Arial", 14));
		textfield_NewTerm.setPromptText("Add your own search term");
		textfield_NewTerm.setLayoutX(20);
		textfield_NewTerm.setLayoutY(450);
		textfield_NewTerm.setPrefWidth(350);

		setupButtonUI(button_AddTerm, "Dialog", 14, 120, Pos.CENTER, 385, 449);
		button_AddTerm.setOnAction((_) -> {ControllerCuratorSearchTerms.performAddTyped(); });

		setupLabelUI(label_Status, "Arial", 14, width-40, Pos.BASELINE_LEFT, 20, 490);

		// GUI Area 3
		setupButtonUI(button_Return, "Dialog", 18, 210, Pos.CENTER, 20, 540);
		button_Return.setOnAction((_) -> {ControllerCuratorSearchTerms.performReturn(); });

		setupButtonUI(button_Logout, "Dialog", 18, 210, Pos.CENTER, 300, 540);
		button_Logout.setOnAction((_) -> {ControllerCuratorSearchTerms.performLogout(); });

		setupButtonUI(button_Quit, "Dialog", 18, 210, Pos.CENTER, 570, 540);
		button_Quit.setOnAction((_) -> {ControllerCuratorSearchTerms.performQuit(); });

		theRootPane.getChildren().addAll(
				label_PageTitle, label_UserDetails, button_UpdateThisUser, line_Separator1,
				label_SelectLesson, combobox_SelectLesson, textarea_LessonText,
				label_CurrentHeading, listview_CurrentTerms, button_RemoveTerm,
				label_SuggestedHeading, listview_Suggestions, button_SuggestTerms,
				button_AcceptTerm, button_RejectTerm,
				textfield_NewTerm, button_AddTerm, label_Status,
				line_Separator4, button_Return, button_Logout, button_Quit);
	}


	/*-*******************************************************************************************

	Helper methods used to minimize the number of lines of code needed above

	*/

	/**********
	 * <p> Method: void refreshLessonList() </p>
	 *
	 * <p> Description: Fetch every lesson in the system and place it into the drop-down.  A
	 * curator works across all contributors' lessons, unlike a contributor who sees only their
	 * own, so getAllLessons is used here rather than getLessonsForAuthor.
	 *
	 * The drop-down holds Strings, so an entry is built as the lesson's id followed by its
	 * title.  The lessons themselves are kept in theLessons so the Controller can recover the
	 * chosen lesson by its position, which avoids parsing the id back out of the text.</p>
	 *
	 */
	protected static void refreshLessonList() {
		theLessons = LessonsLearnedHelper.getAllLessons();

		ArrayList<String> entries = new ArrayList<String>();
		entries.add(SELECT_PROMPT);
		for (LessonsLearned lesson : theLessons) {
			entries.add(lesson.getId() + " - " + lesson.getLessonTitle());
		}
		combobox_SelectLesson.setItems(FXCollections.observableArrayList(entries));
	}


	/**********
	 * Private local method to initialize the standard fields for a label
	 *
	 * @param l		The Label object to be initialized
	 * @param ff	The font to be used
	 * @param f		The size of the font to be used
	 * @param w		The width of the Label
	 * @param p		The alignment (e.g. left, centered, or right)
	 * @param x		The location from the left edge (x axis)
	 * @param y		The location from the top (y axis)
	 */
	private static void setupLabelUI(Label l, String ff, double f, double w, Pos p, double x,
			double y){
		l.setFont(Font.font(ff, f));
		l.setMinWidth(w);
		l.setAlignment(p);
		l.setLayoutX(x);
		l.setLayoutY(y);
	}


	/**********
	 * Private local method to initialize the standard fields for a button
	 *
	 * @param b		The Button object to be initialized
	 * @param ff	The font to be used
	 * @param f		The size of the font to be used
	 * @param w		The width of the Button
	 * @param p		The alignment (e.g. left, centered, or right)
	 * @param x		The location from the left edge (x axis)
	 * @param y		The location from the top (y axis)
	 */
	private static void setupButtonUI(Button b, String ff, double f, double w, Pos p, double x,
			double y){
		b.setFont(Font.font(ff, f));
		b.setMinWidth(w);
		b.setAlignment(p);
		b.setLayoutX(x);
		b.setLayoutY(y);
	}


	/**********
	 * Private local method to initialize the standard fields for a ComboBox
	 *
	 * @param c		The ComboBox object to be initialized
	 * @param ff	The font to be used
	 * @param f		The size of the font to be used
	 * @param w		The width of the ComboBox
	 * @param x		The location from the left edge (x axis)
	 * @param y		The location from the top (y axis)
	 */
	private static void setupComboBoxUI(ComboBox<String> c, String ff, double f, double w,
			double x, double y){
		c.setStyle("-fx-font: " + f + " " + ff + ";");
		c.setMinWidth(w);
		c.setLayoutX(x);
		c.setLayoutY(y);
	}
}