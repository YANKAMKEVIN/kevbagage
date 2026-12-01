package dev.kevin.kevbagage.ui.text

import androidx.compose.runtime.Composable
import dev.kevin.kevbagage.domain.campaign.Feature
import dev.kevin.kevbagage.domain.model.Kind
import dev.kevin.kevbagage.domain.model.Piece
import dev.kevin.kevbagage.domain.model.Refusal
import dev.kevin.kevbagage.domain.model.Tag
import dev.kevin.kevbagage.resources.Res
import dev.kevin.kevbagage.resources.feature_fragile
import dev.kevin.kevbagage.resources.feature_lourd
import dev.kevin.kevbagage.resources.feature_malles
import dev.kevin.kevbagage.resources.feature_poulet
import dev.kevin.kevbagage.resources.kind_bananes
import dev.kevin.kevbagage.resources.kind_bidon
import dev.kevin.kevbagage.resources.kind_carton
import dev.kevin.kevbagage.resources.kind_fragile
import dev.kevin.kevbagage.resources.kind_natte
import dev.kevin.kevbagage.resources.kind_poulet
import dev.kevin.kevbagage.resources.kind_sac
import dev.kevin.kevbagage.resources.kind_valise
import dev.kevin.kevbagage.resources.piece_label
import dev.kevin.kevbagage.resources.refused_fragile
import dev.kevin.kevbagage.resources.refused_lourd
import dev.kevin.kevbagage.resources.refused_out
import dev.kevin.kevbagage.resources.refused_overlap
import dev.kevin.kevbagage.resources.refused_poulet
import dev.kevin.kevbagage.resources.rule_fragile
import dev.kevin.kevbagage.resources.rule_lourd
import dev.kevin.kevbagage.resources.rule_poulet
import dev.kevin.kevbagage.resources.stage_0
import dev.kevin.kevbagage.resources.stage_1
import dev.kevin.kevbagage.resources.stage_2
import dev.kevin.kevbagage.resources.stage_3
import dev.kevin.kevbagage.resources.stage_4
import dev.kevin.kevbagage.resources.stage_5
import dev.kevin.kevbagage.resources.win_title_0
import dev.kevin.kevbagage.resources.win_title_1
import dev.kevin.kevbagage.resources.win_title_2
import dev.kevin.kevbagage.resources.win_title_3
import dev.kevin.kevbagage.resources.win_title_4
import dev.kevin.kevbagage.resources.win_title_5
import dev.kevin.kevbagage.resources.win_title_6
import dev.kevin.kevbagage.resources.win_title_7
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Nom d'une allure de bagage (la couleur n'est jamais seule : symbole à l'écran, nom à l'oral). */
val Kind.label: StringResource
    get() =
        when (this) {
            Kind.VALISE -> Res.string.kind_valise
            Kind.SAC -> Res.string.kind_sac
            Kind.BANANES -> Res.string.kind_bananes
            Kind.NATTE -> Res.string.kind_natte
            Kind.CARTON -> Res.string.kind_carton
            Kind.FRAGILE -> Res.string.kind_fragile
            Kind.POULET -> Res.string.kind_poulet
            Kind.BIDON -> Res.string.kind_bidon
        }

/** « Valise, 4 cases » pour les lecteurs d'écran. */
@Composable
fun pieceLabel(piece: Piece): String =
    pluralStringResource(Res.plurals.piece_label, piece.shape.size, stringResource(piece.kind.label), piece.shape.size)

/** Pourquoi une pose est refusée. */
val Refusal.label: StringResource
    get() =
        when (this) {
            Refusal.OUT -> Res.string.refused_out
            Refusal.OVERLAP -> Res.string.refused_overlap
            Refusal.FRAGILE -> Res.string.refused_fragile
            Refusal.POULET -> Res.string.refused_poulet
            Refusal.LOURD -> Res.string.refused_lourd
        }

/** Rappel de la règle d'un bagage qui en porte une, `null` sinon. */
val Tag.rule: StringResource?
    get() =
        when (this) {
            Tag.NONE -> null
            Tag.FRAGILE -> Res.string.rule_fragile
            Tag.POULET -> Res.string.rule_poulet
            Tag.LOURD -> Res.string.rule_lourd
        }

/** Nom d'une étape de la route. */
fun stageName(stage: Int): StringResource =
    when (stage) {
        0 -> Res.string.stage_0
        1 -> Res.string.stage_1
        2 -> Res.string.stage_2
        3 -> Res.string.stage_3
        4 -> Res.string.stage_4
        else -> Res.string.stage_5
    }

/** Nom d'une nouveauté de la route. */
val Feature.label: StringResource
    get() =
        when (this) {
            Feature.FRAGILE -> Res.string.feature_fragile
            Feature.POULET -> Res.string.feature_poulet
            Feature.LOURD -> Res.string.feature_lourd
            Feature.MALLES -> Res.string.feature_malles
        }

/** Titres de victoire : ils tournent d'un niveau à l'autre. */
fun victoryTitle(index: Int): StringResource =
    when (index) {
        0 -> Res.string.win_title_0
        1 -> Res.string.win_title_1
        2 -> Res.string.win_title_2
        3 -> Res.string.win_title_3
        4 -> Res.string.win_title_4
        5 -> Res.string.win_title_5
        6 -> Res.string.win_title_6
        else -> Res.string.win_title_7
    }
