package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.calculator.AngleMode
import com.example.calculator.CalculatorUiState
import com.example.calculator.CalculatorViewModel
import com.example.ui.components.CalcButtonKind
import com.example.ui.components.CalculatorDisplay
import com.example.ui.components.CircularCalcButton
import com.example.ui.components.HistoryBottomSheet
import kotlinx.coroutines.launch

private data class CalcKeySpec(
  val label: String,
  val kind: CalcButtonKind,
  val testTag: String,
  val accessibilityLabel: String = label,
  val icon: ImageVector? = null,
  val enabled: Boolean = true,
  val onClick: () -> Unit,
)

@Composable
fun CalculatorScreen(viewModel: CalculatorViewModel = viewModel()) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val clipboardManager = LocalClipboardManager.current
  val scope = rememberCoroutineScope()
  val copiedMessage = stringResource(R.string.copied_toast)

  val onCopy: () -> Unit = {
    val textToCopy = state.livePreview.ifEmpty { state.expression }
    if (textToCopy.isNotEmpty()) {
      clipboardManager.setText(AnnotatedString(textToCopy))
      scope.launch {
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(copiedMessage)
      }
    }
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
  ) { innerPadding ->
    BoxWithConstraints(
      contentAlignment = Alignment.TopCenter,
      modifier =
        Modifier.fillMaxSize()
          .padding(innerPadding)
          .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
      val isWideOrLandscape = maxWidth >= 600.dp || maxWidth > maxHeight

      if (isWideOrLandscape) {
        WideCalculatorLayout(
          state = state,
          viewModel = viewModel,
          onCopy = onCopy,
          availableWidth = maxWidth,
          availableHeight = maxHeight,
        )
      } else {
        PortraitCalculatorLayout(
          state = state,
          viewModel = viewModel,
          onCopy = onCopy,
          availableWidth = maxWidth,
          availableHeight = maxHeight,
        )
      }
    }
  }

  if (state.showHistorySheet) {
    HistoryBottomSheet(
      history = state.history,
      onDismiss = { viewModel.onSetHistoryVisible(false) },
      onSelectItem = { item, useResult -> viewModel.onSelectHistoryItem(item, useResult) },
      onClearHistory = { viewModel.onClearHistory() },
    )
  }
}

@Composable
private fun PortraitCalculatorLayout(
  state: CalculatorUiState,
  viewModel: CalculatorViewModel,
  onCopy: () -> Unit,
  availableWidth: Dp,
  availableHeight: Dp,
) {
  val spacing = if (availableWidth >= 380.dp) 10.dp else 8.dp
  val boundedWidth = minOf(availableWidth, 480.dp)
  val widthDiameter = (boundedWidth - spacing * 4) / 5

  val minDisplayHeight = 148.dp
  val displayGap = 14.dp
  val maxKeypadHeight = (availableHeight - minDisplayHeight - displayGap).coerceAtLeast(0.dp)
  val heightDiameter = (maxKeypadHeight - spacing * 6) / 7

  val needsScroll = heightDiameter < 48.dp
  val diameter =
    if (needsScroll) {
      widthDiameter.coerceIn(48.dp, 68.dp)
    } else {
      minOf(widthDiameter, heightDiameter).coerceIn(48.dp, 68.dp)
    }

  val rows = buildPortraitRows(state, viewModel, stringResource(R.string.backspace_desc))

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier =
      Modifier.widthIn(max = 480.dp)
        .fillMaxSize()
        .then(if (needsScroll) Modifier.verticalScroll(rememberScrollState()) else Modifier),
  ) {
    CalculatorDisplay(
      expression = state.expression,
      livePreview = state.livePreview,
      error = state.error,
      angleMode = state.angleMode,
      isSecondMode = state.isSecondMode,
      lastAnswerDisplay = state.lastAnswerDisplay,
      hasHistory = state.history.isNotEmpty(),
      onToggleAngleMode = { viewModel.onToggleAngleMode() },
      onInsertAns = { viewModel.onConstant("Ans") },
      onCopyResult = onCopy,
      onOpenHistory = { viewModel.onSetHistoryVisible(true) },
      modifier =
        if (needsScroll) {
          Modifier.fillMaxWidth().height(minDisplayHeight)
        } else {
          Modifier.fillMaxWidth().weight(1f)
        },
    )

    Spacer(modifier = Modifier.height(displayGap))

    CircularKeyGrid(
      rows = rows,
      diameter = diameter,
      spacing = spacing,
    )
  }
}

