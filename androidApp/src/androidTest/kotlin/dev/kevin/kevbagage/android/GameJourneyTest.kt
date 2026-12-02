package dev.kevin.kevbagage.android

import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.down
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.moveTo
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.up
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.kevin.kevbagage.domain.campaign.Campaign
import dev.kevin.kevbagage.domain.model.GameState
import dev.kevin.kevbagage.domain.model.Level
import dev.kevin.kevbagage.domain.model.Move
import dev.kevin.kevbagage.domain.model.MoveResult
import dev.kevin.kevbagage.domain.model.Placement
import dev.kevin.kevbagage.domain.model.Progress
import dev.kevin.kevbagage.domain.model.Status
import dev.kevin.kevbagage.domain.repository.ProgressRepository
import dev.kevin.kevbagage.domain.rules.Rules
import dev.kevin.kevbagage.domain.solver.Solver
import dev.kevin.kevbagage.domain.solver.Step
import dev.kevin.kit.i18n.AppLanguage
import dev.kevin.kit.i18n.LanguagePreference
import dev.kevin.kit.ui.AndroidStore
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import java.io.File

/**
 * Parcours complet sur un vrai Android : accueil, premier niveau gagné en glissant la valise, niveaux
 * suivants, refus expliqué, échec annulé, retour système (pause), reprise après fermeture, carnet et
 * réglages. Chaque pose attend la sauvegarde (en cas d'échec, le message dit l'attendu et l'observé).
 * Mesure le temps jusqu'au premier geste et prend une capture à chaque étape (récupérées par la CI).
 */
