package com.example.calculator

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class CalculationHistoryItem(
  val id: Long,
  val expression: String,
  val resultDisplay: String,
  val resultRaw: String,
  val angleMode: AngleMode,
)

data class CalculatorUiState(
  val expression: String = "",
  val livePreview: String = "",
  val error: CalcErrorType? = null,
  val angleMode: AngleMode = AngleMode.DEG,
  val isSecondMode: Boolean = false,
  val justEvaluated: Boolean = false,
  val lastAnswer: Double? = null,
  val lastAnswerDisplay: String? = null,
  val history: List<CalculationHistoryItem> = emptyList(),
  val showHistorySheet: Boolean = false,
)

class CalculatorViewModel : ViewModel() {

  private val _uiState = MutableStateFlow(CalculatorUiState())
  val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

  private var nextHistoryId = 1L

  fun onDigit(digit: String) {
    updateExpression { state ->
      val base = if (state.justEvaluated) "" else state.expression
      val updated =
        if (base.isEmpty()) {
          digit
        } else {
          // Prevent redundant leading zeros in a number segment (e.g. "00" -> "0", "05" -> "5")
          val prevStart = findTrailingNumberStart(base)
          if (prevStart >= 0 && base.substring(prevStart) == "0") {
            base.substring(0, prevStart) + digit
          } else {
            base + digit
          }
        }
      state.copy(expression = updated, justEvaluated = false, error = null)
    }
  }

  fun onDecimal() {
    updateExpression { state ->
      val base = if (state.justEvaluated) "" else state.expression
      val numStart = findTrailingNumberStart(base)
      val updated =
        if (numStart >= 0) {
          val segment = base.substring(numStart)
          if (segment.contains('.') || segment.contains('E')) {
            base
          } else {
            "$base."
          }
        } else {
          "${base}0."
        }
      state.copy(expression = updated, justEvaluated = false, error = null)
    }
  }

  fun onOperator(op: String) {
    updateExpression { state ->
      val expr = state.expression
      if (expr.isEmpty()) {
        return@updateExpression if (op == "−") {
          state.copy(expression = "−", justEvaluated = false, error = null)
        } else {
          state
        }
      }

      val lastChar = expr.last()
      if (lastChar == '(') {
        return@updateExpression if (op == "−") {
          state.copy(expression = "$expr−", justEvaluated = false, error = null)
        } else {
          state
        }
      }

      val updated =
        if (isBinaryOperator(lastChar)) {
          if (op == "−" && (lastChar == '×' || lastChar == '÷' || lastChar == '^')) {
            "$expr−"
          } else if (expr.length >= 2 && lastChar == '−' && isBinaryOperator(expr[expr.length - 2])) {
            // e.g. "5×−" replaced with "+" -> "5+"
            expr.dropLast(2) + op
          } else if (expr.length == 1 && lastChar == '−') {
            // Do not replace standalone leading unary minus with +, ×, ÷, ^
            if (op == "−") expr else expr
          } else {
            expr.dropLast(1) + op
          }
        } else {
          expr + op
        }

      state.copy(expression = updated, justEvaluated = false, error = null)
    }
  }

  fun onFunction(functionToken: String) {
    updateExpression { state ->
      val base = if (state.justEvaluated) "" else state.expression
      state.copy(expression = base + functionToken, justEvaluated = false, error = null)
    }
  }

  fun onConstant(symbol: String) {
    updateExpression { state ->
      if (symbol == "Ans" && state.lastAnswer == null) return@updateExpression state
      val base = if (state.justEvaluated) "" else state.expression
      state.copy(expression = base + symbol, justEvaluated = false, error = null)
    }
  }

  fun onOpenParen() {
    updateExpression { state ->
      val base = if (state.justEvaluated) "" else state.expression
      state.copy(expression = "$base(", justEvaluated = false, error = null)
    }
  }

  fun onCloseParen() {
    updateExpression { state ->
      val expr = state.expression
      if (expr.isEmpty()) return@updateExpression state
      val openCount = expr.count { it == '(' }
      val closeCount = expr.count { it == ')' }
      if (openCount <= closeCount) return@updateExpression state
      val last = expr.last()
      if (last == '(' || isBinaryOperator(last)) return@updateExpression state
      state.copy(expression = "$expr)", justEvaluated = false, error = null)
    }
  }

