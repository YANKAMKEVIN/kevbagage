package dev.kevin.kevbagage

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.down
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.moveTo
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.up
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.kevin.kevbagage.di.appModules
import dev.kevin.kevbagage.domain.campaign.Campaign
import dev.kevin.kevbagage.domain.campaign.Daily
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
import dev.kevin.kevbagage.domain.usecase.TodayUseCase
import dev.kevin.kevbagage.presentation.AppConfig
import dev.kevin.kevbagage.presentation.home.HomeViewModel
import dev.kevin.kit.i18n.AppLanguage
import dev.kevin.kit.i18n.LanguagePreference
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.ui.NoHaptics
import dev.kevin.kit.ui.NoSounds
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlin.time.Duration.Companion.minutes

/**
 * Parcours de l'interface complète (bureau, écran de téléphone en portrait) : du premier lancement au
 * premier tampon, avec glisser-déposer, refus expliqué, échec annulé, pause, reprise, chargement du
 * jour, carnet et réglages. Chaque geste attend que la sauvegarde l'ait enregistré (en cas d'échec, le
 * message dit l'attendu et l'observé). Puis les contrôles d'ergonomie de la grille QA : écrans avant de
 * jouer, taille des cibles, place du bouton principal, aucun toucher sans effet.
 */
@OptIn(ExperimentalTestApi::class)
class AppJourneyTest {
    @BeforeTest
    fun start() {
        stopKoin()
        // La CI tourne en anglais : on fixe le français, langue des textes vérifiés.
        val store = MemoryStore().also { LanguagePreference(it).select(AppLanguage.FRENCH) }
        startKoin {
            modules(
                appModules(
                    PlatformServices(store, NoHaptics, NoSounds, edgeSwipeBack = false),
                    AppConfig(fast = true, version = "test"),
                ),
            )
        }
    }

    @AfterTest
    fun stop() = stopKoin()

    private val progress: Progress
        get() =
            GlobalContext
                .get()
                .get<ProgressRepository>()
                .progress.value

    private fun ComposeUiTest.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    /** Attend qu'une condition tienne ; sinon échoue en disant ce qu'on attendait et ce qu'on a vu. */
    private fun <T> ComposeUiTest.await(
        what: String,
        expected: T,
        observe: () -> T,
    ) {
        val done = runCatching { waitUntil(timeoutMillis = TIMEOUT) { observe() == expected } }.isSuccess
        if (!done) fail("$what : attendu $expected, observé ${observe()}")
    }

    private fun ComposeUiTest.waitTag(tag: String) = await("élément « $tag » affiché", true) { exists(tag) }

    private fun ComposeUiTest.waitGone(tag: String) = await("élément « $tag » disparu", false) { exists(tag) }

