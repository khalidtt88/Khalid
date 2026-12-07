package com.example.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class AngleMode {
  DEG,
  RAD,
}

enum class CalcErrorType {
  SYNTAX,
  DIVIDE_BY_ZERO,
  DOMAIN,
  OVERFLOW,
}

sealed interface EvalResult {
  data class Success(
    val value: Double,
    val formattedDisplay: String,
    val formattedRaw: String,
  ) : EvalResult

  data class Error(val type: CalcErrorType) : EvalResult
}

private sealed interface Token {
  data class Number(val value: Double) : Token

  data class Constant(val symbol: String) : Token

  data class FunctionName(val name: String) : Token

  data class BinaryOp(val op: Char) : Token

  data class PostfixOp(val op: Char) : Token

  data object LeftParen : Token

  data object RightParen : Token
}

private class CalcEvalException(val type: CalcErrorType) : RuntimeException()

object CalculatorEngine {

  fun evaluate(
    expression: String,
    angleMode: AngleMode,
    lastAnswer: Double? = null,
    autoCloseParens: Boolean = true,
  ): EvalResult {
    val trimmed = expression.trim()
    if (trimmed.isEmpty()) {
      return EvalResult.Error(CalcErrorType.SYNTAX)
    }

    return try {
      val rawTokens = tokenize(trimmed, lastAnswer)
      if (rawTokens.isEmpty()) {
        return EvalResult.Error(CalcErrorType.SYNTAX)
      }

      val balancedTokens =
        if (autoCloseParens) {
          appendMissingParens(rawTokens)
        } else {
          rawTokens
        }

      val normalizedTokens = insertImplicitMultiplication(balancedTokens)
      val parser = Parser(normalizedTokens, angleMode)
      val result = parser.parseExpression()
      if (!parser.isAtEnd()) {
        throw CalcEvalException(CalcErrorType.SYNTAX)
      }

      if (result.isNaN()) {
        return EvalResult.Error(CalcErrorType.DOMAIN)
      }
      if (result.isInfinite()) {
        return EvalResult.Error(CalcErrorType.OVERFLOW)
      }

      val cleaned = if (abs(result) == 0.0) 0.0 else result
      EvalResult.Success(
        value = cleaned,
        formattedDisplay = formatDisplay(cleaned),
        formattedRaw = formatRaw(cleaned),
      )
    } catch (e: CalcEvalException) {
      EvalResult.Error(e.type)
    } catch (_: Exception) {
      EvalResult.Error(CalcErrorType.SYNTAX)
    }
  }