@Composable
private fun WideCalculatorLayout(
  state: CalculatorUiState,
  viewModel: CalculatorViewModel,
  onCopy: () -> Unit,
  availableWidth: Dp,
  availableHeight: Dp,
) {
  val paneGap = 16.dp
  val leftWidth = (availableWidth - paneGap) * 0.48f
  val rightWidth = (availableWidth - paneGap) * 0.52f
  val spacing = 8.dp

  val sciRows = buildScientificRows(state, viewModel)
  val stdRows = buildStandardRows(viewModel, stringResource(R.string.backspace_desc))

  val leftWidthDia = (leftWidth - spacing * 4) / 5
  val leftHeightDia = ((availableHeight * 0.55f) - spacing * 2) / 3
  val sciDiameter = minOf(leftWidthDia, leftHeightDia).coerceIn(48.dp, 62.dp)

  val rightWidthDia = (rightWidth - spacing * 3) / 4
  val rightHeightDia = (availableHeight - spacing * 4) / 5
  val stdDiameter = minOf(rightWidthDia, rightHeightDia).coerceIn(48.dp, 72.dp)

  Row(
    horizontalArrangement = Arrangement.spacedBy(paneGap),
    verticalAlignment = Alignment.Bottom,
    modifier = Modifier.fillMaxSize(),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier.weight(0.48f).fillMaxHeight(),
    ) {
      CalculatorDisplay(
        expression = state.expression,
        livePreview = state.livePreview,
        error = state.error,
        angleMode = state.angleMode,
        isSecondMode = state.isSecondMode,
        lastAnswerDisplay = state.lastAnswerDisplay,
        hasHistory = state.history.isNotEmpty(),
        onToggleAngleMode = { viewModel.onToggleAngleMode() },
        onInsertAns = { viewModel.onConstant("Ans") },
        onCopyResult = onCopy,
        onOpenHistory = { viewModel.onSetHistoryVisible(true) },
        modifier = Modifier.fillMaxWidth().weight(1f),
      )

      Spacer(modifier = Modifier.height(10.dp))

      CircularKeyGrid(
        rows = sciRows,
        diameter = sciDiameter,
        spacing = spacing,
      )
    }

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Bottom,
      modifier = Modifier.weight(0.52f).fillMaxHeight(),
    ) {
      CircularKeyGrid(
        rows = stdRows,
        diameter = stdDiameter,
        spacing = spacing,
      )
    }
  }
}

@Composable
private fun CircularKeyGrid(
  rows: List<List<CalcKeySpec>>,
  diameter: Dp,
  spacing: Dp,
) {
  Column(
    verticalArrangement = Arrangement.spacedBy(spacing),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    rows.forEach { row ->
      Row(
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        row.forEach { key ->
          CircularCalcButton(
            label = key.label,
            kind = key.kind,
            diameter = diameter,
            testTag = key.testTag,
            accessibilityLabel = key.accessibilityLabel,
            icon = key.icon,
            enabled = key.enabled,
            onClick = key.onClick,
          )
        }
      }
    }
  }
}

