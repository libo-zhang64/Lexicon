package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ContrastDimension
import com.example.data.model.PhraseEntry
import com.example.data.model.SynonymComparisonItem
import com.example.data.model.SynonymContrastUiState
import com.example.domain.SynonymContrastEngine
import com.example.ui.theme.PhoneticMonoFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SynonymContrastCard(
    phrase: PhraseEntry,
    phrasesByNormalizedTerm: Map<String, PhraseEntry>,
    contrastState: SynonymContrastUiState,
    speakingItemId: String?,
    onSpeak: (itemId: String, text: String) -> Unit,
    onRequestAiContrast: (PhraseEntry, List<String>) -> Unit,
    modifier: Modifier = Modifier
) {
    val instantItems = remember(phrase.id, phrase.synonyms, phrasesByNormalizedTerm) {
        SynonymContrastEngine.buildComparisons(
            target = phrase,
            catalogByNormalizedTerm = phrasesByNormalizedTerm
        )
    }

    val displayedItems = when (contrastState) {
        is SynonymContrastUiState.AiEnhanced -> contrastState.items.ifEmpty { instantItems }
        else -> instantItems
    }
    val summaryTip = (contrastState as? SynonymContrastUiState.AiEnhanced)?.summaryTip.orEmpty()
    val synonymTermsForAi = remember(instantItems) { instantItems.map { it.synonymTerm } }

    if (displayedItems.isEmpty() && contrastState !is SynonymContrastUiState.Loading) {
        return
    }

    EditorialCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f),
        modifier = modifier
            .fillMaxWidth()
            .testTag("synonym_contrast_card")
    ) {
        // Eyebrow
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CompareArrows,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "SYNONYM CONTRAST • SEMANTIC & PRAGMATIC",
                fontFamily = PhoneticMonoFamily,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "How \"${phrase.term}\" Differs",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Compare with ${displayedItems.size} close ${if (displayedItems.size == 1) "synonym" else "synonyms"} so you know when to apply each properly.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (summaryTip.isNotBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Rule of thumb: $summaryTip",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            displayedItems.forEachIndexed { idx, item ->
                SynonymComparisonBlock(
                    targetTerm = phrase.term,
                    item = item,
                    index = idx,
                    speakKey = "syn_contrast_${phrase.id}_$idx",
                    isSpeaking = speakingItemId == "syn_contrast_${phrase.id}_$idx",
                    onSpeak = onSpeak
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(12.dp))

        when (contrastState) {
            is SynonymContrastUiState.Instant -> {
                FilledTonalButton(
                    onClick = { onRequestAiContrast(phrase, synonymTermsForAi) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("synonym_contrast_ai_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "AI Deep Contrast & Side-by-Side Examples",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            is SynonymContrastUiState.Loading -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("synonym_contrast_loading")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = contrastState.statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            is SynonymContrastUiState.AiEnhanced -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "AI Deep Breakdown Active",
                            fontFamily = PhoneticMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    TextButton(
                        onClick = { onRequestAiContrast(phrase, synonymTermsForAi) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("synonym_contrast_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Refresh")
                    }
                }
            }

            is SynonymContrastUiState.Error -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = contrastState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = { onRequestAiContrast(phrase, synonymTermsForAi) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("synonym_contrast_retry_button")
                    ) {
                        Text("Retry")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SynonymComparisonBlock(
    targetTerm: String,
    item: SynonymComparisonItem,
    index: Int,
    speakKey: String,
    isSpeaking: Boolean,
    onSpeak: (itemId: String, text: String) -> Unit
) {
    val (dimContainer, dimContent) = when (item.dimension) {
        ContrastDimension.SEMANTIC ->
            MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        ContrastDimension.PRAGMATIC ->
            MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        ContrastDimension.BOTH ->
            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("synonym_comparison_item_$index")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "vs. ${item.synonymTerm}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        EditorialTag(
                            text = item.dimension.label,
                            containerColor = dimContainer,
                            contentColor = dimContent
                        )
                    }
                }
                IconButton(
                    onClick = { onSpeak(speakKey, item.synonymTerm) },
                    modifier = Modifier.testTag("synonym_contrast_speak_$index")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Hear US pronunciation of ${item.synonymTerm}",
                        tint = if (isSpeaking) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = item.keyDifference,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Application guide: When to use target vs. when to use synonym
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ApplicationGuideRow(
                    label = "Use \"$targetTerm\"",
                    guidance = item.whenToUseTarget,
                    miniExample = item.targetMiniExample,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                    labelColor = MaterialTheme.colorScheme.primary
                )
                ApplicationGuideRow(
                    label = "Use \"${item.synonymTerm}\"",
                    guidance = item.whenToUseSynonym,
                    miniExample = item.synonymMiniExample,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    labelColor = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
private fun ApplicationGuideRow(
    label: String,
    guidance: String,
    miniExample: String,
    containerColor: androidx.compose.ui.graphics.Color,
    labelColor: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
            Text(
                text = label.uppercase(),
                fontFamily = PhoneticMonoFamily,
                style = MaterialTheme.typography.labelSmall,
                color = labelColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = guidance,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (miniExample.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "\"$miniExample\"",
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
