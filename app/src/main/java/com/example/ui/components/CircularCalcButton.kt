package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlusJakartaSansFamily

enum class CalcButtonKind {
  DIGIT,
  OPERATOR,
  EQUALS,
  SCIENTIFIC,
  SCIENTIFIC_ACTIVE,
  UTILITY,
  CLEAR,
}

@Composable
fun CircularCalcButton(
  label: String,
  kind: CalcButtonKind,
  diameter: Dp,
  testTag: String,
  accessibilityLabel: String = label,
  icon: ImageVector? = null,
  enabled: Boolean = true,
  onClick: () -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()

  val scale by
    animateFloatAsState(
      targetValue = if (isPressed && enabled) 0.91f else 1f,
      animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
      label = "button_scale",
    )

  val colorScheme = MaterialTheme.colorScheme
  val targetBg =
    when (kind) {
      CalcButtonKind.DIGIT -> colorScheme.surface
      CalcButtonKind.OPERATOR -> colorScheme.primaryContainer
      CalcButtonKind.EQUALS -> colorScheme.primary
      CalcButtonKind.SCIENTIFIC -> colorScheme.surfaceVariant
      CalcButtonKind.SCIENTIFIC_ACTIVE -> colorScheme.primary
      CalcButtonKind.UTILITY -> colorScheme.surfaceContainerHighest
      CalcButtonKind.CLEAR -> colorScheme.tertiaryContainer
    }

  val targetContent =
    when (kind) {
      CalcButtonKind.DIGIT -> colorScheme.onSurface
      CalcButtonKind.OPERATOR -> colorScheme.onPrimaryContainer
      CalcButtonKind.EQUALS -> colorScheme.onPrimary
      CalcButtonKind.SCIENTIFIC -> colorScheme.onSecondaryContainer
      CalcButtonKind.SCIENTIFIC_ACTIVE -> colorScheme.onPrimary
      CalcButtonKind.UTILITY -> colorScheme.onSecondaryContainer
      CalcButtonKind.CLEAR -> colorScheme.onTertiaryContainer
    }

  val backgroundColor by animateColorAsState(targetValue = targetBg, label = "button_bg")
  val contentColor by animateColorAsState(targetValue = targetContent, label = "button_fg")

  val border =
    when (kind) {
      CalcButtonKind.DIGIT -> BorderStroke(1.dp, colorScheme.outline)
      CalcButtonKind.OPERATOR -> BorderStroke(1.dp, colorScheme.outlineVariant)
      else -> null
    }

  val elevation =
    when (kind) {
      CalcButtonKind.EQUALS -> 4.dp
      CalcButtonKind.DIGIT -> 1.dp
      else -> 0.dp
    }

  val isMono = kind == CalcButtonKind.DIGIT || kind == CalcButtonKind.OPERATOR || kind == CalcButtonKind.EQUALS
  val fontSizeSp =
    when {
      kind == CalcButtonKind.DIGIT -> (diameter.value * 0.36f).coerceIn(18f, 26f).sp
      kind == CalcButtonKind.OPERATOR || kind == CalcButtonKind.EQUALS ->
        (diameter.value * 0.40f).coerceIn(20f, 28f).sp
      label.length >= 4 -> (diameter.value * 0.21f).coerceIn(11f, 14f).sp
      label.length == 3 -> (diameter.value * 0.24f).coerceIn(12f, 16f).sp
      else -> (diameter.value * 0.28f).coerceIn(14f, 19f).sp
    }

  Surface(
    onClick = {
      if (enabled) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onClick()
      }
    },
    enabled = enabled,
    shape = CircleShape,
    color = if (enabled) backgroundColor else backgroundColor.copy(alpha = 0.55f),
    contentColor = if (enabled) contentColor else contentColor.copy(alpha = 0.45f),
    border = border,
    shadowElevation = if (enabled) elevation else 0.dp,
    interactionSource = interactionSource,
    modifier =
      Modifier.minimumInteractiveComponentSize()
        .size(diameter)
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .testTag(testTag)
        .semantics { contentDescription = accessibilityLabel },
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          modifier = Modifier.size((diameter * 0.36f).coerceIn(18.dp, 24.dp)),
        )
      } else {
        Text(
          text = label,
          fontFamily = if (isMono) JetBrainsMonoFamily else PlusJakartaSansFamily,
          fontWeight =
            when (kind) {
              CalcButtonKind.DIGIT -> FontWeight.Medium
              CalcButtonKind.EQUALS,
              CalcButtonKind.OPERATOR,
              CalcButtonKind.CLEAR -> FontWeight.SemiBold
              else -> FontWeight.SemiBold
            },
          fontSize = fontSizeSp,
          maxLines = 1,
          overflow = TextOverflow.Clip,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}
