package dev.kevin.kevbagage.game

import dev.kevin.kevbagage.FakeProgressRepository
import dev.kevin.kevbagage.domain.campaign.Campaign
import dev.kevin.kevbagage.domain.campaign.Daily
import dev.kevin.kevbagage.domain.campaign.Feature
import dev.kevin.kevbagage.domain.campaign.Lesson
import dev.kevin.kevbagage.domain.model.Loss
import dev.kevin.kevbagage.domain.model.Placement
import dev.kevin.kevbagage.domain.model.Progress
import dev.kevin.kevbagage.domain.model.Refusal
import dev.kevin.kevbagage.domain.model.Status
import dev.kevin.kevbagage.domain.session.Hint
import dev.kevin.kevbagage.domain.solver.Solver
import dev.kevin.kevbagage.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevbagage.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevbagage.domain.usecase.RecordWinUseCase
import dev.kevin.kevbagage.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevbagage.domain.usecase.SaveRunUseCase
import dev.kevin.kevbagage.scene.Timing
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Enregistre les sons demandés, dans l'ordre. */
private class RecordingFeedback : BoardFeedback {
    val log = ArrayList<String>()

    override fun place(step: Int) = log.add("place$step").let { }

    override fun pick() = log.add("pick").let { }

    override fun rotate() = log.add("rotate").let { }

    override fun refused() = log.add("refused").let { }

    override fun close() = log.add("close").let { }

    override fun undo() = log.add("undo").let { }

    override fun hint() = log.add("hint").let { }

    override fun win() = log.add("win").let { }

    override fun lose() = log.add("lose").let { }
}

@OptIn(ExperimentalCoroutinesApi::class)
class GameControllerTest {
    private val feedback = RecordingFeedback()

    private fun TestScope.controller(
        mode: GameMode,
        repo: FakeProgressRepository = FakeProgressRepository(),
        timing: Timing = Timing.INSTANT,
        wait: Boolean = true,
    ): GameController {
        val deps =
            GameDeps(
                ObserveProgressUseCase(repo),
                SaveRunUseCase(repo),
                SaveDailyRunUseCase(repo),
                RecordWinUseCase(repo),
                RecordDailyWinUseCase(repo),
                feedback,
                timing,
                clock = { currentTime },
                solver = StandardTestDispatcher(testScheduler),
            )
        return GameController(mode, deps, backgroundScope).also { if (wait) settle() }
    }

    /** Laisse passer assez de temps pour toutes les animations et recherches (y compris en tâche de fond). */
    private fun TestScope.settle() {
        advanceTimeBy(60_000)
        runCurrent()
    }

    private fun TestScope.send(
        c: GameController,
        vararg events: GameEvent,
    ) {
        events.forEach { c.onEvent(it) }
        settle()
    }

    /** Joue la solution du solveur, bagage par bagage, en les lâchant à la main. */
    private fun TestScope.solve(c: GameController) {
        val game = assertNotNull(c.state.value.game)
        Solver.solve(game).steps.forEach { send(c, GameEvent.Dropped(it.pieceId, it.at)) }
    }

    @Test
    fun `le premier niveau montre la valise a tirer et se gagne en un geste`() =
        runTest {
            val repo = FakeProgressRepository()
            val c = controller(GameMode.Route(1), repo)
            assertEquals(Lesson.DRAG, c.state.value.lesson)
            assertEquals(Pointer(0, Placement(0, 2, 1), rotateFirst = false), c.state.value.pointAt)
            assertEquals(Feature.FRAGILE, c.state.value.upcoming)
            send(c, GameEvent.TrayTapped(0))
            assertEquals(0, c.state.value.selected)
            send(c, GameEvent.CellTapped(3, 2))
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(3, won.stars)
            assertEquals(9, won.toChest)
            assertEquals(-1, won.chest)
            assertEquals(1, won.pieces)
            assertEquals(1, won.gestures)
            assertEquals(
                Status.WON,
                c.state.value.game
                    ?.status,
            )
            assertNull(c.state.value.pointAt)
            assertEquals(2, repo.progress.value.level)
            assertNull(repo.progress.value.run)
            assertEquals(listOf("pick", "place0", "close", "win"), feedback.log)
        }

