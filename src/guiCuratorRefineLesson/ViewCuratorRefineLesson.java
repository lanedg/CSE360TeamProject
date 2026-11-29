package guiCuratorRefineLesson;

import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.Pane;
import javafx.scene.shape.Line;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import java.util.ArrayList;
import database.LessonsLearnedHelper;
import entityClasses.LessonsLearned;
import entityClasses.User;

/*******
 * <p> Title: ViewCuratorRefineLesson Class. </p>
 *
 * <p> Description: The Java/FX-based page on which a curator uses an AI tool to improve the
 * wording of a lesson learned, so that others can understand it more easily.
 *
 * Lessons are often written quickly, by someone who has just solved a problem and still has all
 * the context in their head.  A reader months later has none of it.  This page asks an AI tool
 * to rewrite the description more clearly, shows the original and the suggestion side by side so
 * the curator can judge whether the meaning survived, and saves the new wording only when the
 * curator approves it.  The suggestion is editable before saving, so the final wording is always
 * the curator's and never the AI's unaltered output.
 *
 * A description that a curator has locked may not be changed, so the page reports the lock state
 * and disables the controls when the field is locked.</p>
 *
 * <p> Copyright: Beck 2026 </p>
 *
 * @author Beck
 *
 * @version 1.00		2026-11-28 Initial version
 *
 */

public class ViewCuratorRefineLesson {

	/*-*******************************************************************************************

	Attributes

	*/

	/** The width of the application window, taken from the main application class */
	private static double width = applicationMain.FoundationsMain.WINDOW_WIDTH;

	/** The height of the application window, taken from the main application class */
	private static double height = applicationMain.FoundationsMain.WINDOW_HEIGHT;

	// GUI Area 1: the page title, the current user, and the account update button

	/** The title shown at the top of the page */
	protected static Label label_PageTitle = new Label("Curator Refine Lesson Page");

	/** The line that states which user is currently logged in */
	protected static Label label_UserDetails = new Label();

	/** The button that takes this user to the account update page */
	protected static Button button_UpdateThisUser = new Button("Account Update");

	/** The separator that partitions the title area from the rest of the page */
	protected static Line line_Separator1 = new Line(20, 95, width-20, 95);

	// GUI Area 2: choosing a lesson and comparing the original with the suggestion

	/** The prompt that asks the curator to choose a lesson */
	protected static Label label_SelectLesson = new Label("Select a lesson:");

	/** The list of every lesson in the system, from which one is chosen */
	protected static ComboBox<String> combobox_SelectLesson = new ComboBox<String>();

	/** Reports whether the chosen lesson's description may be changed */
	protected static Label label_LockState = new Label();

	/** Heading for the lesson's wording as the contributor wrote it */
	protected static Label label_OriginalHeading = new Label("Original description");

	/** The lesson's wording as stored, shown read-only so the comparison stays honest */
	protected static TextArea textarea_Original = new TextArea();

	/** Heading for the wording the AI proposes */
	protected static Label label_SuggestedHeading = new Label("Suggested description");

	/** The AI's proposed wording, which the curator may edit before saving */
	protected static TextArea textarea_Suggested = new TextArea();

	/** Asks the AI tool to propose clearer wording for the chosen lesson */
	protected static Button button_Suggest = new Button("Suggest Improvements");

	/** Saves the suggested wording, as shown, over the lesson's description */
	protected static Button button_Accept = new Button("Accept");

	/** Discards the suggestion without changing the lesson */
	protected static Button button_Reject = new Button("Reject");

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
	private static ViewCuratorRefineLesson theView;

	/** The Stage that JavaFX has established for us */
	protected static Stage theStage;

	/** The Pane that holds all the GUI widgets */
	protected static Pane theRootPane;

	/** The current logged in User */
	protected static User theUser;

	/** The Scene each invocation populates */
	protected static Scene theRefineScene = null;

	/** Every lesson in the system, held so the Controller can match a chosen entry back to the
	 * lesson it names without querying the database again */
	protected static ArrayList<LessonsLearned> theLessons = new ArrayList<LessonsLearned>();

	/** The first entry of the lesson list is a prompt rather than a lesson */
	protected static final String SELECT_PROMPT = "<Select a Lesson>";


	/*-*******************************************************************************************

	Constructors

	*/

