package guiTools;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/*******
 * <p> Title: AIClientTest Class. </p>
 *
 * <p> Description: JUnit tests for AIClient, the single place through which the application talks
 * to the Groq AI service.
 *
 * These tests deliberately check only the behaviour that does not require the service.  A test
 * that sent a real request would need a network connection and a valid key, would cost part of
 * the team's free allowance on every run, and would fail for reasons that have nothing to do
 * with the code, so it would stop telling anyone anything useful.  What can be checked here is
 * the part that protects the rest of the application: that a request which cannot succeed is
 * refused before it is sent, and that a failure is always reported as a failure rather than
 * being passed back as though it were an answer from the AI.
 *
 * The behaviour that does need the service is covered by a manual test, described in
 * Manual Tests.pdf.</p>
 *
 * <p> Copyright: Beck 2026 </p>
 *
 * @author Beck
 *
 * @version 1.00		2026-11-28 Initial version
 *
 */

class AIClientTest {

	/*******
	 * <p> Method: void testBlankInstructionRefused() </p>
	 *
	 * <p> Description: Validates AIClient.ask.  A request with no instruction has nothing to
	 *		tell the service to do, so it must be refused rather than sent.</p>
	 *
	 */
	@Test
	void testBlankInstructionRefused() {
		assertTrue(AIClient.isError(AIClient.ask(null, "some lesson text")),
				"A null instruction should be refused");
		assertTrue(AIClient.isError(AIClient.ask("   ", "some lesson text")),
				"An instruction of only spaces should be refused");
	}


	/*******
	 * <p> Method: void testBlankInputRefused() </p>
	 *
	 * <p> Description: Validates AIClient.ask.  A curator who asks for suggestions on an empty
	 *		lesson must be told there is nothing to work with, rather than the application
	 *		spending a request to be told the same thing by the service.</p>
	 *
	 */
	@Test
	void testBlankInputRefused() {
		assertTrue(AIClient.isError(AIClient.ask("Suggest search terms", null)),
				"A null input should be refused");
		assertTrue(AIClient.isError(AIClient.ask("Suggest search terms", "")),
				"An empty input should be refused");
	}


	/*******
	 * <p> Method: void testRefusalIsNotMistakenForAnAnswer() </p>
	 *
	 * <p> Description: Validates AIClient.ask and AIClient.isError together.  This is the test
	 *		that matters most: a caller must never show a failure message to a curator as though
	 *		the AI had suggested it.  A refused request must both begin with the error prefix and
	 *		be recognised by isError.</p>
	 *
	 */
	@Test
	void testRefusalIsNotMistakenForAnAnswer() {
		String reply = AIClient.ask("", "");

		assertTrue(reply.startsWith(AIClient.ERROR_PREFIX),
				"A refused request should be reported with the error prefix");
		assertTrue(AIClient.isError(reply),
				"isError should recognise a refused request");
	}


	/*******
	 * <p> Method: void testIsErrorAcceptsARealAnswer() </p>
	 *
	 * <p> Description: Validates AIClient.isError.  A reply that is not a failure must not be
	 *		treated as one, or a curator would never see any suggestion at all.  A null reply is
	 *		treated as a failure, because a caller that received one has nothing to show.</p>
	 *
	 */
	@Test
	void testIsErrorAcceptsARealAnswer() {
		assertFalse(AIClient.isError("classpath, module path, dependency error"),
				"An ordinary reply should not be reported as an error");
		assertTrue(AIClient.isError(null),
				"A null reply should be reported as an error");
	}
}