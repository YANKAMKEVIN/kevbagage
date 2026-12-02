package dev.kevin.kevbagage.game

import dev.kevin.kevbagage.domain.campaign.Campaign
import dev.kevin.kevbagage.domain.campaign.Daily
import dev.kevin.kevbagage.domain.campaign.Feature
import dev.kevin.kevbagage.domain.campaign.Lesson
import dev.kevin.kevbagage.domain.model.Cell
import dev.kevin.kevbagage.domain.model.Level
import dev.kevin.kevbagage.domain.model.Move
import dev.kevin.kevbagage.domain.model.MoveResult
import dev.kevin.kevbagage.domain.model.Refusal
import dev.kevin.kevbagage.domain.model.Status
import dev.kevin.kevbagage.domain.session.GameSession
import dev.kevin.kevbagage.domain.session.Hint
import dev.kevin.kevbagage.domain.session.Hints
import dev.kevin.kevbagage.domain.session.SavedRun
import dev.kevin.kevbagage.domain.solver.Solver
import dev.kevin.kevbagage.domain.solver.Step
import dev.kevin.kevbagage.domain.solver.Verdict
import dev.kevin.kevbagage.scene.BoardScene
import dev.kevin.kevbagage.scene.Snap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Le déroulé d'une partie, en Kotlin pur : il prépare le niveau (figé, ou généré hors du fil principal),
 * applique les gestes aux règles, anime la scène, joue les sons, sauvegarde à chaque coup, signale les
 * impasses et présente victoire ou blocage une fois les animations finies.
 */