  private fun tokenize(expr: String, lastAnswer: Double?): List<Token> {
    val tokens = mutableListOf<Token>()
    var i = 0
    while (i < expr.length) {
      val ch = expr[i]
      when {
        ch.isWhitespace() -> i++
        ch.isDigit() || ch == '.' -> {
          val start = i
          var hasDot = ch == '.'
          i++
          while (i < expr.length) {
            val c = expr[i]
            if (c.isDigit()) {
              i++
            } else if (c == '.' && !hasDot) {
              hasDot = true
              i++
            } else if (c == 'E') {
              // Scientific notation uppercase E (e.g., 1.5E10 or 1.5E-5)
              val nextIdx = i + 1
              if (nextIdx < expr.length) {
                val signOrDigit = expr[nextIdx]
                if (signOrDigit.isDigit()) {
                  i += 2
                  while (i < expr.length && expr[i].isDigit()) i++
                  break
                } else if (
                  (signOrDigit == '+' || signOrDigit == '-' || signOrDigit == '−') &&
                    nextIdx + 1 < expr.length &&
                    expr[nextIdx + 1].isDigit()
                ) {
                  i += 3
                  while (i < expr.length && expr[i].isDigit()) i++
                  break
                }
              }
              break
            } else {
              break
            }
          }
          val numStr = expr.substring(start, i).replace('−', '-')
          if (numStr == ".") throw CalcEvalException(CalcErrorType.SYNTAX)
          val value = numStr.toDoubleOrNull() ?: throw CalcEvalException(CalcErrorType.SYNTAX)
          tokens.add(Token.Number(value))
        }
        ch == 'π' -> {
          tokens.add(Token.Constant("π"))
          i++
        }
        ch == '√' -> {
          tokens.add(Token.FunctionName("sqrt"))
          if (i + 1 < expr.length && expr[i + 1] == '(') {
            tokens.add(Token.LeftParen)
            i += 2
          } else {
            i++
          }
        }
        ch == '∛' -> {
          tokens.add(Token.FunctionName("cbrt"))
          if (i + 1 < expr.length && expr[i + 1] == '(') {
            tokens.add(Token.LeftParen)
            i += 2
          } else {
            i++
          }
        }
        ch == '(' -> {
          tokens.add(Token.LeftParen)
          i++
        }
        ch == ')' -> {
          tokens.add(Token.RightParen)
          i++
        }
        ch == '+' -> {
          tokens.add(Token.BinaryOp('+'))
          i++
        }
        ch == '-' || ch == '−' -> {
          tokens.add(Token.BinaryOp('-'))
          i++
        }
        ch == '*' || ch == '×' -> {
          tokens.add(Token.BinaryOp('*'))
          i++
        }
        ch == '/' || ch == '÷' -> {
          tokens.add(Token.BinaryOp('/'))
          i++
        }
        ch == '^' -> {
          tokens.add(Token.BinaryOp('^'))
          i++
        }
        ch == '!' -> {
          tokens.add(Token.PostfixOp('!'))
          i++
        }
        ch == '%' -> {
          tokens.add(Token.PostfixOp('%'))
          i++
        }
        expr.startsWith("sin⁻¹", i) -> {
          tokens.add(Token.FunctionName("asin"))
          i += 5
        }
        expr.startsWith("cos⁻¹", i) -> {
          tokens.add(Token.FunctionName("acos"))
          i += 5
        }
        expr.startsWith("tan⁻¹", i) -> {
          tokens.add(Token.FunctionName("atan"))
          i += 5
        }
        expr.startsWith("Ans", i) -> {
          val ans = lastAnswer ?: throw CalcEvalException(CalcErrorType.SYNTAX)
          tokens.add(Token.Number(ans))
          i += 3
        }
        ch.isLetter() -> {
          val start = i
          while (i < expr.length && expr[i].isLetter()) {
            i++
          }
          val word = expr.substring(start, i).lowercase(Locale.US)
          when (word) {
            "e" -> tokens.add(Token.Constant("e"))
            "pi" -> tokens.add(Token.Constant("π"))
            "sin",
            "cos",
            "tan",
            "asin",
            "acos",
            "atan",
            "ln",
            "log",
            "sqrt",
            "cbrt",
            "abs",
            "exp" -> tokens.add(Token.FunctionName(word))
            else -> throw CalcEvalException(CalcErrorType.SYNTAX)
          }
        }
        else -> throw CalcEvalException(CalcErrorType.SYNTAX)
      }
    }
    return tokens
  }

  private fun appendMissingParens(tokens: List<Token>): List<Token> {
    var depth = 0
    for (token in tokens) {
      when (token) {
        Token.LeftParen -> depth++
        Token.RightParen -> depth--
        else -> Unit
      }
      if (depth < 0) throw CalcEvalException(CalcErrorType.SYNTAX)
    }
    if (depth == 0) return tokens
    val result = tokens.toMutableList()
    repeat(depth) { result.add(Token.RightParen) }
    return result
  }

  private fun insertImplicitMultiplication(tokens: List<Token>): List<Token> {
    if (tokens.size < 2) return tokens
    val result = mutableListOf<Token>()
    for (i in tokens.indices) {
      val current = tokens[i]
      if (i > 0) {
        val prev = tokens[i - 1]
        val prevEndsValue =
          prev is Token.Number ||
            prev is Token.Constant ||
            prev is Token.RightParen ||
            prev is Token.PostfixOp
        val currStartsValue =
          current is Token.Number ||
            current is Token.Constant ||
            current is Token.FunctionName ||
            current is Token.LeftParen

        val isDoubleNumber = prev is Token.Number && current is Token.Number
        if (prevEndsValue && currStartsValue && !isDoubleNumber) {
          result.add(Token.BinaryOp('*'))
        }
      }
      result.add(current)
    }
    return result
  }

