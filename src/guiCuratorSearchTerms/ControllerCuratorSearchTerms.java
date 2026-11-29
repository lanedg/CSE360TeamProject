package guiCuratorSearchTerms;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import java.util.ArrayList;
import java.util.List;
import database.LessonsLearnedHelper;
import entityClasses.LessonsLearned;
import guiTools.AIClient;

/*******
 * <p> Title: ControllerCuratorSearchTerms Class. </p>
 *
 * <p> Description: The controller actions for the Curator Search Terms page.  It holds the rules
 * for which lesson is being worked on, asks the AI tool for proposals, and records the curator's
 * decisions through LessonsLearnedHelper.
 *
 * The class has been written assuming that the View or the Model are the only classes that can
 * invoke these methods, which is why each is declared "protected".</p>
 *
 * <p> Copyright: Beck 2026 </p>
 *
 * @author Beck
 *
 * @version 1.00		2026-11-28 Initial version
 *
 */

public class ControllerCuratorSearchTerms {

	/**
	 * Default constructor is not used.
	 */
	public ControllerCuratorSearchTerms() {
	}

	/** The lesson the curator is working on, or null when the prompt is showing */
	private static LessonsLearned theLesson = null;

	/** The instruction sent to the AI with every request from this page.  It is held here as a
	 * constant, separate from the lesson's text, because the instruction is written by this
	 * application and the lesson's text is written by a user.  Keeping them apart means a
	 * contributor cannot change what the AI is asked to do by typing instructions into a
	 * lesson. */
	private static final String AI_INSTRUCTION =
			"You help a librarian choose search keywords for a lessons-learned article. " +
			"Read the article and suggest up to eight short search terms that someone might " +
			"type when looking for it, favouring words that do NOT already appear in the text. " +
			"Reply with the terms only, one per line, no numbering and no explanation.";


	/**********
	 * <p> Method: doSelectLesson() </p>
	 *
	 * <p> Description: Respond to the curator choosing a lesson.  The lesson's text is shown so
	 * the curator can judge the AI's proposals against it, the terms already approved are
	 * listed, and any proposals left over from the previous lesson are cleared so a term can
	 * never be attached to the wrong lesson.</p>
	 *
	 * <p> Validated by: Manual Tests.pdf (MT-ST1) </p>
	 *
	 */
	protected static void doSelectLesson() {
		String entry = ViewCuratorSearchTerms.combobox_SelectLesson.getValue();
		int index = ViewCuratorSearchTerms.combobox_SelectLesson
				.getSelectionModel().getSelectedIndex();

		// Clearing the proposals here is what prevents a term suggested for one lesson being
		// accepted onto another after the curator changes the selection
		ViewCuratorSearchTerms.listview_Suggestions.setItems(
				FXCollections.observableArrayList(new ArrayList<String>()));

		// Entry 0 is the prompt, so any index at or below it means no lesson is chosen
		if (entry == null || index <= 0 || index > ViewCuratorSearchTerms.theLessons.size()) {
			theLesson = null;
			ViewCuratorSearchTerms.textarea_LessonText.setText("");
			ViewCuratorSearchTerms.listview_CurrentTerms.setItems(
					FXCollections.observableArrayList(new ArrayList<String>()));
			setStatus("");
			return;
		}

		// The drop-down was built from theLessons in order, after the prompt, so the lesson is
		// found by position rather than by parsing its id back out of the text
		theLesson = ViewCuratorSearchTerms.theLessons.get(index - 1);

		ViewCuratorSearchTerms.textarea_LessonText.setText(
				theLesson.getLessonTitle() + "\n\n" + theLesson.getExperienceDescription());

		refreshApprovedTerms();
		setStatus("");
	}