  fun onPercent() {
    updateExpression { state ->
      val expr = state.expression
      if (!canAppendPostfix(expr)) return@updateExpression state
      state.copy(expression = "$expr%", justEvaluated = false, error = null)
    }
  }

  fun onFactorial() {
    updateExpression { state ->
      val expr = state.expression
      if (!canAppendPostfix(expr)) return@updateExpression state
      state.copy(expression = "$expr!", justEvaluated = false, error = null)
    }
  }

  fun onSquare() {
    updateExpression { state ->
      val expr = state.expression
      if (!canAppendPostfix(expr)) return@updateExpression state
      state.copy(expression = "$expr^2", justEvaluated = false, error = null)
    }
  }

  fun onReciprocal() {
    updateExpression { state ->
      val expr = state.expression
      if (expr.isEmpty()) {
        return@updateExpression state.copy(expression = "1÷(", justEvaluated = false, error = null)
      }
      if (state.justEvaluated) {
        return@updateExpression state.copy(
          expression = "1÷($expr)",
          justEvaluated = false,
          error = null,
        )
      }
      val last = expr.last()
      if (last == '(' || isBinaryOperator(last)) {
        return@updateExpression state.copy(
          expression = "${expr}1÷(",
          justEvaluated = false,
          error = null,
        )
      }
      val start = findTrailingNumberStart(expr)
      val updated =
        if (start >= 0) {
          val prefix = expr.substring(0, start)
          val num = expr.substring(start)
          "${prefix}1÷($num)"
        } else {
          "${expr}×1÷("
        }
      state.copy(expression = updated, justEvaluated = false, error = null)
    }
  }

  fun onToggleSign() {
    updateExpression { state ->
      val expr = state.expression
      if (expr.isEmpty()) {
        return@updateExpression state.copy(expression = "−", justEvaluated = false, error = null)
      }
      if (state.justEvaluated) {
        val toggled = if (expr.startsWith("−")) expr.drop(1) else "−$expr"
        return@updateExpression state.copy(
          expression = toggled,
          justEvaluated = false,
          error = null,
        )
      }
      val last = expr.last()
      if (last == '−' && (expr.length == 1 || expr[expr.length - 2] == '(' || isBinaryOperator(expr[expr.length - 2]))) {
        return@updateExpression state.copy(
          expression = expr.dropLast(1),
          justEvaluated = false,
          error = null,
        )
      }
      if (last == '(' || isBinaryOperator(last)) {
        return@updateExpression state.copy(
          expression = "$expr−",
          justEvaluated = false,
          error = null,
        )
      }
      val numStart = findTrailingNumberStart(expr)
      if (numStart >= 0) {
        val prefix = expr.substring(0, numStart)
        val num = expr.substring(numStart)
        val updated =
          if (prefix.endsWith("(−")) {
            prefix.dropLast(2) + num
          } else if (prefix == "−") {
            num
          } else {
            "$prefix(−$num"
          }
        return@updateExpression state.copy(expression = updated, justEvaluated = false, error = null)
      }
      state.copy(expression = "$expr×(−", justEvaluated = false, error = null)
    }
  }

  fun onBackspace() {
    updateExpression { state ->
      val expr = state.expression
      if (expr.isEmpty()) return@updateExpression state
      if (state.justEvaluated) {
        return@updateExpression state.copy(
          expression = "",
          livePreview = "",
          error = null,
          justEvaluated = false,
        )
      }
      val multiTokens =
        listOf(
          "sin⁻¹(",
          "cos⁻¹(",
          "tan⁻¹(",
          "sin(",
          "cos(",
          "tan(",
          "log(",
          "ln(",
          "abs(",
          "10^(",
          "e^(",
          "√(",
          "∛(",
          "Ans",
        )
      val matchedToken = multiTokens.firstOrNull { expr.endsWith(it) }
      val updated =
        if (matchedToken != null) {
          expr.dropLast(matchedToken.length)
        } else {
          expr.dropLast(1)
        }
      state.copy(expression = updated, error = null)
    }
  }

  fun onClear() {
    _uiState.update {
      it.copy(
        expression = "",
        livePreview = "",
        error = null,
        justEvaluated = false,
      )
    }
  }

