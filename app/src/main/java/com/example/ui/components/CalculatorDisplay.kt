package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.calculator.AngleMode
import com.example.calculator.CalcErrorType
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlusJakartaSansFamily

@Composable
fun CalculatorDisplay(
  expression: String,
  livePreview: String,
  error: CalcErrorType?,
  angleMode: AngleMode,
  isSecondMode: Boolean,
  lastAnswerDisplay: String?,
  hasHistory: Boolean,
  onToggleAngleMode: () -> Unit,
  onInsertAns: () -> Unit,
  onCopyResult: () -> Unit,
  onOpenHistory: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  val scrollState = rememberScrollState()

  LaunchedEffect(expression) {
    scrollState.animateScrollTo(scrollState.maxValue)
  }

  Surface(
    shape = RoundedCornerShape(28.dp),
    color = colorScheme.surface,
    border = BorderStroke(1.dp, colorScheme.outline),
    shadowElevation = 2.dp,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      verticalArrangement = Arrangement.SpaceBetween,
      modifier =
        Modifier.background(
            Brush.verticalGradient(
              colors = listOf(colorScheme.surface, colorScheme.surfaceContainerLow)
            )
          )
          .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
      // Top control strip inside display card
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            onClick = onToggleAngleMode,
            shape = CircleShape,
            color = colorScheme.primaryContainer,
            contentColor = colorScheme.onPrimaryContainer,
            modifier = Modifier.testTag("display_angle_mode_pill"),
          ) {
            Text(
              text =
                if (angleMode == AngleMode.DEG) {
                  stringResource(R.string.angle_mode_deg)
                } else {
                  stringResource(R.string.angle_mode_rad)
                },
              fontFamily = PlusJakartaSansFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }

          AnimatedVisibility(
            visible = isSecondMode,
            enter = fadeIn(),
            exit = fadeOut(),
          ) {
            Surface(
              shape = CircleShape,
              color = colorScheme.primary,
              contentColor = colorScheme.onPrimary,
            ) {
              Text(
                text = "2nd",
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              )
            }
          }

          AnimatedVisibility(
            visible = lastAnswerDisplay != null,
            enter = fadeIn(),
            exit = fadeOut(),
          ) {
            Surface(
              onClick = onInsertAns,
              shape = CircleShape,
              color = colorScheme.surfaceVariant,
              contentColor = colorScheme.onSecondaryContainer,
              modifier = Modifier.testTag("ans_chip"),
            ) {
              Text(
                text = "Ans",
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              )
            }
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          if (expression.isNotEmpty() || livePreview.isNotEmpty()) {
            IconButton(
              onClick = onCopyResult,
              modifier = Modifier.minimumInteractiveComponentSize().size(40.dp).testTag("copy_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = stringResource(R.string.copy_result_desc),
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp),
              )
            }
          }

          Surface(
            onClick = onOpenHistory,
            shape = CircleShape,
            color = if (hasHistory) colorScheme.primaryContainer.copy(alpha = 0.65f) else colorScheme.surfaceVariant,
            contentColor = if (hasHistory) colorScheme.primary else colorScheme.onSurfaceVariant,
            modifier = Modifier.minimumInteractiveComponentSize().size(40.dp).testTag("history_button"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = stringResource(R.string.history_toggle),
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Primary Expression & Result Readout
      Column(
        horizontalAlignment = Alignment.End,
        modifier = Modifier.fillMaxWidth(),
      ) {
        val exprFontSize =
          when {
            expression.length > 22 -> 24.sp
            expression.length > 14 -> 30.sp
            expression.length > 9 -> 36.sp
            else -> 44.sp
          }

        Box(
          contentAlignment = Alignment.CenterEnd,
          modifier = Modifier.fillMaxWidth().horizontalScroll(scrollState),
        ) {
          Text(
            text = expression.ifEmpty { "0" },
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Medium,
            fontSize = exprFontSize,
            lineHeight = (exprFontSize.value * 1.18f).sp,
            color =
              if (expression.isEmpty()) {
                colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
              } else {
                colorScheme.onSurface
              },
            maxLines = 1,
            textAlign = TextAlign.End,
            modifier = Modifier.testTag("calculator_display_expression"),
          )
        }

        Spacer(modifier = Modifier.height(6.dp))

        val errorText =
          when (error) {
            CalcErrorType.SYNTAX -> stringResource(R.string.error_syntax)
            CalcErrorType.DIVIDE_BY_ZERO -> stringResource(R.string.error_divide_by_zero)
            CalcErrorType.DOMAIN -> stringResource(R.string.error_domain)
            CalcErrorType.OVERFLOW -> stringResource(R.string.error_overflow)
            null -> null
          }

        Box(
          contentAlignment = Alignment.CenterEnd,
          modifier = Modifier.fillMaxWidth().height(28.dp),
        ) {
          if (errorText != null) {
            Text(
              text = errorText,
              fontFamily = PlusJakartaSansFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 15.sp,
              color = colorScheme.error,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("calculator_error_text"),
            )
          } else if (livePreview.isNotEmpty()) {
            Text(
              text = "= $livePreview",
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Normal,
              fontSize = 20.sp,
              color = colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("calculator_live_preview"),
            )
          }
        }
      }
    }
  }
}