	/**********
	 * <p> Method: displayRefineLesson(Stage ps, User user) </p>
	 *
	 * <p> Description: The single entry point from outside this package to cause the Curator
	 * Refine Lesson page to be displayed.  It establishes the shared attributes, creates the
	 * singleton if this is the first use, refreshes the list of lessons because lessons may have
	 * changed since the page was last shown, and then displays the page.</p>
	 *
	 * @param ps specifies the JavaFX Stage to be used for this GUI and its methods
	 *
	 * @param user specifies the curator using the page
	 *
	 * <p> Validated by: Manual Tests.pdf (MT-RF1) </p>
	 *
	 */
	public static void displayRefineLesson(Stage ps, User user) {

		theStage = ps;
		theUser = user;

		if (theView == null) theView = new ViewCuratorRefineLesson();

		label_UserDetails.setText("User: " + theUser.getUserName());

		refreshLessonList();
		combobox_SelectLesson.getSelectionModel().select(0);
		ControllerCuratorRefineLesson.doSelectLesson();

		theStage.setTitle("CSE 360 Foundations: Curator Refine Lesson Page");
		theStage.setScene(theRefineScene);
		theStage.show();
	}


	/**********
	 * <p> Method: ViewCuratorRefineLesson() </p>
	 *
	 * <p> Description: Initializes every element of the graphical user interface: the position,
	 * size, font and event handler of each widget.  This is a singleton, so this work is done
	 * once and the changeable fields are filled in by displayRefineLesson on each use.</p>
	 *
	 */
	private ViewCuratorRefineLesson() {

		theRootPane = new Pane();
		theRefineScene = new Scene(theRootPane, width, height);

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
				(_, _, _) -> {ControllerCuratorRefineLesson.doSelectLesson();});

		setupLabelUI(label_LockState, "Arial", 14, width-40, Pos.BASELINE_LEFT, 20, 143);

		// The two descriptions sit side by side so the curator can compare them without
		// scrolling or switching between them, which is what makes it possible to judge whether
		// the suggestion kept the author's meaning
		setupLabelUI(label_OriginalHeading, "Arial", 15, 350, Pos.BASELINE_LEFT, 20, 173);
		textarea_Original.setEditable(false);
		textarea_Original.setWrapText(true);
		textarea_Original.setFont(Font.font("Arial", 13));
		textarea_Original.setLayoutX(20);
		textarea_Original.setLayoutY(198);
		textarea_Original.setPrefSize(350, 200);

		setupLabelUI(label_SuggestedHeading, "Arial", 15, 350, Pos.BASELINE_LEFT, 410, 173);
		textarea_Suggested.setWrapText(true);
		textarea_Suggested.setFont(Font.font("Arial", 13));
		textarea_Suggested.setLayoutX(410);
		textarea_Suggested.setLayoutY(198);
		textarea_Suggested.setPrefSize(350, 200);

		setupButtonUI(button_Suggest, "Dialog", 14, 220, Pos.CENTER, 20, 415);
		button_Suggest.setOnAction((_) -> {ControllerCuratorRefineLesson.performSuggest(); });

		setupButtonUI(button_Accept, "Dialog", 14, 150, Pos.CENTER, 410, 415);
		button_Accept.setOnAction((_) -> {ControllerCuratorRefineLesson.performAccept(); });

		setupButtonUI(button_Reject, "Dialog", 14, 150, Pos.CENTER, 580, 415);
		button_Reject.setOnAction((_) -> {ControllerCuratorRefineLesson.performReject(); });

		setupLabelUI(label_Status, "Arial", 14, width-40, Pos.BASELINE_LEFT, 20, 465);

		// GUI Area 3
		setupButtonUI(button_Return, "Dialog", 18, 210, Pos.CENTER, 20, 540);
		button_Return.setOnAction((_) -> {ControllerCuratorRefineLesson.performReturn(); });

		setupButtonUI(button_Logout, "Dialog", 18, 210, Pos.CENTER, 300, 540);
		button_Logout.setOnAction((_) -> {ControllerCuratorRefineLesson.performLogout(); });

		setupButtonUI(button_Quit, "Dialog", 18, 210, Pos.CENTER, 570, 540);
		button_Quit.setOnAction((_) -> {ControllerCuratorRefineLesson.performQuit(); });

		theRootPane.getChildren().addAll(
				label_PageTitle, label_UserDetails, button_UpdateThisUser, line_Separator1,
				label_SelectLesson, combobox_SelectLesson, label_LockState,
				label_OriginalHeading, textarea_Original,
				label_SuggestedHeading, textarea_Suggested,
				button_Suggest, button_Accept, button_Reject, label_Status,
				line_Separator4, button_Return, button_Logout, button_Quit);
	}


	/*-*******************************************************************************************

	Helper methods used to minimize the number of lines of code needed above

	*/

	/**********
	 * <p> Method: void refreshLessonList() </p>
	 *
	 * <p> Description: Fetch every lesson in the system and place it into the drop-down.  A
	 * curator works across all contributors' lessons, so getAllLessons is used rather than
	 * getLessonsForAuthor.  The lessons themselves are kept in theLessons so the Controller can
	 * recover the chosen lesson by its position rather than parsing its id out of the text.</p>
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