package guiViewer;

import static org.junit.jupiter.api.Assertions.*;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import database.LessonsLearnedHelper;
import entityClasses.LessonsLearned;
import entityClasses.LessonsLearnedList;

/*******
 * <p> Title: ModelViewerHomeTest Class. </p>
 * 
 * <p> Description: JUnit 5 unit and integration tests for ModelViewerHome, covering
 * database lesson loading and keyword-based filtering by lesson title and experience
 * description. </p>
 * 
 * @author Lane Gebbie
 * 
 * @version 1.00		2026-11-28 Initial version
 *  
 */
public class ModelViewerHomeTest {

	private static final String TEST_AUTHOR_PREFIX = "junit_viewer_test_";
	private List<Integer> insertedLessonIds;

	/**********
	 * <p> Method: setUp() </p>
	 * 
	 * <p> Description: Initializes test tracking state and ensures the lessons_learned
	 * table exists before each test runs. </p>
	 */
	@BeforeEach
	void setUp() {
		insertedLessonIds = new ArrayList<>();
		LessonsLearnedHelper.initializeTable();
	}

	/**********
	 * <p> Method: tearDown() </p>
	 * 
	 * <p> Description: Removes any lesson records created during a test so database state
	 * does not leak across test executions. </p>
	 * 
	 * @throws SQLException if deleting test records fails
	 */
	@AfterEach
	void tearDown() throws SQLException {
		if (insertedLessonIds.isEmpty()) {
			return;
		}
		String sql = "DELETE FROM lessons_learned WHERE id = ?";
		try (Connection conn = LessonsLearnedHelper.getConnection();
				PreparedStatement pstmt = conn.prepareStatement(sql)) {
			for (int id : insertedLessonIds) {
				pstmt.setInt(1, id);
				pstmt.executeUpdate();
			}
		}
	}

	/**********
	 * <p> Method: insertTestLesson(String authorId, String title, String description, double hours, String effort) </p>
	 * 
	 * <p> Description: Helper that inserts a lesson via LessonsLearnedHelper and records its
	 * generated ID for cleanup. </p>
	 * 
	 * @param authorId the author username for the test lesson
	 * @param title the lesson title
	 * @param description the experience description
	 * @param hours hours spent on the lesson
	 * @param effort effort metric string
	 * @return the newly inserted LessonsLearned object with its database ID populated
	 */
	private LessonsLearned insertTestLesson(String authorId, String title, String description,
			double hours, String effort) {
		LessonsLearned lesson = new LessonsLearned(authorId, title);
		lesson.setExperienceDescription(description);
		lesson.setHoursSpent(hours);
		lesson.setEffortUsed(effort);

		assertTrue(LessonsLearnedHelper.createLesson(lesson), "Test lesson should insert cleanly");
		int assignedId = LessonsLearnedHelper.getHighestLessonId();
		lesson.setId(assignedId);
		insertedLessonIds.add(assignedId);
		return lesson;
	}

	/**********
	 * <p> Method: testLoadAllLessonsIncludesLessonsFromMultipleAuthors() </p>
	 * 
	 * <p> Description: Verifies that ModelViewerHome.loadAllLessons() retrieves lessons
	 * created by different authors and preserves field values. </p>
	 */
	@Test
	void testLoadAllLessonsIncludesLessonsFromMultipleAuthors() {
		LessonsLearned first = insertTestLesson(
				TEST_AUTHOR_PREFIX + "authorA",
				"Database Indexing Basics",
				"Learned how B-tree indexes affect query speed.",
				3.5,
				"Medium");
		LessonsLearned second = insertTestLesson(
				TEST_AUTHOR_PREFIX + "authorB",
				"Git Branching Workflow",
				"Avoided merge conflicts using feature branches.",
				2.0,
				"Low");

		LessonsLearnedList loaded = ModelViewerHome.loadAllLessons();
		assertNotNull(loaded);

		boolean foundFirst = false;
		boolean foundSecond = false;
		for (LessonsLearned item : loaded.getLessonsList()) {
			if (item.getId() == first.getId()) {
				foundFirst = true;
				assertEquals("Database Indexing Basics", item.getLessonTitle());
				assertEquals("Learned how B-tree indexes affect query speed.", item.getExperienceDescription());
				assertEquals(3.5, item.getHoursSpent(), 0.001);
				assertEquals("Medium", item.getEffortUsed());
			} else if (item.getId() == second.getId()) {
				foundSecond = true;
				assertEquals("Git Branching Workflow", item.getLessonTitle());
			}
		}

		assertTrue(foundFirst, "Expected first test lesson to be loaded");
		assertTrue(foundSecond, "Expected second test lesson from another author to be loaded");
	}