    private fun ComposeUiTest.tap(tag: String) {
        waitTag(tag)
        // Un bouton au bas d'un écran qui défile doit d'abord être amené à l'écran.
        if (onAllNodes(hasTestTag(tag) and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithTag(tag).performScrollTo()
        }
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    /** Les coups gardés de la partie en cours (route, ou chargement du jour). */
    private fun saved(daily: Boolean): Int = (if (daily) progress.daily.run else progress.run)?.moves?.size ?: 0

    /**
     * Pose un bagage au toucher, comme un joueur : le choisir, le tourner autant qu'il faut, toucher la
     * case où va sa première case. Puis attend la sauvegarde du coup (ou la victoire, qui efface la partie).
     */
    private fun ComposeUiTest.place(
        level: Level,
        step: Step,
        daily: Boolean = false,
    ) {
        val piece = level.pieces[step.pieceId]
        val target = piece.shape.rotated(step.at.rot)
        val turns = (0 until TURNS).first { piece.shape.rotated(piece.startRot + it) == target }
        val before = saved(daily)
        repeat(turns + 1) { tap("piece-${piece.id}") }
        val first = target.cells.first()
        tap("case-${step.at.x + first.x}-${step.at.y + first.y}")
        await("bagage ${piece.id} posé", true) { saved(daily) == before + 1 || exists("victoire") || exists("echec") }
    }

    private fun ComposeUiTest.win(
        level: Level,
        steps: List<Step> = solution(level),
        daily: Boolean = false,
    ) {
        steps.forEach { place(level, it, daily) }
        waitTag("victoire")
    }

    @Test
    fun `du premier lancement au premier tampon - puis chargement du jour et carnet et reglages`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { Phone { App() } }
            firstLevels()
            failThenUndo()
            pauseThenResume()
            reachFirstChest()
            dailyRun()
            albumAndSettings()
        }

    /** Un écran, un bouton : le premier niveau se gagne en un geste, la valise glissée dans le coffre. */
    private fun ComposeUiTest.firstLevels() {
        waitTag("ecran-accueil")
        assertFalse(exists("jour"))
        tap("jouer")
        waitTag("ecran-partie")
        assertTrue(exists("conseil"))
        dragValise()
        waitTag("victoire")
        await("niveau ouvert après le premier", 2) { progress.level }
        assertEquals(listOf(3), progress.stars)
        next()

        // Toucher une case sans bagage choisi : le bandeau explique, rien n'est joué.
        tap("case-2-1")
        assertTrue(exists("conseil"))
        assertNull(progress.run)
        for (n in 2..LAST_LESSON) {
            win(Campaign.level(n))
            await("niveau ouvert après le $n", n + 1) { progress.level }
            next()
        }
    }

    /** Le geste du tutoriel : saisir la valise au trottoir et la lâcher sur le coffre, fantôme compris. */
    private fun ComposeUiTest.dragValise() {
        waitTag("piece-0")
        val board = onNodeWithTag("plateau").fetchSemanticsNode().boundsInRoot
        val from = onNodeWithTag("piece-0").fetchSemanticsNode().boundsInRoot.center
        // La valise (2 x 2) tenue par son milieu flotte une demi-case au-dessus du doigt : pour qu'elle
        // tombe en (2, 1), le doigt vise le bord gauche de la case (3, 2), à mi-hauteur.
        val cell = onNodeWithTag("case-3-2").fetchSemanticsNode().boundsInRoot
        val to = Offset(cell.left, cell.center.y)
        onNodeWithTag("plateau").performTouchInput {
            down(from - board.topLeft)
            moveTo(Offset((from.x + to.x) / 2, (from.y + to.y) / 2) - board.topLeft)
            moveTo(to - board.topLeft)
            up()
        }
        waitForIdle()
    }

    /** Niveau 5 : un échec s'explique et s'annule d'un toucher ; puis on vide le taxi et on gagne. */
    private fun ComposeUiTest.failThenUndo() {
        val five = Campaign.level(LAST_LESSON + 1)
        assertNotNull(losingLine(Rules.initial(five), LOSS_DEPTH)).forEach { place(five, it) }
        waitTag("echec")
        tap("annuler-dernier")
        waitGone("echec")
        tap("recommencer")
        await("partie effacée après « vider »", null) { progress.run }
        win(five)
        next()
    }

    /** Niveau 6 : un coup, pause, accueil ; la partie est gardée et reprend là où elle en était. */
    private fun ComposeUiTest.pauseThenResume() {
        val level = Campaign.level(LAST_LESSON + 2)
        val steps = solution(level)
        val first = steps.first()
        place(level, first)
        tap("pause")
        waitTag("pause-fenetre")
        tap("reprendre")
        waitGone("pause-fenetre")
        tap("pause")
        tap("accueil")
        waitTag("ecran-accueil")
        await("coups gardés", listOf(Move.Place(first.pieceId, first.at).encode())) { progress.run?.moves }
        assertEquals(progress.level > HomeViewModel.DAILY_FROM, exists("jour"))
        tap("jouer")
        waitTag("ecran-partie")
        waitTag("plateau")
        assertFalse(exists("piece-${first.pieceId}"))
        tap("indice")
        await("indice compté", 1) { progress.run?.hints }
        win(level, steps.drop(1))
        assertEquals(1, progress.stars.last())
        next()
    }

    /** Jusqu'au niveau 10 : le tampon de la première étape rejoint le carnet. */
    private fun ComposeUiTest.reachFirstChest() {
        for (n in LAST_LESSON + 3..Campaign.STAGE) {
            win(Campaign.level(n))
            if (n < Campaign.STAGE) next()
        }
        assertTrue(exists("coffre"))
        await("niveau ouvert après l'étape", Campaign.STAGE + 1) { progress.level }
        tap("victoire-accueil")
        waitTag("ecran-accueil")
    }

    /** Chargement du jour : généré hors du fil principal, une victoire fait naître la série, puis il se ferme. */
    private fun ComposeUiTest.dailyRun() {
        val day = GlobalContext.get().get<TodayUseCase>()()
        tap("jour")
        waitTag("ecran-partie")
        waitTag("plateau")
        win(Daily.level(day), daily = true)
        await("série du jour", 1) { progress.daily.streak }
        tap("suivant")
        waitTag("ecran-accueil")
        tap("jour")
        assertTrue(exists("ecran-accueil"))
    }

    private fun ComposeUiTest.albumAndSettings() {
        tap("carnet")
        waitTag("ecran-carnet")
        assertTrue(exists("etape-0"))
        tap("retour")
        waitTag("ecran-accueil")
        tap("reglages")
        waitTag("ecran-reglages")
        tap("vibrations")
        await("vibrations coupées", false) { progress.settings.haptics }
        tap("retour")
        waitTag("ecran-accueil")
    }

    private fun ComposeUiTest.next() {
        tap("suivant")
        waitGone("victoire")
    }

    @Test
    fun `ergonomie - un seul ecran avant de jouer - bouton principal sous le pouce - cibles d'au moins 44 dp`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { Phone { App() } }
            waitTag("ecran-accueil")

            // Le bouton principal : au moins 240 x 52 dp, centré entre 72 et 79 % de la hauteur.
            val play = onNodeWithTag("jouer").fetchSemanticsNode()
            assertTrue(play.size.width >= MAIN_WIDTH && play.size.height >= MAIN_HEIGHT, "bouton principal : ${play.size}")
            val center = play.boundsInRoot.center.y / PHONE_HEIGHT
            assertTrue(center in MAIN_FROM..MAIN_TO, "bouton principal à ${center * PERCENT} % de la hauteur")
            assertTargets("accueil")

            // Un toucher, et on joue : le plateau est le deuxième écran.
            tap("jouer")
            waitTag("ecran-partie")
            assertTrue(exists("piece-0"))
            assertTargets("niveau 1")
            tap("pause")
            waitTag("pause-fenetre")
            assertTargets("pause")
            tap("reprendre")
            win(Campaign.level(1))
            assertTargets("victoire")
        }