@RunWith(AndroidJUnit4::class)
class GameJourneyTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private var launchedAt = 0L

    @Before
    fun launch() {
        context
            .getSharedPreferences("kevbagage", 0)
            .edit()
            .clear()
            .commit()
        // La CI tourne en anglais : on fixe le français, langue des textes vérifiés.
        LanguagePreference(AndroidStore(context, "kevbagage")).select(AppLanguage.FRENCH)
        launchedAt = SystemClock.elapsedRealtime()
        scenario = ActivityScenario.launch(Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_FAST, true))
    }

    @After
    fun close() = scenario.close()

    private val progress: Progress
        get() =
            GlobalContext
                .get()
                .get<ProgressRepository>()
                .progress.value

    private fun ComposeTestRule.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    /** Attend qu'une condition tienne ; sinon échoue en disant ce qu'on attendait et ce qu'on a vu. */
    private fun <T> ComposeTestRule.await(
        what: String,
        expected: T,
        observe: () -> T,
    ) {
        val done = runCatching { waitUntil(TIMEOUT) { observe() == expected } }.isSuccess
        if (!done) fail("$what : attendu $expected, observé ${observe()}")
    }

    private fun ComposeTestRule.waitTag(tag: String) = await("élément « $tag » affiché", true) { exists(tag) }

    private fun ComposeTestRule.waitGone(tag: String) = await("élément « $tag » disparu", false) { exists(tag) }

    private fun ComposeTestRule.tap(tag: String) {
        waitTag(tag)
        // Un bouton au bas d'un écran qui défile doit d'abord être amené à l'écran.
        if (onAllNodes(hasTestTag(tag) and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithTag(tag).performScrollTo()
        }
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    private fun capture(name: String) {
        rule.waitForIdle()
        val shot: Bitmap = instrumentation.uiAutomation.takeScreenshot() ?: return
        val dir = File(context.getExternalFilesDir(null), "captures").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
    }

    private fun saved(): Int = progress.run?.moves?.size ?: 0

    /** Choisir le bagage, le tourner autant qu'il faut, toucher la case de sa première case ; attendre la sauvegarde. */
    private fun place(
        level: Level,
        step: Step,
    ) {
        val piece = level.pieces[step.pieceId]
        val target = piece.shape.rotated(step.at.rot)
        val turns = (0 until TURNS).first { piece.shape.rotated(piece.startRot + it) == target }
        val before = saved()
        repeat(turns + 1) { rule.tap("piece-${piece.id}") }
        val first = target.cells.first()
        rule.tap("case-${step.at.x + first.x}-${step.at.y + first.y}")
        rule.await("bagage ${piece.id} posé", true) { saved() == before + 1 || rule.exists("victoire") || rule.exists("echec") }
    }

    private fun win(number: Int) {
        val level = Campaign.level(number)
        Solver.solve(Rules.initial(level)).steps.forEach { place(level, it) }
        rule.waitTag("victoire")
        rule.await("niveau ouvert après le $number", number + 1) { progress.level }
    }

    private fun next() {
        rule.tap("suivant")
        rule.waitGone("victoire")
    }

    private fun losingLine(
        state: GameState,
        depth: Int,
    ): List<Step>? {
        if (state.status == Status.LOST) return emptyList()
        if (depth == 0 || state.status != Status.PLAYING) return null
        for (piece in state.level.pieces.filter { !state.isPlaced(it.id) }) {
            for (rot in piece.shape.distinctRotations) {
                for (cell in state.level.board.cells) {
                    val at = Placement(rot, cell.x, cell.y)
                    val next = (Rules.play(state, Move.Place(piece.id, at)) as? MoveResult.Moved)?.state ?: continue
                    losingLine(next, depth - 1)?.let { return listOf(Step(piece.id, at)) + it }
                }
            }
        }
        return null
    }

    /** Le geste du tutoriel : la valise saisie au trottoir et lâchée sur le coffre. */
    private fun dragValise() {
        rule.waitTag("piece-0")
        val board = rule.onNodeWithTag("plateau").fetchSemanticsNode().boundsInRoot
        val from =
            rule
                .onNodeWithTag("piece-0")
                .fetchSemanticsNode()
                .boundsInRoot.center
        val cell = rule.onNodeWithTag("case-3-2").fetchSemanticsNode().boundsInRoot
        val to = Offset(cell.left, cell.center.y)
        rule.onNodeWithTag("plateau").performTouchInput {
            down(from - board.topLeft)
            moveTo(Offset((from.x + to.x) / 2, (from.y + to.y) / 2) - board.topLeft)
            moveTo(to - board.topLeft)
            up()
        }
        rule.waitForIdle()
    }

    @Test
    fun deLAccueilAuSixiemeNiveau() {
        // Premier geste : accueil, un bouton, le plateau. Moins de dix secondes, deux écrans.
        rule.waitTag("ecran-accueil")
        capture("01-accueil")
        rule.tap("jouer")
        rule.waitTag("piece-0")
        val firstGesture = SystemClock.elapsedRealtime() - launchedAt
        assertTrue("Premier geste possible après $firstGesture ms", firstGesture < FIRST_GESTURE_MS)
        capture("02-niveau-1")
        dragValise()
        rule.waitTag("victoire")
        rule.await("niveau ouvert après le premier", 2) { progress.level }
        capture("03-victoire")
        next()

        // Niveau 2 : toucher une case sans bagage choisi l'explique.
        rule.tap("case-2-1")
        capture("04-refus")
        win(2)
        next()
        win(LAST_LESSON - 1)
        next()
        capture("05-niveau-4")
        win(LAST_LESSON)
        next()

        // Niveau 5 : échec, expliqué, annulé d'un toucher.
        val five = Campaign.level(LOSS_LEVEL)
        checkNotNull(losingLine(Rules.initial(five), LOSS_DEPTH)).forEach { place(five, it) }
        rule.waitTag("echec")
        capture("06-echec")
        rule.tap("annuler-dernier")
        rule.waitGone("echec")
        rule.tap("recommencer")
        rule.await("partie effacée après « vider »", null) { progress.run }
        win(LOSS_LEVEL)
        next()

        // Niveau 6 : un coup, retour système (pause), puis l'appli se ferme et reprend la partie.
        val sixLevel = Campaign.level(LOSS_LEVEL + 1)
        val six = Solver.solve(Rules.initial(sixLevel)).steps
        place(sixLevel, six.first())
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitTag("pause-fenetre")
        capture("07-pause")
        rule.tap("accueil")
        rule.waitTag("ecran-accueil")
        rule.await("coup gardé", listOf(Move.Place(six.first().pieceId, six.first().at).encode())) { progress.run?.moves }
        capture("08-accueil-en-cours")
        scenario.recreate()
        rule.waitTag("ecran-accueil")
        rule.tap("jouer")
        rule.waitTag("plateau")
        assertTrue("La partie en cours a repris", !rule.exists("piece-${six.first().pieceId}"))
        capture("09-reprise")
        six.drop(1).forEach { place(sixLevel, it) }
        rule.waitTag("victoire")
        assertEquals(LOSS_LEVEL + 2, progress.level)
        rule.tap("victoire-accueil")
        rule.waitTag("ecran-accueil")

        // Carnet de route et réglages.
        rule.tap("carnet")
        rule.waitTag("ecran-carnet")
        capture("10-carnet")
        rule.tap("retour")
        rule.waitTag("ecran-accueil")
        rule.tap("reglages")
        rule.waitTag("ecran-reglages")
        capture("11-reglages")
        rule.tap("retour")
        rule.waitTag("ecran-accueil")
    }

    private companion object {
        const val TIMEOUT = 30_000L
        const val PNG_QUALITY = 100
        const val FIRST_GESTURE_MS = 10_000L
        const val LAST_LESSON = 4
        const val LOSS_LEVEL = 5
        const val LOSS_DEPTH = 3
        const val TURNS = 4
    }
}