  private class Parser(private val tokens: List<Token>, private val angleMode: AngleMode) {
    private var pos = 0

    fun isAtEnd(): Boolean = pos >= tokens.size

    private fun peek(): Token? = tokens.getOrNull(pos)

    private fun consume(): Token = tokens[pos++]

    fun parseExpression(): Double = parseAddSub()

    private fun parseAddSub(): Double {
      var left = parseMulDiv()
      while (true) {
        val op = (peek() as? Token.BinaryOp)?.op ?: break
        if (op != '+' && op != '-') break
        consume()
        val right = parseMulDiv()
        left = if (op == '+') left + right else left - right
      }
      return left
    }

    private fun parseMulDiv(): Double {
      var left = parseUnary()
      while (true) {
        val op = (peek() as? Token.BinaryOp)?.op ?: break
        if (op != '*' && op != '/') break
        consume()
        val right = parseUnary()
        left =
          if (op == '*') {
            left * right
          } else {
            if (right == 0.0) throw CalcEvalException(CalcErrorType.DIVIDE_BY_ZERO)
            left / right
          }
      }
      return left
    }

    private fun parseUnary(): Double {
      val op = (peek() as? Token.BinaryOp)?.op
      if (op == '+' || op == '-') {
        consume()
        val value = parseUnary()
        return if (op == '-') -value else value
      }
      return parsePower()
    }

    private fun parsePower(): Double {
      val base = parsePostfix()
      val op = (peek() as? Token.BinaryOp)?.op
      if (op == '^') {
        consume()
        val exponent = parseUnary()
        if (base == 0.0 && exponent < 0.0) {
          throw CalcEvalException(CalcErrorType.DIVIDE_BY_ZERO)
        }
        if (base < 0.0 && abs(exponent - round(exponent)) > 1e-9) {
          throw CalcEvalException(CalcErrorType.DOMAIN)
        }
        val res = base.pow(exponent)
        if (res.isNaN()) throw CalcEvalException(CalcErrorType.DOMAIN)
        if (res.isInfinite()) throw CalcEvalException(CalcErrorType.OVERFLOW)
        return res
      }
      return base
    }

    private fun parsePostfix(): Double {
      var value = parsePrimary()
      while (true) {
        val post = peek() as? Token.PostfixOp ?: break
        consume()
        value =
          when (post.op) {
            '!' -> factorial(value)
            '%' -> value / 100.0
            else -> throw CalcEvalException(CalcErrorType.SYNTAX)
          }
      }
      return value
    }

    private fun parsePrimary(): Double {
      val token = peek() ?: throw CalcEvalException(CalcErrorType.SYNTAX)
      return when (token) {
        is Token.Number -> {
          consume()
          token.value
        }
        is Token.Constant -> {
          consume()
          when (token.symbol) {
            "π" -> PI
            "e" -> Math.E
            else -> throw CalcEvalException(CalcErrorType.SYNTAX)
          }
        }
        is Token.LeftParen -> {
          consume()
          val inner = parseExpression()
          if (peek() != Token.RightParen) {
            throw CalcEvalException(CalcErrorType.SYNTAX)
          }
          consume()
          inner
        }
        is Token.FunctionName -> {
          consume()
          val arg =
            if (peek() == Token.LeftParen) {
              consume()
              val inner = parseExpression()
              if (peek() != Token.RightParen) {
                throw CalcEvalException(CalcErrorType.SYNTAX)
              }
              consume()
              inner
            } else {
              parseUnary()
            }
          applyFunction(token.name, arg)
        }
        else -> throw CalcEvalException(CalcErrorType.SYNTAX)
      }
    }