	/**********
	 * <p> Method: performSuggest() </p>
	 *
	 * <p> Description: Ask the AI tool to propose search terms for the chosen lesson.
	 *
	 * The request is made on a separate thread because it travels to a service over the network
	 * and can take several seconds.  Were it made on the JavaFX application thread, the whole
	 * window would be frozen for that time and would appear to have crashed.  The reply is
	 * returned to the application thread with Platform.runLater, because only that thread may
	 * change what is on the screen.  The button is disabled while the request is in flight so a
	 * curator who clicks twice does not spend two requests from the team's allowance.</p>
	 *
	 * <p> Validated by: Manual Tests.pdf (MT-ST2, MT-AI1) </p>
	 *
	 */
	protected static void performSuggest() {
		if (theLesson == null) {
			setStatus("Select a lesson first.");
			return;
		}

		ViewCuratorSearchTerms.button_SuggestTerms.setDisable(true);
		setStatus("Asking the AI for suggestions...");

		final String lessonText =
				theLesson.getLessonTitle() + "\n" + theLesson.getExperienceDescription();

		Thread.startVirtualThread(() -> {
			String reply = AIClient.ask(AI_INSTRUCTION, lessonText);

			Platform.runLater(() -> {
				ViewCuratorSearchTerms.button_SuggestTerms.setDisable(false);

				if (AIClient.isError(reply)) {
					// The failure is shown as it was reported, rather than as an empty list of
					// suggestions, so the curator can tell a broken connection from a lesson
					// the AI had nothing to add to
					setStatus(reply);
					return;
				}

				List<String> proposals = splitReply(reply);
				if (proposals.isEmpty()) {
					setStatus("The AI did not suggest any new terms for this lesson.");
					return;
				}

				ViewCuratorSearchTerms.listview_Suggestions.setItems(
						FXCollections.observableArrayList(proposals));
				setStatus("The AI suggested " + proposals.size() +
						" term(s). Accept the ones worth keeping.");
			});
		});
	}


	/**********
	 * <p> Method: List splitReply(String reply) </p>
	 *
	 * <p> Description: Turn the AI's reply into a list of terms.
	 *
	 * The instruction asks for one term per line, but a language model does not always obey
	 * exactly: it may separate terms with commas, number them, or introduce them with a bullet.
	 * Rather than rejecting a reply that is almost right, the reply is split on both newlines
	 * and commas and each piece is stripped of leading numbering and bullets.  Terms the lesson
	 * already carries are dropped here, so the curator is never asked to rule on a term that
	 * would be refused if accepted.</p>
	 *
	 * @param reply is the text the AI returned
	 *
	 * @return the terms worth offering to the curator
	 *
	 * <p> Validated by: Manual Tests.pdf (MT-ST2) </p>
	 *
	 */
	private static List<String> splitReply(String reply) {
		List<String> proposals = new ArrayList<String>();

		for (String piece : reply.split("[\\n,]")) {
			// Remove any leading numbering ("1.", "2)") or bullet the model added
			String term = piece.replaceAll("^[\\s\\-\\*\\u2022]*\\d*[\\.\\)]?\\s*", "")
					.trim().toLowerCase();

			if (term.isEmpty() || term.length() > 50) continue;
			if (proposals.contains(term)) continue;
			if (LessonsLearnedHelper.hasSearchTerm(theLesson.getId(), term)) continue;

			proposals.add(term);
		}
		return proposals;
	}


	/**********
	 * <p> Method: performAccept() </p>
	 *
	 * <p> Description: Attach the selected suggestion to the lesson.  A term is recorded as
	 * AI-suggested so it can later be told apart from one the curator typed, and it is removed
	 * from the proposals so it cannot be accepted twice.</p>
	 *
	 * <p> Validated by: LessonSearchTermsTest.testAddTerm and Manual Tests.pdf (MT-ST2) </p>
	 *
	 */
	protected static void performAccept() {
		if (theLesson == null) {
			setStatus("Select a lesson first.");
			return;
		}

		String term = ViewCuratorSearchTerms.listview_Suggestions
				.getSelectionModel().getSelectedItem();
		if (term == null) {
			setStatus("Select a suggestion to accept.");
			return;
		}

		if (LessonsLearnedHelper.addSearchTerm(
				theLesson.getId(), term, ViewCuratorSearchTerms.theUser.getUserName(), true)) {
			ViewCuratorSearchTerms.listview_Suggestions.getItems().remove(term);
			refreshApprovedTerms();
			setStatus("Added \"" + term + "\" to this lesson.");
		} else {
			setStatus("\"" + term + "\" could not be added. It may already be attached.");
		}
	}


	/**********
	 * <p> Method: performReject() </p>
	 *
	 * <p> Description: Discard the selected suggestion.  Nothing is written to the database: a
	 * rejected term was never attached, so there is nothing to remove.</p>
	 *
	 */
	protected static void performReject() {
		String term = ViewCuratorSearchTerms.listview_Suggestions
				.getSelectionModel().getSelectedItem();
		if (term == null) {
			setStatus("Select a suggestion to reject.");
			return;
		}

		ViewCuratorSearchTerms.listview_Suggestions.getItems().remove(term);
		setStatus("Rejected \"" + term + "\".");
	}


