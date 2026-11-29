package guiCuratorMerge;

import database.LessonsLearnedHelper;
import entityClasses.LessonsLearned;
import java.util.List;

/**
 * <p> Title: ControllerCuratorMerge Class. </p>
 *
 * <p> Description: Connects ViewCuratorMerge actions to CuratorDataMerger
 * statistical calculations and LessonsLearnedHelper database persistence. </p>
 *
 * <p> Validated by: Manual Tests.pdf (MT-1: Merge Time & Effort, MT-2: Visibility Toggle) </p>
 *
 * @author Koushik Sai Chintha
 */
public class ControllerCuratorMerge {

	/**
	 * <p> Method: performMerge </p>
	 * <p> Description: Generates a formatted statistical summary from 2+ selected lessons. </p>
	 * <p> Validated by: MergedDataTest#testGenerateStatisticalSummary </p>
	 *
	 * @param selectedLessons list of 2+ lessons chosen by the Curator
	 * @return formatted statistical summary string
	 * @throws IllegalArgumentException if fewer than 2 lessons are selected
	 */
	public static String performMerge(List<LessonsLearned> selectedLessons) {
		return CuratorDataMerger.generateStatisticalSummary(selectedLessons);
	}

	/**
	 * <p> Method: saveMergedStats </p>
	 * <p> Description: Persists the merged statistical summary and Contributor visibility
	 * flag to the target lesson in the H2 database. </p>
	 * <p> Validated by: MergedDataTest#testSaveAndRetrieveMergedStats </p>
	 *
	 * @param targetLesson the lesson receiving the merged statistics
	 * @param summary the formatted statistical summary
	 * @param visibleToContributor true to show stats to the Contributor, false to hide
	 * @return true if the database update succeeded
	 */
	public static boolean saveMergedStats(LessonsLearned targetLesson, String summary, boolean visibleToContributor) {
		if (targetLesson == null || summary == null || summary.trim().isEmpty()) {
			return false;
		}
		return LessonsLearnedHelper.updateMergedStats(targetLesson.getId(), summary, visibleToContributor);
	}
}