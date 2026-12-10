package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LocalizedStrings
import com.example.ui.theme.MonoFontFamily
import java.math.BigDecimal
import java.math.MathContext

@Composable
fun CalculatorDisguiseScreen(
    strings: LocalizedStrings,
    pinError: Boolean,
    onAttemptUnlock: (String) -> Boolean
) {
    var displayText by remember { mutableStateOf("0") }
    var expressionPreview by remember { mutableStateOf("") }
    var pendingOperator by remember { mutableStateOf<String?>(null) }
    var storedOperand by remember { mutableStateOf<Double?>(null) }
    var resetOnNextDigit by remember { mutableStateOf(false) }
    var showHintDialog by remember { mutableStateOf(false) }

    fun formatResult(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "Error"
        val bd = BigDecimal(value, MathContext.DECIMAL64).stripTrailingZeros()
        val str = bd.toPlainString()
        return if (str.length > 12) str.take(12) else str
    }

    fun evaluate(a: Double, b: Double, op: String): Double = when (op) {
        "+" -> a + b
        "-" -> a - b
        "×" -> a * b
        "÷" -> if (b == 0.0) Double.NaN else a / b
        else -> b
    }

    fun onDigit(digit: String) {
        if (resetOnNextDigit || displayText == "0" || displayText == "Error") {
            displayText = digit
            resetOnNextDigit = false
        } else if (displayText.length < 12) {
            displayText += digit
        }
    }

    fun onDecimal() {
        if (resetOnNextDigit || displayText == "Error") {
            displayText = "0."
            resetOnNextDigit = false
        } else if (!displayText.contains(".")) {
            displayText += "."
        }
    }

    fun onOperator(op: String) {
        val current = displayText.toDoubleOrNull() ?: 0.0
        if (storedOperand != null && pendingOperator != null && !resetOnNextDigit) {
            val result = evaluate(storedOperand!!, current, pendingOperator!!)
            storedOperand = result
            displayText = formatResult(result)
        } else {
            storedOperand = current
        }
        pendingOperator = op
        expressionPreview = "${formatResult(storedOperand ?: current)} $op"
        resetOnNextDigit = true
    }

    fun onEquals() {
        // Secret vault unlock check when entering a pure 4-digit code with no active operator
        if (pendingOperator == null && storedOperand == null &&
            displayText.length == 4 && displayText.all { it.isDigit() }
        ) {
            if (onAttemptUnlock(displayText)) {
                return
            }
        }

        val current = displayText.toDoubleOrNull() ?: return
        val op = pendingOperator
        val first = storedOperand
        if (op != null && first != null) {
            val result = evaluate(first, current, op)
            expressionPreview = "${formatResult(first)} $op ${formatResult(current)} ="
            displayText = formatResult(result)
            storedOperand = null
            pendingOperator = null
            resetOnNextDigit = true
        }
    }

    fun onAllClear() {
        displayText = "0"
        expressionPreview = ""
        pendingOperator = null
        storedOperand = null
        resetOnNextDigit = false
    }

    fun onBackspace() {
        if (resetOnNextDigit || displayText == "Error") {
            displayText = "0"
            resetOnNextDigit = false
            return
        }
        displayText = if (displayText.length <= 1) "0" else displayText.dropLast(1)
    }

    fun onPercent() {
        val current = displayText.toDoubleOrNull() ?: return
        displayText = formatResult(current / 100.0)
        resetOnNextDigit = true
    }

    fun onToggleSign() {
        val current = displayText.toDoubleOrNull() ?: return
        if (current != 0.0) {
            displayText = formatResult(-current)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 460.dp)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.calcTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IconButton(
                    onClick = { showHintDialog = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("calc_hint_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.HelpOutline,
                        contentDescription = strings.calcHintDialogTitle,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = expressionPreview,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = displayText,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontFamily = MonoFontFamily,
                        fontSize = 52.sp,
                        lineHeight = 58.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.testTag("calc_display")
                )
                if (pinError) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.calcUnlockTip,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CalcRow(
                    buttons = listOf(
                        CalcBtn("AC", CalcRole.UTILITY) { onAllClear() },
                        CalcBtn("+/-", CalcRole.UTILITY) { onToggleSign() },
                        CalcBtn("%", CalcRole.UTILITY) { onPercent() },
                        CalcBtn("÷", CalcRole.OPERATOR, isActive = pendingOperator == "÷") { onOperator("÷") }
                    )
                )
                CalcRow(
                    buttons = listOf(
                        CalcBtn("7", CalcRole.DIGIT) { onDigit("7") },
                        CalcBtn("8", CalcRole.DIGIT) { onDigit("8") },
                        CalcBtn("9", CalcRole.DIGIT) { onDigit("9") },
                        CalcBtn("×", CalcRole.OPERATOR, isActive = pendingOperator == "×") { onOperator("×") }
                    )
                )
                CalcRow(
                    buttons = listOf(
                        CalcBtn("4", CalcRole.DIGIT) { onDigit("4") },
                        CalcBtn("5", CalcRole.DIGIT) { onDigit("5") },
                        CalcBtn("6", CalcRole.DIGIT) { onDigit("6") },
                        CalcBtn("-", CalcRole.OPERATOR, isActive = pendingOperator == "-") { onOperator("-") }
                    )
                )
                CalcRow(
                    buttons = listOf(
                        CalcBtn("1", CalcRole.DIGIT) { onDigit("1") },
                        CalcBtn("2", CalcRole.DIGIT) { onDigit("2") },
                        CalcBtn("3", CalcRole.DIGIT) { onDigit("3") },
                        CalcBtn("+", CalcRole.OPERATOR, isActive = pendingOperator == "+") { onOperator("+") }
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CalcKey(
                        label = "0",
                        role = CalcRole.DIGIT,
                        onClick = { onDigit("0") },
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                    )
                    CalcKey(
                        label = ".",
                        role = CalcRole.DIGIT,
                        onClick = { onDecimal() },
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                    )
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .testTag("calc_btn_backspace")
                            .clickable(onClick = { onBackspace() }),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = "Backspace",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    CalcKey(
                        label = "=",
                        role = CalcRole.EQUALS,
                        onClick = { onEquals() },
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                    )
                }
            }
        }
    }

    if (showHintDialog) {
        AlertDialog(
            onDismissRequest = { showHintDialog = false },
            title = { Text(strings.calcHintDialogTitle) },
            text = { Text(strings.calcHintDialogBody) },
            confirmButton = {
                TextButton(onClick = { showHintDialog = false }) {
                    Text(strings.gotIt)
                }
            }
        )
    }
}

private enum class CalcRole {
    DIGIT,
    UTILITY,
    OPERATOR,
    EQUALS
}

private data class CalcBtn(
    val label: String,
    val role: CalcRole,
    val isActive: Boolean = false,
    val onClick: () -> Unit
)

@Composable
private fun CalcRow(buttons: List<CalcBtn>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        buttons.forEach { btn ->
            CalcKey(
                label = btn.label,
                role = btn.role,
                isActive = btn.isActive,
                onClick = btn.onClick,
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
            )
        }
    }
}

@Composable
private fun CalcKey(
    label: String,
    role: CalcRole,
    isActive: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = when {
            role == CalcRole.EQUALS -> MaterialTheme.colorScheme.primary
            isActive -> MaterialTheme.colorScheme.primaryContainer
            role == CalcRole.OPERATOR -> MaterialTheme.colorScheme.secondaryContainer
            role == CalcRole.UTILITY -> MaterialTheme.colorScheme.surfaceVariant
            else -> MaterialTheme.colorScheme.surface
        },
        label = "calc_key_bg"
    )
    val contentColor: Color = when {
        role == CalcRole.EQUALS -> MaterialTheme.colorScheme.onPrimary
        isActive -> MaterialTheme.colorScheme.onPrimaryContainer
        role == CalcRole.OPERATOR -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(26.dp))
            .testTag("calc_btn_$label")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(26.dp),
        color = bgColor
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = contentColor
            )
        }
    }
}
