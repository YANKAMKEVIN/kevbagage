package dev.kevin.kevbagage.game

import dev.kevin.kevbagage.domain.campaign.Feature
import dev.kevin.kevbagage.domain.campaign.Lesson
import dev.kevin.kevbagage.domain.model.GameState
import dev.kevin.kevbagage.domain.model.Loss
import dev.kevin.kevbagage.domain.model.Placement
import dev.kevin.kevbagage.domain.model.Refusal
import dev.kevin.kevbagage.domain.session.Hint

/** Ce qu'on joue : un niveau de la route, ou le chargement du jour. */
sealed interface GameMode {
    data class Route(
        val number: Int,
    ) : GameMode

    data class Daily(
        val day: Long,
    ) : GameMode
}

/** Fenêtre affichée par-dessus le plateau (le plateau ne bouge jamais). */
sealed interface Overlay {
    data object None : Overlay

    data object Pause : Overlay

    data class Won(
        val stars: Int,
        /** Numéro du titre de victoire (ils changent à chaque fois). */
        val title: Int,
        /** Niveaux restants avant le prochain coffre (route seulement). */
        val toChest: Int,
        /** Étape dont le coffre vient de s'ouvrir, ou -1. */
        val chest: Int,
        /** Nouveauté qui arrive au niveau suivant. */
        val unlocks: Feature?,
        /** Série de jours après ce chargement du jour, ou 0 sur la route. */
        val streak: Int,
        /** Bagages casés et gestes joués : la phrase de victoire nomme la performance. */
        val pieces: Int,
        val gestures: Int,
    ) : Overlay

    data class Lost(
        val loss: Loss,
    ) : Overlay
}

/** Une pose refusée (ou un toucher sans bagage choisi, [reason] nul) : l'écran dit pourquoi. */
data class RefusalTap(
    val pieceId: Int?,
    val reason: Refusal?,
    /** Change à chaque refus, pour rejouer l'effet. */
    val stamp: Int,
)

/** La main fantôme du tutoriel : quel bagage, où, et s'il faut d'abord le tourner. */
data class Pointer(
    val pieceId: Int,
    val at: Placement,
    val rotateFirst: Boolean,
)

data class GameUiState(
    val mode: GameMode,
    /** `null` tant que le niveau se génère (au-delà de la route, chargement du jour). */
    val game: GameState? = null,
    /** Rotation de chaque bagage (celle de sa pose, ou celle qu'il a sur le trottoir). */
    val rotations: List<Int> = emptyList(),
    /** Bagage choisi sur le trottoir : un toucher sur le taxi le pose. */
    val selected: Int? = null,
    val canUndo: Boolean = false,
    /** La position ne peut plus être gagnée : le bouton Annuler se signale. */
    val deadEnd: Boolean = false,
    val hint: Hint? = null,
    val refusal: RefusalTap? = null,
    val lesson: Lesson? = null,
    val pointAt: Pointer? = null,
    val overlay: Overlay = Overlay.None,
    /** Prochaine nouveauté de la route, annoncée sous le plateau. */
    val upcoming: Feature? = null,
    /** Gestes joués depuis le début du niveau. */
    val gestures: Int = 0,
) {
    val loading: Boolean get() = game == null
}

sealed interface GameEvent {
    /** Toucher un bagage du trottoir : le choisir, ou le tourner s'il l'est déjà. */
    data class TrayTapped(
        val pieceId: Int,
    ) : GameEvent

    /** Toucher une case du taxi : poser le bagage choisi, ou reprendre celui qui l'occupe. */
    data class CellTapped(
        val x: Int,
        val y: Int,
    ) : GameEvent

    /** Un bagage tiré à la main commence à bouger. */
    data class DragStarted(
        val pieceId: Int,
    ) : GameEvent

    /** Un bagage tiré à la main est lâché sur le taxi, à la pose montrée par le fantôme. */
    data class Dropped(
        val pieceId: Int,
        val at: Placement,
    ) : GameEvent

    /** Un bagage tiré à la main est lâché hors du taxi : il retourne sur le trottoir. */
    data class DroppedOff(
        val pieceId: Int,
    ) : GameEvent

    data object UndoClicked : GameEvent

    data object HintClicked : GameEvent

    data object RestartClicked : GameEvent

    data object PauseClicked : GameEvent

    data object ResumeClicked : GameEvent

    data object HintDismissed : GameEvent

    /** Gérés par l'écran (navigation) : niveau suivant et retour à l'accueil. */
    data object NextClicked : GameEvent

    data object HomeClicked : GameEvent
}

/** Sons et vibrations du plateau (fournis par l'appli, muets en test). */
interface BoardFeedback {
    /** Un bagage se pose ; [step] monte à chaque bagage casé. */
    fun place(step: Int)

    /** Un bagage est pris en main ou repris. */
    fun pick()

    fun rotate()

    fun refused()

    /** Le coffre se ferme : tout est casé. */
    fun close()

    fun undo()

    fun hint()

    fun win()

    fun lose()

    object Silent : BoardFeedback {
        override fun place(step: Int) = Unit

        override fun pick() = Unit

        override fun rotate() = Unit

        override fun refused() = Unit

        override fun close() = Unit

        override fun undo() = Unit

        override fun hint() = Unit

        override fun win() = Unit

        override fun lose() = Unit
    }
}