	/**********
	 * <p> Method: performAddTyped() </p>
	 *
	 * <p> Description: Attach a term the curator typed, for wording the AI did not propose.  It
	 * is recorded as not AI-suggested.</p>
	 *
	 * <p> Validated by: LessonSearchTermsTest.testAddTerm,
	 *		LessonSearchTermsTest.testBlankTermRefused </p>
	 *
	 */
	protected static void performAddTyped() {
		if (theLesson == null) {
			setStatus("Select a lesson first.");
			return;
		}

		String term = ViewCuratorSearchTerms.textfield_NewTerm.getText();

		// Length is checked here as well as in the helper, so the curator is told what is wrong
		// before the attempt rather than simply seeing it refused
		String lengthError = inputValidation.ValidateInputLength.checkInputLength(term);
		if (lengthError.length() != 0) {
			setStatus(lengthError);
			return;
		}

		if (LessonsLearnedHelper.addSearchTerm(
				theLesson.getId(), term, ViewCuratorSearchTerms.theUser.getUserName(), false)) {
			ViewCuratorSearchTerms.textfield_NewTerm.setText("");
			refreshApprovedTerms();
			setStatus("Added \"" + term.trim().toLowerCase() + "\" to this lesson.");
		} else {
			setStatus("That term could not be added. It may be blank, too long, or already " +
					"attached.");
		}
	}


	/**********
	 * <p> Method: performRemoveTerm() </p>
	 *
	 * <p> Description: Withdraw the selected approved term, so a term that proves unhelpful no
	 * longer causes the lesson to be returned by a search.</p>
	 *
	 * <p> Validated by: LessonSearchTermsTest.testRemoveTerm </p>
	 *
	 */
	protected static void performRemoveTerm() {
		if (theLesson == null) {
			setStatus("Select a lesson first.");
			return;
		}

		String term = ViewCuratorSearchTerms.listview_CurrentTerms
				.getSelectionModel().getSelectedItem();
		if (term == null) {
			setStatus("Select an approved term to remove.");
			return;
		}

		if (LessonsLearnedHelper.removeSearchTerm(theLesson.getId(), term)) {
			refreshApprovedTerms();
			setStatus("Removed \"" + term + "\" from this lesson.");
		} else {
			setStatus("\"" + term + "\" could not be removed.");
		}
	}


	/**********
	 * <p> Method: refreshApprovedTerms() </p>
	 *
	 * <p> Description: Re-read the lesson's approved terms from the database and show them.  The
	 * list is read back rather than adjusted in place, so what the curator sees is always what
	 * was actually stored.</p>
	 *
	 */
	private static void refreshApprovedTerms() {
		if (theLesson == null) return;

		List<String> terms = LessonsLearnedHelper.getSearchTermsForLesson(theLesson.getId());
		ViewCuratorSearchTerms.listview_CurrentTerms.setItems(
				FXCollections.observableArrayList(terms));
	}


	/**********
	 * <p> Method: setStatus(String message) </p>
	 *
	 * <p> Description: Report the outcome of an action on the page itself rather than in a
	 * pop-up, because a curator reviewing a list of suggestions one at a time would otherwise
	 * have to dismiss a dialog after every decision.</p>
	 *
	 * @param message is the text to show the curator
	 *
	 */
	private static void setStatus(String message) {
		ViewCuratorSearchTerms.label_Status.setText(message);
	}


	/**********
	 * <p> Method: performReturn() </p>
	 *
	 * <p> Description: Return the curator to the curator home page.</p>
	 *
	 */
	protected static void performReturn() {
		guiCuratorHome.ViewCuratorHome.displayCuratorHome(
				ViewCuratorSearchTerms.theStage, ViewCuratorSearchTerms.theUser);
	}


	/**********
	 * <p> Method: performLogout() </p>
	 *
	 * <p> Description: Log the curator out and return to the login page.</p>
	 *
	 */
	protected static void performLogout() {
		guiUserLogin.ViewUserLogin.displayUserLogin(ViewCuratorSearchTerms.theStage);
	}


	/**********
	 * <p> Method: performQuit() </p>
	 *
	 * <p> Description: Terminate the execution of the program.</p>
	 *
	 */
	protected static void performQuit() {
		System.exit(0);
	}
}