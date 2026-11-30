package database;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/*******
 * <p> Title: LessonSearchTermsTest Class. </p>
 *
 * <p> Description: JUnit tests for the search term methods of LessonsLearnedHelper, which support
 * the Curator epic for building a list of AI-assisted search terms so a viewer can find a lesson
 * whose wording differs from their own.
 *
 * Each test states the method it validates and the behaviour it expects of that method.  The
 * tests use the real H2 database rather than a stand-in, because what is being checked is that
 * the SQL is correct, and a stand-in would only confirm that the Java around it is.  They are
 * written against a lesson id far above any the application will assign, so a run cannot disturb
 * the lessons already in the database, and every test removes its own rows afterwards so the
 * tests can be run repeatedly and in any order.</p>
 *
 * <p> Copyright: Beck 2026 </p>
 *
 * @author Beck
 *
 * @version 1.00		2026-11-28 Initial version
 *
 */

class LessonSearchTermsTest {

	/** A lesson id far above anything the application assigns, so test rows cannot collide with
	 * real lessons.  No lesson row is created: the search terms table holds the lesson's id and
	 * does not require the lesson itself to exist, which is what lets these tests run without
	 * creating and deleting lessons as a side effect. */
	private static final int TEST_LESSON_ID = 999001;

	/** The username recorded as the curator who approved each test term */
	private static final String TEST_CURATOR = "testCurator";


	/*******
	 * <p> Method: void createTheTable() </p>
	 *
	 * <p> Description: Create the search terms table once before any test runs, so the tests do
	 *		not depend on the application having been started first.</p>
	 *
	 */
	@BeforeAll
	static void createTheTable() {
		LessonsLearnedHelper.initializeSearchTermsTable();
	}


	/*******
	 * <p> Method: void removeTestRows() </p>
	 *
	 * <p> Description: Remove every term this test class created, after each test.  Without this
	 *		a term left by one test would cause the duplicate check in another to behave
	 *		differently, and the tests would pass or fail depending on the order they ran in.</p>
	 *
	 */
	@AfterEach
	void removeTestRows() {
		LessonsLearnedHelper.removeAllSearchTermsForLesson(TEST_LESSON_ID);
	}


	/*******
	 * <p> Method: void testTableIsCreated() </p>
	 *
	 * <p> Description: Validates LessonsLearnedHelper.initializeSearchTermsTable.  Calling it a
	 *		second time must not fail, because the application calls it at every start and the
	 *		table will already exist on every start but the first.</p>
	 *
	 */
	@Test
	void testTableIsCreated() {
		LessonsLearnedHelper.initializeSearchTermsTable();

		// If the table exists, asking for a lesson's terms returns a list rather than failing
		List<String> terms = LessonsLearnedHelper.getSearchTermsForLesson(TEST_LESSON_ID);
		assertTrue(terms.isEmpty(), "A lesson with no terms should return an empty list");
	}


	/*******
	 * <p> Method: void testAddTerm() </p>
	 *
	 * <p> Description: Validates LessonsLearnedHelper.addSearchTerm.  An approved term must be
	 *		stored against its lesson and be readable afterwards.</p>
	 *
	 */
	@Test
	void testAddTerm() {
		boolean stored = LessonsLearnedHelper.addSearchTerm(
				TEST_LESSON_ID, "classpath", TEST_CURATOR, true);
		assertTrue(stored, "Adding a new term should report success");

		List<String> terms = LessonsLearnedHelper.getSearchTermsForLesson(TEST_LESSON_ID);
		assertEquals(1, terms.size(), "The lesson should hold exactly one term");
		assertEquals("classpath", terms.get(0), "The stored term should be the one added");
	}


	/*******
	 * <p> Method: void testTermIsStoredInLowerCase() </p>
	 *
	 * <p> Description: Validates LessonsLearnedHelper.addSearchTerm.  Terms are stored trimmed
	 *		and in lower case so a later search does not have to allow for however the curator
	 *		happened to capitalize them.</p>
	 *
	 */
	@Test
	void testTermIsStoredInLowerCase() {
		LessonsLearnedHelper.addSearchTerm(TEST_LESSON_ID, "  Module Path  ", TEST_CURATOR, false);

		List<String> terms = LessonsLearnedHelper.getSearchTermsForLesson(TEST_LESSON_ID);
		assertEquals("module path", terms.get(0),
				"The term should be stored trimmed and in lower case");
	}


	/*******
	 * <p> Method: void testBlankTermRefused() </p>
	 *
	 * <p> Description: Validates LessonsLearnedHelper.addSearchTerm.  A blank term would match
	 *		every search, so it must be refused before it reaches the database.</p>
	 *
	 */
	@Test
	void testBlankTermRefused() {
		assertFalse(LessonsLearnedHelper.addSearchTerm(TEST_LESSON_ID, "   ", TEST_CURATOR, false),
				"A term of only spaces should be refused");
		assertFalse(LessonsLearnedHelper.addSearchTerm(TEST_LESSON_ID, null, TEST_CURATOR, false),
				"A null term should be refused");

		assertTrue(LessonsLearnedHelper.getSearchTermsForLesson(TEST_LESSON_ID).isEmpty(),
				"No term should have been stored");
	}


