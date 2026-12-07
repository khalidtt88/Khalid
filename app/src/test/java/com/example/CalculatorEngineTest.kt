package com.example

import com.example.calculator.AngleMode
import com.example.calculator.CalcErrorType
import com.example.calculator.CalculatorEngine
import com.example.calculator.EvalResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class CalculatorEngineTest {

  private fun assertEval(
    expr: String,
    expected: Double,
    mode: AngleMode = AngleMode.DEG,
    lastAns: Double? = null,
    delta: Double = 1e-9,
  ) {
    val result = CalculatorEngine.evaluate(expr, mode, lastAns)
    assertTrue("Expected Success for '$expr' but got $result", result is EvalResult.Success)
    assertEquals(expected, (result as EvalResult.Success).value, delta)
  }

  private fun assertError(
    expr: String,
    expectedError: CalcErrorType,
    mode: AngleMode = AngleMode.DEG,
  ) {
    val result = CalculatorEngine.evaluate(expr, mode)
    assertTrue("Expected Error for '$expr' but got $result", result is EvalResult.Error)
    assertEquals(expectedError, (result as EvalResult.Error).type)
  }

  @Test
  fun `order of operations and parentheses`() {
    assertEval("2+3×4", 14.0)
    assertEval("(2+3)×4", 20.0)
    assertEval("2^3^2", 512.0)
    assertEval("(2^3)^2", 64.0)
    assertEval("10−3×2+8÷4", 6.0)
    assertEval("−5+12", 7.0)
  }

  @Test
  fun `trigonometry in DEG and RAD`() {
    assertEval("sin(30)", 0.5, AngleMode.DEG)
    assertEval("cos(60)", 0.5, AngleMode.DEG)
    assertEval("tan(45)", 1.0, AngleMode.DEG)
    assertEval("sin(180)", 0.0, AngleMode.DEG)
    assertEval("sin⁻¹(0.5)", 30.0, AngleMode.DEG)
    assertEval("cos⁻¹(0.5)", 60.0, AngleMode.DEG)
    assertEval("tan⁻¹(1)", 45.0, AngleMode.DEG)

    assertEval("sin(π÷2)", 1.0, AngleMode.RAD)
    assertEval("cos(π)", -1.0, AngleMode.RAD)
    assertEval("sin⁻¹(1)", PI / 2.0, AngleMode.RAD)
  }

  @Test
  fun `implicit multiplication and constants`() {
    assertEval("2π", 2.0 * PI)
    assertEval("2(3+4)", 14.0)
    assertEval("(2+1)(3+2)", 15.0)
    assertEval("3sin(30)", 1.5, AngleMode.DEG)
    assertEval("ln(e)", 1.0)
    assertEval("log(1000)", 3.0)
  }

  @Test
  fun `postfix operators and roots`() {
    assertEval("5!", 120.0)
    assertEval("0!", 1.0)
    assertEval("50%", 0.5)
    assertEval("200×15%", 30.0)
    assertEval("√(81)", 9.0)
    assertEval("∛(27)", 3.0)
    assertEval("abs(−42)", 42.0)
  }

  @Test
  fun `auto closes trailing parentheses`() {
    assertEval("sin(30", 0.5, AngleMode.DEG)
    assertEval("√(9+16", 5.0)
  }

  @Test
  fun `error conditions`() {
    assertError("5÷0", CalcErrorType.DIVIDE_BY_ZERO)
    assertError("tan(90)", CalcErrorType.DOMAIN, AngleMode.DEG)
    assertError("√(−4)", CalcErrorType.DOMAIN)
    assertError("ln(0)", CalcErrorType.DOMAIN)
    assertError("log(−10)", CalcErrorType.DOMAIN)
    assertError("sin⁻¹(1.5)", CalcErrorType.DOMAIN)
    assertError("(−3)!", CalcErrorType.DOMAIN)
    assertError("2.5!", CalcErrorType.DOMAIN)
    assertError("1000!", CalcErrorType.OVERFLOW)
    assertError("+", CalcErrorType.SYNTAX)
  }
}