    @Test
    fun `une pose impossible dit pourquoi et rien ne change`() =
        runTest {
            val c = controller(GameMode.Route(1))
            send(c, GameEvent.CellTapped(2, 1))
            assertEquals(RefusalTap(null, null, 1), c.state.value.refusal)
            send(c, GameEvent.CellTapped(0, 0))
            assertEquals(
                1,
                c.state.value.refusal
                    ?.stamp,
            )
            send(c, GameEvent.DragStarted(0), GameEvent.Dropped(0, Placement(0, 3, 1)))
            assertEquals(RefusalTap(0, Refusal.OUT, 2), c.state.value.refusal)
            assertFalse(c.state.value.canUndo)
            assertEquals(0, c.state.value.gestures)
            assertEquals(listOf("refused", "pick", "refused"), feedback.log)
            send(c, GameEvent.TrayTapped(0))
            assertNull(c.state.value.refusal)
        }

    @Test
    fun `toucher deux fois un bagage du trottoir le tourne`() =
        runTest {
            val c = controller(GameMode.Route(2))
            assertEquals(Lesson.ROTATE, c.state.value.lesson)
            assertNotNull(c.state.value.pointAt)
            send(c, GameEvent.TrayTapped(1), GameEvent.TrayTapped(1), GameEvent.TrayTapped(1))
            assertEquals(listOf(0, 2), c.state.value.rotations)
            assertEquals(1, c.state.value.selected)
            assertEquals(listOf("pick", "rotate", "rotate"), feedback.log)
            assertEquals(0, c.state.value.gestures)
        }

