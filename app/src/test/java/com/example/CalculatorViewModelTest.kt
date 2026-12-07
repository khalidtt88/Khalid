package com.example

import com.example.calculator.AngleMode
import com.example.calculator.CalcErrorType
import com.example.calculator.CalculatorViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorViewModelTest {

  @Test
  fun `input digits and evaluate adds to history`() {
    val vm = CalculatorViewModel()
    vm.onDigit("1")
    vm.onDigit("2")
    vm.onOperator("+")
    vm.onDigit("8")
    assertEquals("20", vm.uiState.value.livePreview)

    vm.onEquals()
    val state = vm.uiState.value
    assertEquals("20", state.expression)
    assertTrue(state.justEvaluated)
    assertEquals(1, state.history.size)
    assertEquals("12+8", state.history.first().expression)
    assertEquals("20", state.history.first().resultDisplay)
  }

  @Test
  fun `backspace removes entire function token`() {
    val vm = CalculatorViewModel()
    vm.onDigit("2")
    vm.onFunction("sin⁻¹(")
    assertEquals("2sin⁻¹(", vm.uiState.value.expression)
    vm.onBackspace()
    assertEquals("2", vm.uiState.value.expression)
  }

  @Test
  fun `angle mode toggle updates live preview`() {
    val vm = CalculatorViewModel()
    vm.onFunction("sin(")
    vm.onDigit("9")
    vm.onDigit("0")
    vm.onCloseParen()
    assertEquals("1", vm.uiState.value.livePreview)

    vm.onToggleAngleMode()
    assertEquals(AngleMode.RAD, vm.uiState.value.angleMode)
    // sin(90 rad) != 1
    assertTrue(vm.uiState.value.livePreview != "1")
  }

  @Test
  fun `divide by zero sets error without wiping expression`() {
    val vm = CalculatorViewModel()
    vm.onDigit("9")
    vm.onOperator("÷")
    vm.onDigit("0")
    vm.onEquals()
    assertEquals(CalcErrorType.DIVIDE_BY_ZERO, vm.uiState.value.error)
    assertEquals("9÷0", vm.uiState.value.expression)

    vm.onBackspace()
    assertNull(vm.uiState.value.error)
    vm.onDigit("3")
    vm.onEquals()
    assertEquals("3", vm.uiState.value.expression)
  }
}
