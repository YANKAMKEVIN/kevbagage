package dev.kevin.kevbagage.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import dev.kevin.kevbagage.domain.campaign.Lesson
import dev.kevin.kevbagage.domain.session.Hint
import dev.kevin.kevbagage.domain.session.HintReason
import dev.kevin.kevbagage.game.GameUiState
import dev.kevin.kevbagage.resources.Res
import dev.kevin.kevbagage.resources.dead_end
import dev.kevin.kevbagage.resources.hint_biggest
import dev.kevin.kevbagage.resources.hint_none
import dev.kevin.kevbagage.resources.hint_only_fit
import dev.kevin.kevbagage.resources.hint_remove
import dev.kevin.kevbagage.resources.hint_restart
import dev.kevin.kevbagage.resources.hint_rule
import dev.kevin.kevbagage.resources.hint_tight
import dev.kevin.kevbagage.resources.lesson_drag
import dev.kevin.kevbagage.resources.lesson_fragile
import dev.kevin.kevbagage.resources.lesson_galerie
import dev.kevin.kevbagage.resources.lesson_lourd
import dev.kevin.kevbagage.resources.lesson_malles
import dev.kevin.kevbagage.resources.lesson_poulet
import dev.kevin.kevbagage.resources.lesson_rotate
import dev.kevin.kevbagage.resources.lesson_undo
import dev.kevin.kevbagage.resources.refused_choose
import dev.kevin.kevbagage.resources.upcoming
import dev.kevin.kevbagage.ui.components.BagIcons
import dev.kevin.kevbagage.ui.text.label
import dev.kevin.kevbagage.ui.text.rule
import dev.kevin.kevbagage.ui.theme.BagColors
import dev.kevin.kevbagage.ui.theme.BagTheme
import dev.kevin.kevbagage.ui.theme.Dimens
import dev.kevin.kevbagage.ui.theme.Spacing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private enum class Tone(
    val background: Color,
    val border: Color,
) {
    INFO(BagColors.Paper, BagColors.Line),
    ADVICE(BagColors.Paper, BagColors.Sun),
    WARNING(BagColors.Paper, BagColors.Danger),
}

private class Message(
    val text: String,
    val tone: Tone,
    val icon: ImageVector?,
)

/**
 * Bandeau de conseil, de hauteur fixe : une seule phrase à la fois, la plus utile sur le moment
 * (pourquoi la pose est refusée, l'indice demandé, l'impasse, la leçon du niveau, la règle du bagage
 * choisi, la nouveauté qui approche).
 */
@Composable
fun MessageStrip(
    state: GameUiState,
    modifier: Modifier = Modifier,
) {
    val message = messageFor(state)
    Box(
        modifier.fillMaxWidth().height(Dimens.messageStrip).padding(horizontal = Spacing.m, vertical = Spacing.xxs),
        contentAlignment = Alignment.Center,
    ) {
        if (message != null) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(Dimens.cardRadius))
                    .background(message.tone.background)
                    .border(Dimens.border, message.tone.border, RoundedCornerShape(Dimens.cardRadius))
                    .padding(horizontal = Spacing.m, vertical = Spacing.xxs)
                    .testTag("conseil")
                    .semantics { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (message.icon != null) {
                    Icon(message.icon, contentDescription = null, tint = BagColors.Ink, modifier = Modifier.size(Dimens.star))
                }
                Text(message.text, style = BagTheme.type.bodyStrong, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun messageFor(state: GameUiState): Message? {
    val game = state.game ?: return null
    val refusal = state.refusal
    val hint = state.hint
    val lesson = state.lesson
    val upcoming = state.upcoming
    val rule =
        state.selected?.let {
            game.level.pieces[it]
                .tag.rule
        }
    return when {
        refusal != null ->
            Message(stringResource(refusal.reason?.label ?: Res.string.refused_choose), Tone.WARNING, BagIcons.Lock)
        hint is Hint.Place ->
            Message(
                stringResource(
                    hint.reason.text,
                    stringResource(
                        game.level.pieces[hint.pieceId]
                            .kind.label,
                    ),
                ),
                Tone.ADVICE,
                BagIcons.Hint,
            )
        hint is Hint.Remove ->
            Message(
                stringResource(
                    Res.string.hint_remove,
                    stringResource(
                        game.level.pieces[hint.pieceId]
                            .kind.label,
                    ),
                ),
                Tone.WARNING,
                BagIcons.Undo,
            )
        hint == Hint.Restart -> Message(stringResource(Res.string.hint_restart), Tone.WARNING, BagIcons.Restart)
        state.deadEnd -> Message(stringResource(Res.string.dead_end), Tone.WARNING, BagIcons.Undo)
        hint == Hint.None -> Message(stringResource(Res.string.hint_none), Tone.ADVICE, BagIcons.Hint)
        lesson != null -> Message(stringResource(lesson.text), Tone.ADVICE, null)
        rule != null -> Message(stringResource(rule), Tone.INFO, null)
        upcoming != null ->
            Message(stringResource(Res.string.upcoming, upcoming.level, stringResource(upcoming.label)), Tone.INFO, BagIcons.Lock)
        else -> null
    }
}

/** L'indice dit pourquoi ce bagage, à cette place : c'est ce qui apprend à jouer. */
private val HintReason.text: StringResource
    get() =
        when (this) {
            HintReason.ONLY_FIT -> Res.string.hint_only_fit
            HintReason.RULE -> Res.string.hint_rule
            HintReason.BIGGEST -> Res.string.hint_biggest
            HintReason.TIGHT -> Res.string.hint_tight
        }

private val Lesson.text: StringResource
    get() =
        when (this) {
            Lesson.DRAG -> Res.string.lesson_drag
            Lesson.ROTATE -> Res.string.lesson_rotate
            Lesson.UNDO -> Res.string.lesson_undo
            Lesson.GALERIE -> Res.string.lesson_galerie
            Lesson.FRAGILE -> Res.string.lesson_fragile
            Lesson.POULET -> Res.string.lesson_poulet
            Lesson.LOURD -> Res.string.lesson_lourd
            Lesson.MALLES -> Res.string.lesson_malles
        }