    private fun applyFunction(name: String, arg: Double): Double {
      return when (name) {
        "sin" -> {
          val rad = if (angleMode == AngleMode.DEG) arg * PI / 180.0 else arg
          val s = sin(rad)
          if (abs(s) < 1e-12) 0.0 else s
        }
        "cos" -> {
          val rad = if (angleMode == AngleMode.DEG) arg * PI / 180.0 else arg
          val c = cos(rad)
          if (abs(c) < 1e-12) 0.0 else c
        }
        "tan" -> {
          val rad = if (angleMode == AngleMode.DEG) arg * PI / 180.0 else arg
          val c = cos(rad)
          if (abs(c) < 1e-12) throw CalcEvalException(CalcErrorType.DOMAIN)
          val t = tan(rad)
          if (abs(t) < 1e-12) 0.0 else t
        }
        "asin" -> {
          if (arg < -1.0 - 1e-12 || arg > 1.0 + 1e-12) {
            throw CalcEvalException(CalcErrorType.DOMAIN)
          }
          val clamped = arg.coerceIn(-1.0, 1.0)
          val rad = asin(clamped)
          val res = if (angleMode == AngleMode.DEG) rad * 180.0 / PI else rad
          if (abs(res) < 1e-12) 0.0 else res
        }
        "acos" -> {
          if (arg < -1.0 - 1e-12 || arg > 1.0 + 1e-12) {
            throw CalcEvalException(CalcErrorType.DOMAIN)
          }
          val clamped = arg.coerceIn(-1.0, 1.0)
          val rad = acos(clamped)
          val res = if (angleMode == AngleMode.DEG) rad * 180.0 / PI else rad
          if (abs(res) < 1e-12) 0.0 else res
        }
        "atan" -> {
          val rad = atan(arg)
          val res = if (angleMode == AngleMode.DEG) rad * 180.0 / PI else rad
          if (abs(res) < 1e-12) 0.0 else res
        }
        "ln" -> {
          if (arg <= 0.0) throw CalcEvalException(CalcErrorType.DOMAIN)
          ln(arg)
        }
        "log" -> {
          if (arg <= 0.0) throw CalcEvalException(CalcErrorType.DOMAIN)
          log10(arg)
        }
        "sqrt" -> {
          if (arg < 0.0) throw CalcEvalException(CalcErrorType.DOMAIN)
          sqrt(arg)
        }
        "cbrt" -> cbrt(arg)
        "abs" -> abs(arg)
        "exp" -> {
          val res = exp(arg)
          if (res.isInfinite()) throw CalcEvalException(CalcErrorType.OVERFLOW)
          res
        }
        else -> throw CalcEvalException(CalcErrorType.SYNTAX)
      }
    }

    private fun factorial(x: Double): Double {
      if (x < 0.0 || abs(x - round(x)) > 1e-9) {
        throw CalcEvalException(CalcErrorType.DOMAIN)
      }
      val n = round(x).toInt()
      if (n > 170) throw CalcEvalException(CalcErrorType.OVERFLOW)
      var acc = 1.0
      for (k in 2..n) {
        acc *= k
      }
      return acc
    }
  }

  fun formatRaw(value: Double): String {
    if (value == 0.0 || abs(value) == 0.0) return "0"
    if (value.isNaN() || value.isInfinite()) return ""
    val rounded = BigDecimal(value, MathContext(12)).stripTrailingZeros()
    val absVal = abs(value)
    return if (absVal >= 1e12 || (absVal > 0.0 && absVal < 1e-8)) {
      val sciFmt = DecimalFormat("0.##########E0", DecimalFormatSymbols(Locale.US))
      sciFmt.format(rounded)
    } else {
      rounded.toPlainString()
    }
  }

  fun formatDisplay(value: Double): String {
    val raw = formatRaw(value)
    if (raw.contains('E')) return raw.replace("-", "−")
    val negative = raw.startsWith('-')
    val unsigned = if (negative) raw.substring(1) else raw
    val parts = unsigned.split('.')
    val intPart = parts[0]
    val groupedInt =
      intPart.reversed().chunked(3).joinToString(",").reversed()
    val combined =
      if (parts.size > 1) "$groupedInt.${parts[1]}" else groupedInt
    return if (negative) "−$combined" else combined
  }
}