  fun onEquals() {
    val current = _uiState.value
    if (current.expression.isBlank()) return

    val result =
      CalculatorEngine.evaluate(
        expression = current.expression,
        angleMode = current.angleMode,
        lastAnswer = current.lastAnswer,
        autoCloseParens = true,
      )

    when (result) {
      is EvalResult.Success -> {
        val balancedExpr = closeMissingParensForHistory(current.expression)
        val rawExpressionDisplay = result.formattedRaw.replace('-', '−')
        val newHistoryItem =
          CalculationHistoryItem(
            id = nextHistoryId++,
            expression = balancedExpr,
            resultDisplay = result.formattedDisplay,
            resultRaw = rawExpressionDisplay,
            angleMode = current.angleMode,
          )
        _uiState.update { state ->
          state.copy(
            expression = rawExpressionDisplay,
            livePreview = "",
            error = null,
            justEvaluated = true,
            lastAnswer = result.value,
            lastAnswerDisplay = result.formattedDisplay,
            history = listOf(newHistoryItem) + state.history.take(49),
          )
        }
      }
      is EvalResult.Error -> {
        _uiState.update { state ->
          state.copy(
            error = result.type,
            livePreview = "",
            justEvaluated = false,
          )
        }
      }
    }
  }

  fun onToggleAngleMode() {
    updateExpression { state ->
      val nextMode = if (state.angleMode == AngleMode.DEG) AngleMode.RAD else AngleMode.DEG
      state.copy(angleMode = nextMode, error = null)
    }
  }

  fun onToggleSecondMode() {
    _uiState.update { it.copy(isSecondMode = !it.isSecondMode) }
  }

  fun onSetHistoryVisible(visible: Boolean) {
    _uiState.update { it.copy(showHistorySheet = visible) }
  }

  fun onSelectHistoryItem(item: CalculationHistoryItem, useResult: Boolean) {
    updateExpression { state ->
      val text = if (useResult) item.resultRaw else item.expression
      state.copy(
        expression = text,
        justEvaluated = useResult,
        error = null,
        showHistorySheet = false,
      )
    }
  }

  fun onClearHistory() {
    _uiState.update { it.copy(history = emptyList()) }
  }

  private fun updateExpression(transform: (CalculatorUiState) -> CalculatorUiState) {
    _uiState.update { prev ->
      val next = transform(prev)
      val preview =
        if (next.expression.isBlank() || next.justEvaluated) {
          ""
        } else {
          computeLivePreview(next.expression, next.angleMode, next.lastAnswer)
        }
      next.copy(livePreview = preview)
    }
  }

  private fun computeLivePreview(
    expression: String,
    angleMode: AngleMode,
    lastAnswer: Double?,
  ): String {
    // Only show preview if expression actually has an operator, function, constant, or parens
    val hasOperation =
      expression.any {
        it in setOf('+', '−', '×', '÷', '^', '!', '%', '(', 'π', 'e', '√', '∛')
      } || expression.contains("Ans")
    if (!hasOperation) return ""

    return when (
      val res =
        CalculatorEngine.evaluate(
          expression = expression,
          angleMode = angleMode,
          lastAnswer = lastAnswer,
          autoCloseParens = true,
        )
    ) {
      is EvalResult.Success -> res.formattedDisplay
      is EvalResult.Error -> ""
    }
  }

  private fun closeMissingParensForHistory(expr: String): String {
    val open = expr.count { it == '(' }
    val close = expr.count { it == ')' }
    return if (open > close) expr + ")".repeat(open - close) else expr
  }

  private fun isBinaryOperator(ch: Char): Boolean {
    return ch == '+' || ch == '−' || ch == '-' || ch == '×' || ch == '÷' || ch == '^'
  }

  private fun canAppendPostfix(expr: String): Boolean {
    if (expr.isEmpty()) return false
    val last = expr.last()
    return last.isDigit() || last == ')' || last == 'π' || last == 'e' || last == 's' || last == '%' || last == '!'
  }

  private fun findTrailingNumberStart(expr: String): Int {
    if (expr.isEmpty()) return -1
    var i = expr.length - 1
    if (!expr[i].isDigit() && expr[i] != '.') return -1
    while (i >= 0 && (expr[i].isDigit() || expr[i] == '.')) {
      i--
    }
    return i + 1
  }
}