	/*******
	 * <p> Method: void testOverlongTermRefused() </p>
	 *
	 * <p> Description: Validates LessonsLearnedHelper.addSearchTerm.  The term column holds 50
	 *		characters, so a longer term is reported as refused rather than being truncated or
	 *		raising a value-too-long exception out of H2.</p>
	 *
	 */
	@Test
	void testOverlongTermRefused() {
		String tooLong = "x".repeat(51);

		assertFalse(LessonsLearnedHelper.addSearchTerm(
				TEST_LESSON_ID, tooLong, TEST_CURATOR, false),
				"A term longer than the column should be refused");
		assertTrue(LessonsLearnedHelper.getSearchTermsForLesson(TEST_LESSON_ID).isEmpty(),
				"No term should have been stored");
	}


	/*******
	 * <p> Method: void testDuplicateTermRefused() </p>
	 *
	 * <p> Description: Validates LessonsLearnedHelper.addSearchTerm and
	 *		LessonsLearnedHelper.hasSearchTerm.  The AI may propose a term the curator approved
	 *		in an earlier session, so a term already held must be refused rather than stored
	 *		twice.  The duplicate is offered in different case to confirm the check is made
	 *		against the stored form.</p>
	 *
	 */
	@Test
	void testDuplicateTermRefused() {
		LessonsLearnedHelper.addSearchTerm(TEST_LESSON_ID, "dependency", TEST_CURATOR, true);

		assertTrue(LessonsLearnedHelper.hasSearchTerm(TEST_LESSON_ID, "dependency"),
				"The term should be reported as already held");
		assertFalse(LessonsLearnedHelper.addSearchTerm(
				TEST_LESSON_ID, "Dependency", TEST_CURATOR, true),
				"The same term in different case should be refused");

		assertEquals(1, LessonsLearnedHelper.getSearchTermsForLesson(TEST_LESSON_ID).size(),
				"The lesson should still hold only one term");
	}


	/*******
	 * <p> Method: void testGetTermsForLesson() </p>
	 *
	 * <p> Description: Validates LessonsLearnedHelper.getSearchTermsForLesson.  Every term
	 *		approved for a lesson must be returned, in the order they were approved, and terms
	 *		belonging to another lesson must not be.</p>
	 *
	 */
	@Test
	void testGetTermsForLesson() {
		LessonsLearnedHelper.addSearchTerm(TEST_LESSON_ID, "first", TEST_CURATOR, true);
		LessonsLearnedHelper.addSearchTerm(TEST_LESSON_ID, "second", TEST_CURATOR, true);
		LessonsLearnedHelper.addSearchTerm(TEST_LESSON_ID, "third", TEST_CURATOR, false);

		List<String> terms = LessonsLearnedHelper.getSearchTermsForLesson(TEST_LESSON_ID);

		assertEquals(3, terms.size(), "All three terms should be returned");
		assertEquals("first", terms.get(0), "Terms should be returned in the order approved");
		assertEquals("third", terms.get(2), "Terms should be returned in the order approved");

		// A different lesson must not see this lesson's terms
		assertTrue(LessonsLearnedHelper.getSearchTermsForLesson(TEST_LESSON_ID + 1).isEmpty(),
				"Another lesson should not hold these terms");
	}


	/*******
	 * <p> Method: void testRemoveTerm() </p>
	 *
	 * <p> Description: Validates LessonsLearnedHelper.removeSearchTerm.  A term the curator
	 *		withdraws must no longer be held, while the lesson's other terms remain.  Removing a
	 *		term the lesson does not hold must report that nothing was removed.</p>
	 *
	 */
	@Test
	void testRemoveTerm() {
		LessonsLearnedHelper.addSearchTerm(TEST_LESSON_ID, "keep", TEST_CURATOR, true);
		LessonsLearnedHelper.addSearchTerm(TEST_LESSON_ID, "withdraw", TEST_CURATOR, true);

		assertTrue(LessonsLearnedHelper.removeSearchTerm(TEST_LESSON_ID, "withdraw"),
				"Removing a held term should report success");

		List<String> terms = LessonsLearnedHelper.getSearchTermsForLesson(TEST_LESSON_ID);
		assertEquals(1, terms.size(), "Only the withdrawn term should have gone");
		assertEquals("keep", terms.get(0), "The remaining term should be the one not withdrawn");

		assertFalse(LessonsLearnedHelper.removeSearchTerm(TEST_LESSON_ID, "neverAdded"),
				"Removing a term the lesson does not hold should report that nothing was removed");
	}


	/*******
	 * <p> Method: void testTermsRemovedWithLesson() </p>
	 *
	 * <p> Description: Validates LessonsLearnedHelper.removeAllSearchTermsForLesson.  Terms are
	 *		held in a table of their own, so deleting a lesson would leave its terms behind with
	 *		no lesson to point at.  H2 reuses an id once the row holding it has gone, so a later
	 *		lesson could inherit them.  This method is what prevents that.</p>
	 *
	 */
	@Test
	void testTermsRemovedWithLesson() {
		LessonsLearnedHelper.addSearchTerm(TEST_LESSON_ID, "alpha", TEST_CURATOR, true);
		LessonsLearnedHelper.addSearchTerm(TEST_LESSON_ID, "beta", TEST_CURATOR, true);

		assertTrue(LessonsLearnedHelper.removeAllSearchTermsForLesson(TEST_LESSON_ID),
				"Removing a lesson's terms should report success");
		assertTrue(LessonsLearnedHelper.getSearchTermsForLesson(TEST_LESSON_ID).isEmpty(),
				"The lesson should hold no terms afterwards");

		assertFalse(LessonsLearnedHelper.removeAllSearchTermsForLesson(TEST_LESSON_ID),
				"A lesson with no terms should report that nothing was removed");
	}
}