    @Test
    fun `ergonomie - les cibles restent assez grandes sur les plateaux les plus denses`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { Phone { App() } }
            waitTag("ecran-accueil")
            for (level in listOf(Campaign.STAGE * 2, Campaign.STAGE * 4, Campaign.LEVELS)) {
                GlobalContext.get().get<ProgressRepository>().update { Progress(level = level, stars = List(level - 1) { 1 }) }
                waitForIdle()
                tap("jouer")
                waitTag("ecran-partie")
                waitTag("plateau")
                assertTargets("niveau $level")
                val lost = losingLine(Rules.initial(Campaign.level(level)), LOSS_DEPTH)
                if (lost != null) {
                    lost.forEach { place(Campaign.level(level), it) }
                    waitTag("echec")
                    assertTargets("échec du niveau $level")
                    tap("rejouer")
                    waitGone("echec")
                }
                tap("pause")
                tap("accueil")
                waitTag("ecran-accueil")
            }
        }

    @Test
    fun `aucun toucher sans effet a l'accueil - chaque bouton mene quelque part`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            GlobalContext.get().get<ProgressRepository>().update { Progress(level = 8, stars = List(7) { 2 }) }
            setContent { Phone { App() } }
            waitTag("ecran-accueil")
            val clickable = onAllNodes(hasClickAction()).fetchSemanticsNodes().size
            val destinations =
                listOf("jouer" to "ecran-partie", "jour" to "ecran-partie", "carnet" to "ecran-carnet", "reglages" to "ecran-reglages")
            assertEquals(destinations.size, clickable)
            destinations.forEach { (button, screen) ->
                tap(button)
                waitTag(screen)
                if (screen == "ecran-partie") {
                    tap("pause")
                    tap("accueil")
                } else {
                    tap("retour")
                }
                waitTag("ecran-accueil")
            }
        }

    /** Toute cible tactile à l'écran mesure au moins 44 dp dans ses deux dimensions. */
    private fun ComposeUiTest.assertTargets(where: String) {
        waitForIdle()
        val nodes = onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertTrue(nodes.isNotEmpty(), "$where : aucune cible")
        nodes.forEach { node ->
            val size = node.size
            assertTrue(size.width >= MIN_TARGET && size.height >= MIN_TARGET, "$where : cible de ${size.width} x ${size.height} dp")
        }
    }

    private companion object {
        const val TIMEOUT = 20_000L
        const val LOSS_DEPTH = 3
        const val TURNS = 4
        const val LAST_LESSON = 4
        const val MIN_TARGET = 44
        const val MAIN_WIDTH = 240
        const val MAIN_HEIGHT = 52
        const val MAIN_FROM = 0.72f
        const val MAIN_TO = 0.79f
        const val PERCENT = 100
        val TEST_TIMEOUT = 5.minutes
    }
}

private fun solution(level: Level): List<Step> = Solver.solve(Rules.initial(level)).steps

/** Une suite de poses qui mène à l'échec, s'il en existe une courte. */
private fun losingLine(
    state: GameState,
    depth: Int,
): List<Step>? {
    if (state.status == Status.LOST) return emptyList()
    if (depth == 0 || state.status != Status.PLAYING) return null
    val board = state.level.board
    for (piece in state.level.pieces.filter { !state.isPlaced(it.id) }) {
        for (rot in piece.shape.distinctRotations) {
            for (cell in board.cells) {
                val at = Placement(rot, cell.x, cell.y)
                val next = (Rules.play(state, Move.Place(piece.id, at)) as? MoveResult.Moved)?.state ?: continue
                losingLine(next, depth - 1)?.let { return listOf(Step(piece.id, at)) + it }
            }
        }
    }
    return null
}

private const val PHONE_WIDTH = 360
private const val PHONE_HEIGHT = 800

/** Cycle de vie « au premier plan » : la fenêtre de bureau le fournit, pas l'hôte de test. */
private class ResumedOwner : LifecycleOwner {
    private val registry = LifecycleRegistry.createUnsafe(this)
    override val lifecycle: Lifecycle get() = registry

    init {
        registry.currentState = Lifecycle.State.RESUMED
    }
}

/** L'appli dans un petit écran de téléphone en portrait, 360 x 800 dp (densité 1 : un pixel vaut un dp). */
@Composable
private fun Phone(content: @Composable () -> Unit) {
    val owner = remember { ResumedOwner() }
    CompositionLocalProvider(LocalLifecycleOwner provides owner) {
        Box(Modifier.size(PHONE_WIDTH.dp, PHONE_HEIGHT.dp)) { content() }
    }
}
