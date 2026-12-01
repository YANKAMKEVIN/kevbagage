package dev.kevin.kevbagage.game

import dev.kevin.kevbagage.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevbagage.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevbagage.domain.usecase.RecordWinUseCase
import dev.kevin.kevbagage.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevbagage.domain.usecase.SaveRunUseCase
import dev.kevin.kevbagage.scene.Timing
import kotlinx.coroutines.CoroutineDispatcher

/** Ce dont une partie a besoin, fourni par l'appli. */
class GameDeps(
    val observeProgress: ObserveProgressUseCase,
    val saveRun: SaveRunUseCase,
    val saveDailyRun: SaveDailyRunUseCase,
    val recordWin: RecordWinUseCase,
    val recordDailyWin: RecordDailyWinUseCase,
    val feedback: BoardFeedback,
    val timing: Timing,
    /** Horloge monotone en millisecondes, partagée avec l'écran qui dessine la scène. */
    val clock: () -> Long,
    /** Fil de calcul du solveur et du générateur (indices, impasses, niveaux sans fin) : jamais le fil principal. */
    val solver: CoroutineDispatcher,
)