class GameController(
    val mode: GameMode,
    private val deps: GameDeps,
    private val scope: CoroutineScope,
) {
    val scene = BoardScene(deps.timing)
    private var session: GameSession? = null
    private val mutable = MutableStateFlow(GameUiState(mode, lesson = lesson(), upcoming = upcoming()))
    private var stamp = 0
    private var gestures = 0
    private var plan: List<Step> = emptyList()
    private var outcome: Job? = null
    private var analysis: Job? = null

    val state: StateFlow<GameUiState> = mutable.asStateFlow()

    init {
        val progress = deps.observeProgress().value
        val saved =
            when (mode) {
                is GameMode.Route -> progress.run.takeIf { mode.number == progress.level }
                is GameMode.Daily -> progress.daily.run.takeIf { progress.daily.runDay == mode.day }
            } ?: SavedRun()
        if (mode is GameMode.Route && Campaign.isFrozen(mode.number)) {
            start(Campaign.level(mode.number), saved)
        } else {
            // Niveau sans fin ou du jour : la génération (bornée) tourne hors du fil principal.
            scope.launch {
                val level =
                    withContext(deps.solver) {
                        when (mode) {
                            is GameMode.Route -> Campaign.endless(mode.number)
                            is GameMode.Daily -> Daily.level(mode.day)
                        }
                    }
                start(level, saved)
            }
        }
    }

    private fun start(
        level: Level,
        saved: SavedRun,
    ) {
        val s = GameSession(level, saved)
        session = s
        gestures = s.moves.size
        scene.reset(s.state)
        mutable.update { snapshot(it) }
        if (s.state.status == Status.LOST) mutable.update { it.copy(overlay = lostOverlay(s)) }
        analyse()
    }

    fun onEvent(event: GameEvent) {
        when (event) {
            GameEvent.PauseClicked -> if (state.value.overlay == Overlay.None) mutable.update { it.copy(overlay = Overlay.Pause) }
            GameEvent.ResumeClicked -> if (state.value.overlay == Overlay.Pause) mutable.update { it.copy(overlay = Overlay.None) }
            GameEvent.HintDismissed -> mutable.update { it.copy(hint = null) }
            GameEvent.NextClicked, GameEvent.HomeClicked -> Unit
            else -> session?.let { play(it, event) }
        }
    }

    private fun play(
        s: GameSession,
        event: GameEvent,
    ) {
        when (event) {
            is GameEvent.TrayTapped -> tray(s, event.pieceId)
            is GameEvent.CellTapped -> cell(s, event.x, event.y)
            is GameEvent.DragStarted -> if (free()) select(event.pieceId).also { deps.feedback.pick() }
            is GameEvent.Dropped -> if (free()) result(s, event.pieceId, s.place(event.pieceId, event.at))
            is GameEvent.DroppedOff -> if (free() && s.state.isPlaced(event.pieceId)) result(s, event.pieceId, s.remove(event.pieceId))
            GameEvent.UndoClicked -> undo(s)
            GameEvent.HintClicked -> hint(s)
            GameEvent.RestartClicked -> restart(s)
            else -> Unit
        }
    }

    private fun free(): Boolean = state.value.overlay == Overlay.None

    /** Choisir un bagage du trottoir, ou le tourner s'il est déjà choisi. */
    private fun tray(
        s: GameSession,
        id: Int,
    ) {
        if (!free() || s.state.status != Status.PLAYING || s.state.isPlaced(id)) return
        if (state.value.selected == id) {
            if (s.rotate(id)) {
                scene.turned(id, deps.clock())
                deps.feedback.rotate()
            }
            mutable.update { snapshot(it).copy(refusal = null) }
        } else {
            deps.feedback.pick()
            select(id)
        }
    }

    private fun select(id: Int) = mutable.update { snapshot(it).copy(selected = id, refusal = null) }

    /** Toucher une case : reprendre le bagage qui l'occupe, ou y poser le bagage choisi. */
    private fun cell(
        s: GameSession,
        x: Int,
        y: Int,
    ) {
        if (!free()) return
        val occupant = s.state.pieceAt(x, y)
        if (occupant != null) {
            result(s, occupant, s.remove(occupant))
            return
        }
        if (!s.level.board.inside(x, y) || s.state.status != Status.PLAYING) return
        val chosen = state.value.selected
        if (chosen == null) {
            refuse(null, null)
            return
        }
        val ghost = Snap.tap(s.state, chosen, s.rotations[chosen], Cell(x, y))
        if (ghost.valid) result(s, chosen, s.place(chosen, ghost.at)) else refuse(chosen, ghost.refusal)
    }

    private fun result(
        s: GameSession,
        id: Int,
        result: MoveResult,
    ) {
        when (result) {
            is MoveResult.Moved -> moved(s, result)
            is MoveResult.Refused -> refuse(id, result.reason)
            MoveResult.Ignored -> Unit
        }
    }

    private fun moved(
        s: GameSession,
        result: MoveResult.Moved,
    ) {
        val now = deps.clock()
        gestures++
        val selected =
            when (val move = result.move) {
                is Move.Place -> {
                    scene.placed(move.pieceId, now)
                    deps.feedback.place(s.level.pieces.size - s.state.remaining - 1)
                    null
                }
                is Move.Remove -> {
                    scene.lifted(move.pieceId, now)
                    deps.feedback.pick()
                    move.pieceId
                }
            }
        save(s)
        mutable.update { snapshot(it).copy(selected = selected, hint = null, refusal = null, deadEnd = false) }
        when (result.state.status) {
            Status.WON -> won(s, now)
            Status.LOST -> lost(s)
            Status.PLAYING -> analyse()
        }
    }

    private fun refuse(
        id: Int?,
        reason: Refusal?,
    ) {
        if (id != null) scene.refused(id, deps.clock())
        deps.feedback.refused()
        mutable.update { it.copy(refusal = RefusalTap(id, reason, ++stamp)) }
    }

    private fun undo(s: GameSession) {
        val before = s.state
        if (!s.undo()) return
        outcome?.cancel()
        val now = deps.clock()
        s.level.pieces.forEach {
            if (before.isPlaced(it.id) && !s.state.isPlaced(it.id)) scene.lifted(it.id, now)
            if (!before.isPlaced(it.id) && s.state.isPlaced(it.id)) scene.placed(it.id, now)
        }
        deps.feedback.undo()
        save(s)
        mutable.update { snapshot(it).copy(overlay = Overlay.None, selected = null, hint = null, refusal = null, deadEnd = false) }
        analyse()
    }

    private fun restart(s: GameSession) {
        outcome?.cancel()
        s.restart()
        gestures = 0
        scene.reset(s.state)
        save(s)
        mutable.update { snapshot(it).copy(overlay = Overlay.None, selected = null, hint = null, refusal = null, deadEnd = false) }
        analyse()
    }

    private fun hint(s: GameSession) {
        if (!free() || s.state.status != Status.PLAYING) return
        deps.feedback.hint()
        s.useHint()
        save(s)
        val current = s.state
        val recent = s.recent()
        scope.launch {
            val hint = withContext(deps.solver) { Hints.hintFor(current, recent) }
            if (s.state !== current) return@launch
            mutable.update { it.copy(hint = hint, deadEnd = it.deadEnd || hint is Hint.Remove || hint == Hint.Restart) }
        }
    }

    /** Cherche en arrière-plan si la position reste gagnable, et quel geste montrer pendant le tutoriel. */
    private fun analyse() {
        analysis?.cancel()
        val s = session ?: return
        plan = emptyList()
        if (s.state.status != Status.PLAYING) return
        val current = s.state
        analysis =
            scope.launch {
                val solution = withContext(deps.solver) { Solver.solve(current, ANALYSIS_BUDGET) }
                if (s.state !== current) return@launch
                plan = solution.steps
                mutable.update { snapshot(it).copy(deadEnd = solution.verdict == Verdict.DEAD) }
            }
    }

    private fun won(
        s: GameSession,
        now: Long,
    ) {
        scene.closed(now)
        deps.feedback.close()
        val stars = s.stars()
        val pieces = s.level.pieces.size
        val overlay =
            when (mode) {
                is GameMode.Route -> {
                    deps.recordWin(mode.number, stars)
                    val onRoute = mode.number <= Campaign.LEVELS
                    Overlay.Won(
                        stars = stars,
                        title = (mode.number * TITLE_STEP + stars) % VICTORY_TITLES,
                        toChest = if (onRoute) Campaign.toNextChest(mode.number) % Campaign.STAGE else 0,
                        chest = if (onRoute && mode.number % Campaign.STAGE == 0) mode.number / Campaign.STAGE - 1 else -1,
                        unlocks = Campaign.unlockedAt(mode.number + 1),
                        streak = 0,
                        pieces = pieces,
                        gestures = gestures,
                    )
                }
                is GameMode.Daily -> {
                    deps.recordDailyWin(mode.day)
                    val streak =
                        deps
                            .observeProgress()
                            .value.daily.streak
                    val title = ((mode.day % VICTORY_TITLES).toInt() + stars) % VICTORY_TITLES
                    Overlay.Won(stars, title, 0, -1, null, streak, pieces, gestures)
                }
            }
        conclude(overlay) { deps.feedback.win() }
    }

    private fun lost(s: GameSession) = conclude(lostOverlay(s)) { deps.feedback.lose() }

    private fun lostOverlay(s: GameSession): Overlay = s.state.loss?.let { Overlay.Lost(it) } ?: Overlay.None

    /** Présente l'issue une fois les animations du dernier coup terminées. */
    private fun conclude(
        overlay: Overlay,
        cue: () -> Unit,
    ) {
        outcome?.cancel()
        outcome =
            scope.launch {
                // Victoire : on savoure la grille résolue un instant avant que la fenêtre ne la recouvre.
                delay((scene.settleAt - deps.clock()).coerceAtLeast(0) + if (overlay is Overlay.Won) deps.timing.solvedHoldMs else 0L)
                cue()
                mutable.update { it.copy(overlay = overlay) }
            }
    }

    private fun save(s: GameSession) {
        val run = s.snapshot().takeIf { s.state.status != Status.WON }
        when (mode) {
            is GameMode.Route -> deps.saveRun(run)
            is GameMode.Daily -> deps.saveDailyRun(mode.day, run)
        }
    }

    private fun lesson(): Lesson? = (mode as? GameMode.Route)?.let { Campaign.lesson(it.number) }

    private fun upcoming(): Feature? {
        val number = (mode as? GameMode.Route)?.number ?: return null
        return Feature.entries.firstOrNull { it.level > number }
    }

    /** La main fantôme : le prochain geste de la solution, et s'il faut d'abord tourner le bagage. */
    private fun pointer(s: GameSession): Pointer? {
        if (lesson()?.guided != true || s.state.status != Status.PLAYING) return null
        val step = plan.firstOrNull { !s.state.isPlaced(it.pieceId) } ?: return null
        val shape = s.level.pieces[step.pieceId].shape
        return Pointer(step.pieceId, step.at, shape.rotated(s.rotations[step.pieceId]) != shape.rotated(step.at.rot))
    }

    private fun snapshot(previous: GameUiState): GameUiState {
        val s = session ?: return previous
        return previous.copy(
            game = s.state,
            rotations = s.rotations,
            canUndo = s.canUndo,
            pointAt = pointer(s),
            gestures = gestures,
        )
    }

    companion object {
        /** Nombre de titres de victoire différents. */
        const val VICTORY_TITLES = 8
        private const val TITLE_STEP = 3
        private const val ANALYSIS_BUDGET = 20_000
    }
}