private fun buildScientificRows(
  state: CalculatorUiState,
  vm: CalculatorViewModel,
): List<List<CalcKeySpec>> {
  val second = state.isSecondMode
  val angleLabel = if (state.angleMode == AngleMode.DEG) "DEG" else "RAD"

  return listOf(
    listOf(
      CalcKeySpec(
        label = "2nd",
        kind = if (second) CalcButtonKind.SCIENTIFIC_ACTIVE else CalcButtonKind.SCIENTIFIC,
        testTag = "btn_second",
        accessibilityLabel = "Second functions",
        onClick = { vm.onToggleSecondMode() },
      ),
      CalcKeySpec(
        label = angleLabel,
        kind =
          if (state.angleMode == AngleMode.RAD) {
            CalcButtonKind.SCIENTIFIC_ACTIVE
          } else {
            CalcButtonKind.SCIENTIFIC
          },
        testTag = "btn_angle_mode",
        accessibilityLabel = "Angle mode $angleLabel",
        onClick = { vm.onToggleAngleMode() },
      ),
      CalcKeySpec(
        label = if (second) "sin⁻¹" else "sin",
        kind = CalcButtonKind.SCIENTIFIC,
        testTag = if (second) "btn_asin" else "btn_sin",
        accessibilityLabel = if (second) "Inverse sine" else "Sine",
        onClick = { vm.onFunction(if (second) "sin⁻¹(" else "sin(") },
      ),
      CalcKeySpec(
        label = if (second) "cos⁻¹" else "cos",
        kind = CalcButtonKind.SCIENTIFIC,
        testTag = if (second) "btn_acos" else "btn_cos",
        accessibilityLabel = if (second) "Inverse cosine" else "Cosine",
        onClick = { vm.onFunction(if (second) "cos⁻¹(" else "cos(") },
      ),
      CalcKeySpec(
        label = if (second) "tan⁻¹" else "tan",
        kind = CalcButtonKind.SCIENTIFIC,
        testTag = if (second) "btn_atan" else "btn_tan",
        accessibilityLabel = if (second) "Inverse tangent" else "Tangent",
        onClick = { vm.onFunction(if (second) "tan⁻¹(" else "tan(") },
      ),
    ),
    listOf(
      CalcKeySpec(
        label = if (second) "x²" else "xʸ",
        kind = CalcButtonKind.SCIENTIFIC,
        testTag = if (second) "btn_square" else "btn_power",
        accessibilityLabel = if (second) "Square" else "Power",
        onClick = { if (second) vm.onSquare() else vm.onOperator("^") },
      ),
      CalcKeySpec(
        label = if (second) "10ˣ" else "log",
        kind = CalcButtonKind.SCIENTIFIC,
        testTag = if (second) "btn_ten_pow" else "btn_log",
        accessibilityLabel = if (second) "Ten to the power of x" else "Logarithm base 10",
        onClick = { vm.onFunction(if (second) "10^(" else "log(") },
      ),
      CalcKeySpec(
        label = if (second) "eˣ" else "ln",
        kind = CalcButtonKind.SCIENTIFIC,
        testTag = if (second) "btn_exp" else "btn_ln",
        accessibilityLabel = if (second) "Exponential e to the x" else "Natural logarithm",
        onClick = { vm.onFunction(if (second) "e^(" else "ln(") },
      ),
      CalcKeySpec(
        label = "(",
        kind = CalcButtonKind.SCIENTIFIC,
        testTag = "btn_open_paren",
        accessibilityLabel = "Open parenthesis",
        onClick = { vm.onOpenParen() },
      ),
      CalcKeySpec(
        label = ")",
        kind = CalcButtonKind.SCIENTIFIC,
        testTag = "btn_close_paren",
        accessibilityLabel = "Close parenthesis",
        onClick = { vm.onCloseParen() },
      ),
    ),
    listOf(
      CalcKeySpec(
        label = if (second) "∛" else "√",
        kind = CalcButtonKind.SCIENTIFIC,
        testTag = if (second) "btn_cbrt" else "btn_sqrt",
        accessibilityLabel = if (second) "Cube root" else "Square root",
        onClick = { vm.onFunction(if (second) "∛(" else "√(") },
      ),
      CalcKeySpec(
        label = if (second) "|x|" else "x!",
        kind = CalcButtonKind.SCIENTIFIC,
        testTag = if (second) "btn_abs" else "btn_factorial",
        accessibilityLabel = if (second) "Absolute value" else "Factorial",
        onClick = { if (second) vm.onFunction("abs(") else vm.onFactorial() },
      ),
      CalcKeySpec(
        label = if (second) "Ans" else "1/x",
        kind = CalcButtonKind.SCIENTIFIC,
        testTag = if (second) "btn_ans" else "btn_reciprocal",
        accessibilityLabel = if (second) "Previous answer" else "Reciprocal",
        enabled = if (second) state.lastAnswer != null else true,
        onClick = { if (second) vm.onConstant("Ans") else vm.onReciprocal() },
      ),
      CalcKeySpec(
        label = "π",
        kind = CalcButtonKind.SCIENTIFIC,
        testTag = "btn_pi",
        accessibilityLabel = "Pi",
        onClick = { vm.onConstant("π") },
      ),
      CalcKeySpec(
        label = "e",
        kind = CalcButtonKind.SCIENTIFIC,
        testTag = "btn_e",
        accessibilityLabel = "Euler number e",
        onClick = { vm.onConstant("e") },
      ),
    ),
  )
}