    @Test
    fun `chaque coup est sauvegarde et la partie reprend`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 2, stars = listOf(3)))
            val c = controller(GameMode.Route(2), repo)
            send(c, GameEvent.Dropped(0, Placement(0, 2, 1)))
            assertEquals(
                1,
                repo.progress.value.run
                    ?.moves
                    ?.size,
            )
            val again = controller(GameMode.Route(2), repo)
            assertEquals(
                true,
                again.state.value.game
                    ?.isPlaced(0),
            )
            assertTrue(again.state.value.canUndo)
            assertEquals(1, again.state.value.gestures)
            // Toucher le bagage posé le reprend en main.
            send(again, GameEvent.CellTapped(2, 2))
            assertEquals(
                false,
                again.state.value.game
                    ?.isPlaced(0),
            )
            assertEquals(0, again.state.value.selected)
            assertEquals(
                2,
                repo.progress.value.run
                    ?.moves
                    ?.size,
            )
            // Un autre niveau n'hérite pas de la sauvegarde.
            assertEquals(false, controller(GameMode.Route(3), repo).state.value.canUndo)
        }

    @Test
    fun `lacher un bagage hors du taxi le renvoie sur le trottoir`() =
        runTest {
            val c = controller(GameMode.Route(2))
            send(c, GameEvent.Dropped(0, Placement(0, 2, 1)), GameEvent.DragStarted(0), GameEvent.DroppedOff(0))
            assertEquals(
                false,
                c.state.value.game
                    ?.isPlaced(0),
            )
            assertEquals(0, c.state.value.selected)
            send(c, GameEvent.DroppedOff(1))
            assertEquals(2, c.state.value.gestures)
        }

    @Test
    fun `un bagage sans place bloque la partie et annuler la relance`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 2))
            val c = controller(GameMode.Route(2), repo)
            send(c, GameEvent.Dropped(0, Placement(0, 3, 1)))
            val lost = assertIs<Overlay.Lost>(c.state.value.overlay)
            // Le second L n'a plus aucune place : le trottoir le dit.
            assertEquals(Loss.NoRoom(1), lost.loss)
            assertEquals("lose", feedback.log.last())
            // La partie perdue reprend telle quelle.
            assertIs<Overlay.Lost>(controller(GameMode.Route(2), repo).state.value.overlay)
            send(c, GameEvent.UndoClicked)
            assertEquals(Overlay.None, c.state.value.overlay)
            assertEquals(
                Status.PLAYING,
                c.state.value.game
                    ?.status,
            )
            assertNull(repo.progress.value.run)
            send(c, GameEvent.UndoClicked)
            assertEquals("undo", feedback.log.last())
        }

    @Test
    fun `recommencer vide le taxi et remet les rotations`() =
        runTest {
            val c = controller(GameMode.Route(2))
            send(c, GameEvent.TrayTapped(1), GameEvent.TrayTapped(1), GameEvent.Dropped(0, Placement(0, 3, 1)))
            send(c, GameEvent.RestartClicked)
            assertEquals(Overlay.None, c.state.value.overlay)
            assertEquals(
                0,
                c.state.value.game
                    ?.remaining
                    ?.let { 2 - it },
            )
            assertEquals(listOf(0, 0), c.state.value.rotations)
            assertNull(c.state.value.selected)
            assertEquals(0, c.state.value.gestures)
        }

    @Test
    fun `l'indice arrive du solveur et coute une etoile`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 2))
            val c = controller(GameMode.Route(2), repo)
            send(c, GameEvent.HintClicked)
            assertIs<Hint.Place>(c.state.value.hint)
            assertEquals(
                1,
                repo.progress.value.run
                    ?.hints,
            )
            assertEquals("hint", feedback.log.last())
            send(c, GameEvent.HintDismissed)
            assertNull(c.state.value.hint)
            solve(c)
            assertEquals(1, assertIs<Overlay.Won>(c.state.value.overlay).stars)
            send(c, GameEvent.HintClicked)
            assertNull(c.state.value.hint)
        }

    @Test
    fun `la pause fige le plateau`() =
        runTest {
            val c = controller(GameMode.Route(2))
            send(c, GameEvent.PauseClicked, GameEvent.TrayTapped(0), GameEvent.Dropped(0, Placement(0, 2, 1)), GameEvent.CellTapped(2, 1))
            assertEquals(Overlay.Pause, c.state.value.overlay)
            assertNull(c.state.value.selected)
            assertEquals(
                false,
                c.state.value.game
                    ?.isPlaced(0),
            )
            send(c, GameEvent.HintClicked, GameEvent.PauseClicked)
            assertNull(c.state.value.hint)
            send(c, GameEvent.ResumeClicked, GameEvent.ResumeClicked, GameEvent.NextClicked, GameEvent.HomeClicked)
            assertEquals(Overlay.None, c.state.value.overlay)
            assertTrue(feedback.log.isEmpty())
        }

    @Test
    fun `le dixieme niveau ouvre le coffre de l'etape et annonce la suite`() =
        runTest {
            val c = controller(GameMode.Route(10))
            assertNull(c.state.value.pointAt)
            assertFalse(c.state.value.deadEnd)
            solve(c)
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(0, won.chest)
            assertEquals(0, won.toChest)
            assertEquals(Feature.FRAGILE, won.unlocks)
            assertEquals(Campaign.level(10).pieces.size, won.pieces)
        }

    @Test
    fun `apres la route le niveau se genere hors du fil principal`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 61))
            val c = controller(GameMode.Route(61), repo, wait = false)
            assertTrue(c.state.value.loading)
            send(c, GameEvent.TrayTapped(0))
            assertTrue(feedback.log.isEmpty())
            settle()
            assertFalse(c.state.value.loading)
            assertEquals(Campaign.endless(61).pieces.size, c.state.value.rotations.size)
            assertNull(c.state.value.upcoming)
            solve(c)
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(0, won.toChest)
            assertEquals(-1, won.chest)
            assertEquals(62, repo.progress.value.level)
        }

    @Test
    fun `le chargement du jour se gagne et allonge la serie`() =
        runTest {
            val day = 20_500L
            val repo = FakeProgressRepository()
            val c = controller(GameMode.Daily(day), repo, wait = false)
            assertTrue(c.state.value.loading)
            assertNull(c.state.value.lesson)
            settle()
            assertEquals(Daily.level(day).pieces.size, c.state.value.rotations.size)
            val first = Solver.solve(assertNotNull(c.state.value.game)).steps.first()
            send(c, GameEvent.Dropped(first.pieceId, first.at))
            assertEquals(day, repo.progress.value.daily.runDay)
            assertEquals(1, controller(GameMode.Daily(day), repo).state.value.gestures)
            solve(c)
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(1, won.streak)
            assertNull(won.unlocks)
            assertEquals(day, repo.progress.value.daily.lastWin)
            assertNull(repo.progress.value.daily.run)
        }

    @Test
    fun `la victoire attend la fin des animations`() =
        runTest {
            val c = controller(GameMode.Route(1), timing = Timing())
            send(c, GameEvent.TrayTapped(0))
            c.onEvent(GameEvent.Dropped(0, Placement(0, 2, 1)))
            runCurrent()
            assertEquals(Overlay.None, c.state.value.overlay)
            assertTrue(c.scene.animating(currentTime))
            advanceTimeBy(Timing().closeMs + 1)
            runCurrent()
            assertFalse(c.scene.animating(currentTime))
            // Animations finies : la grille résolue reste seule à l'écran un moment.
            assertEquals(Overlay.None, c.state.value.overlay)
            advanceTimeBy(Timing().solvedHoldMs)
            runCurrent()
            assertIs<Overlay.Won>(c.state.value.overlay)
        }
}