	/**********
	 * <p> Method: testFilterLessonsMatchesTitleAndDescriptionCaseInsensitively() </p>
	 * 
	 * <p> Description: Verifies that filterLessons() matches keywords in either the
	 * lesson title or experience description regardless of letter casing. </p>
	 */
	@Test
	void testFilterLessonsMatchesTitleAndDescriptionCaseInsensitively() {
		LessonsLearnedList sampleList = new LessonsLearnedList();

		LessonsLearned titleMatch = new LessonsLearned("alice", "SQL Injection Prevention");
		titleMatch.setExperienceDescription("Used parameterized queries.");
		sampleList.addLesson(titleMatch);

		LessonsLearned descMatch = new LessonsLearned("bob", "API Error Handling");
		descMatch.setExperienceDescription("Caught sql timeout exceptions gracefully.");
		sampleList.addLesson(descMatch);

		LessonsLearned nonMatch = new LessonsLearned("carol", "UI Layout Spacing");
		nonMatch.setExperienceDescription("Aligned buttons along the bottom bar.");
		sampleList.addLesson(nonMatch);

		LessonsLearnedList matches = ModelViewerHome.filterLessons(sampleList, "sQl");
		assertEquals(2, matches.getSize());
		assertTrue(matches.getLessonsList().contains(titleMatch));
		assertTrue(matches.getLessonsList().contains(descMatch));
		assertFalse(matches.getLessonsList().contains(nonMatch));
	}

	/**********
	 * <p> Method: testFilterLessonsBlankOrNullKeywordReturnsFullList() </p>
	 * 
	 * <p> Description: Verifies that blank, whitespace-only, or null keywords return all
	 * lessons in the provided list. </p>
	 */
	@Test
	void testFilterLessonsBlankOrNullKeywordReturnsFullList() {
		LessonsLearnedList sampleList = new LessonsLearnedList();
		sampleList.addLesson(new LessonsLearned("u1", "Lesson One"));
		sampleList.addLesson(new LessonsLearned("u2", "Lesson Two"));

		assertEquals(2, ModelViewerHome.filterLessons(sampleList, "").getSize());
		assertEquals(2, ModelViewerHome.filterLessons(sampleList, "   ").getSize());
		assertEquals(2, ModelViewerHome.filterLessons(sampleList, null).getSize());
	}

	/**********
	 * <p> Method: testFilterLessonsWithNullSourceReturnsEmptyList() </p>
	 * 
	 * <p> Description: Verifies that passing a null LessonsLearnedList to filterLessons()
	 * safely returns an empty LessonsLearnedList rather than throwing an exception. </p>
	 */
	@Test
	void testFilterLessonsWithNullSourceReturnsEmptyList() {
		LessonsLearnedList result = ModelViewerHome.filterLessons(null, "anything");
		assertNotNull(result);
		assertEquals(0, result.getSize());
	}

	/**********
	 * <p> Method: testFilterLessonsWithNoMatchesReturnsEmptyList() </p>
	 * 
	 * <p> Description: Verifies that searching for a keyword absent from all titles and
	 * descriptions yields an empty result list. </p>
	 */
	@Test
	void testFilterLessonsWithNoMatchesReturnsEmptyList() {
		LessonsLearnedList sampleList = new LessonsLearnedList();
		LessonsLearned lesson = new LessonsLearned("u1", "Unit Testing");
		lesson.setExperienceDescription("Wrote assertions for edge cases.");
		sampleList.addLesson(lesson);

		LessonsLearnedList result = ModelViewerHome.filterLessons(sampleList, "nonexistentkeyword");
		assertNotNull(result);
		assertEquals(0, result.getSize());
	}
}