private fun buildStandardRows(
  vm: CalculatorViewModel,
  backspaceDesc: String,
): List<List<CalcKeySpec>> {
  return listOf(
    listOf(
      CalcKeySpec(
        label = "AC",
        kind = CalcButtonKind.CLEAR,
        testTag = "btn_clear",
        accessibilityLabel = "All clear",
        onClick = { vm.onClear() },
      ),
      CalcKeySpec(
        label = "⌫",
        kind = CalcButtonKind.UTILITY,
        testTag = "btn_backspace",
        accessibilityLabel = backspaceDesc,
        icon = Icons.AutoMirrored.Rounded.Backspace,
        onClick = { vm.onBackspace() },
      ),
      CalcKeySpec(
        label = "%",
        kind = CalcButtonKind.UTILITY,
        testTag = "btn_percent",
        accessibilityLabel = "Percent",
        onClick = { vm.onPercent() },
      ),
      CalcKeySpec(
        label = "÷",
        kind = CalcButtonKind.OPERATOR,
        testTag = "btn_divide",
        accessibilityLabel = "Divide",
        onClick = { vm.onOperator("÷") },
      ),
    ),
    listOf(
      CalcKeySpec("7", CalcButtonKind.DIGIT, "btn_7", onClick = { vm.onDigit("7") }),
      CalcKeySpec("8", CalcButtonKind.DIGIT, "btn_8", onClick = { vm.onDigit("8") }),
      CalcKeySpec("9", CalcButtonKind.DIGIT, "btn_9", onClick = { vm.onDigit("9") }),
      CalcKeySpec(
        label = "×",
        kind = CalcButtonKind.OPERATOR,
        testTag = "btn_multiply",
        accessibilityLabel = "Multiply",
        onClick = { vm.onOperator("×") },
      ),
    ),
    listOf(
      CalcKeySpec("4", CalcButtonKind.DIGIT, "btn_4", onClick = { vm.onDigit("4") }),
      CalcKeySpec("5", CalcButtonKind.DIGIT, "btn_5", onClick = { vm.onDigit("5") }),
      CalcKeySpec("6", CalcButtonKind.DIGIT, "btn_6", onClick = { vm.onDigit("6") }),
      CalcKeySpec(
        label = "−",
        kind = CalcButtonKind.OPERATOR,
        testTag = "btn_subtract",
        accessibilityLabel = "Subtract",
        onClick = { vm.onOperator("−") },
      ),
    ),
    listOf(
      CalcKeySpec("1", CalcButtonKind.DIGIT, "btn_1", onClick = { vm.onDigit("1") }),
      CalcKeySpec("2", CalcButtonKind.DIGIT, "btn_2", onClick = { vm.onDigit("2") }),
      CalcKeySpec("3", CalcButtonKind.DIGIT, "btn_3", onClick = { vm.onDigit("3") }),
      CalcKeySpec(
        label = "+",
        kind = CalcButtonKind.OPERATOR,
        testTag = "btn_add",
        accessibilityLabel = "Add",
        onClick = { vm.onOperator("+") },
      ),
    ),
    listOf(
      CalcKeySpec(
        label = "±",
        kind = CalcButtonKind.DIGIT,
        testTag = "btn_toggle_sign",
        accessibilityLabel = "Toggle sign",
        onClick = { vm.onToggleSign() },
      ),
      CalcKeySpec("0", CalcButtonKind.DIGIT, "btn_0", onClick = { vm.onDigit("0") }),
      CalcKeySpec(
        label = ".",
        kind = CalcButtonKind.DIGIT,
        testTag = "btn_decimal",
        accessibilityLabel = "Decimal point",
        onClick = { vm.onDecimal() },
      ),
      CalcKeySpec(
        label = "=",
        kind = CalcButtonKind.EQUALS,
        testTag = "btn_equals",
        accessibilityLabel = "Equals",
        onClick = { vm.onEquals() },
      ),
    ),
  )
}

private fun buildPortraitRows(
  state: CalculatorUiState,
  vm: CalculatorViewModel,
  backspaceDesc: String,
): List<List<CalcKeySpec>> {
  val sciRows = buildScientificRows(state, vm)
  val stdRows = buildStandardRows(vm, backspaceDesc)
  val leftColKeys = sciRows[2] // √/∛, x!/|x|, 1/x/Ans, π, e

  return listOf(
    sciRows[0],
    sciRows[1],
    listOf(leftColKeys[0]) + stdRows[0],
    listOf(leftColKeys[1]) + stdRows[1],
    listOf(leftColKeys[2]) + stdRows[2],
    listOf(leftColKeys[3]) + stdRows[3],
    listOf(leftColKeys[4]) + stdRows[4],
  )
}
