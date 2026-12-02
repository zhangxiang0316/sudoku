package com.family.sudoku.ui.drill

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.family.sudoku.game.DrillKind
import com.family.sudoku.ui.icons.SudokuIcons

/**
 * Short practice screen: one small board, one goal, and a score at the end.
 * Deliberately simpler than the full game screen so a child can finish a set in a minute.
 */
@Composable
fun DrillScreen(
    state: DrillUiState,
    onSelectCell: (Int) -> Unit,
    onAnswer: (Int) -> Unit,
    onNext: () -> Unit,
    onRestart: () -> Unit,
    onSelectKind: (DrillKind) -> Unit = {},
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onExit) {
                Text("返回", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = "${state.kind.emoji} ${state.kind.title}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = scheme.onBackground,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "第 ${state.progressLabel} 题",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(8.dp))

        if (state.finished) {
            DrillSummary(state = state, onRestart = onRestart, onExit = onExit)
            return@Column
        }

        KindPicker(selected = state.kind, onSelect = onSelectKind)

        Spacer(Modifier.height(8.dp))

        if (state.kind == DrillKind.ONLY_ONE) {
            Text(
                text = "目标数字：${state.question?.focusDigit ?: "?"}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = scheme.primary,
            )
        }

        Text(
            text = state.kind.prompt,
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(10.dp))

        DrillBoard(
            state = state,
            onSelectCell = onSelectCell,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        )

        Spacer(Modifier.height(10.dp))

        state.feedback?.let { text ->
            Surface(
                color = if (state.solvedFirstTry == true) scheme.secondaryContainer else scheme.tertiaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("drill_feedback"),
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.solvedFirstTry == true) scheme.onSecondaryContainer else scheme.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
        }

        if (state.solvedFirstTry == true) {
            Button(
                onClick = onNext,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("drill_next"),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(
                    text = if (state.questionIndex + 1 >= state.total) "看结果" else "下一题",
                    fontWeight = FontWeight.Bold,
                )
            }
        } else if (state.kind == DrillKind.FIND_ERROR) {
            Text(
                text = "点一下你觉得填错的格子",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            DrillNumberPad(size = state.size.size, onAnswer = onAnswer)
        }

        Spacer(Modifier.height(14.dp))
    }
}

/** Lets the child switch between the three exercise types without leaving the screen. */
@Composable
private fun KindPicker(selected: DrillKind, onSelect: (DrillKind) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DrillKind.entries.forEach { kind ->
            val isSelected = kind == selected
            Surface(
                onClick = { onSelect(kind) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("drill_kind_${kind.name.lowercase()}"),
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) scheme.primary else scheme.surface,
                border = androidx.compose.foundation.BorderStroke(
                    if (isSelected) 0.dp else 1.dp,
                    scheme.outlineVariant,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(kind.emoji, fontSize = 16.sp)
                    Text(
                        text = kind.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) scheme.onPrimary else scheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun DrillBoard(
    state: DrillUiState,
    onSelectCell: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val spec = state.size.spec
    val question = state.question ?: return

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(scheme.surface)
                .border(2.dp, scheme.outline, RoundedCornerShape(16.dp))
                .testTag("drill_board"),
        ) {
            for (row in 0 until spec.size) {
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    for (col in 0 until spec.size) {
                        val index = spec.indexOf(row, col)
                        val value = state.board.getOrElse(index) { 0 }
                        val isChoice = index in question.choices
                        val isTarget = index in question.targets
                        val selected = state.selectedCell == index
                        val solved = isTarget && state.solvedFirstTry != null
                        val highlightedAnswer = isTarget && solved

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .background(
                                    when {
                                        selected -> scheme.primaryContainer
                                        solved -> scheme.secondaryContainer
                                        isChoice && value == 0 -> scheme.tertiaryContainer.copy(alpha = 0.45f)
                                        else -> scheme.surface
                                    },
                                )
                                .clickable(enabled = isChoice) { onSelectCell(index) },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (value != 0) {
                                Text(
                                    text = value.toString(),
                                    fontSize = 34.sp,
                                    fontWeight = if (highlightedAnswer) FontWeight.Bold else FontWeight.Medium,
                                    color = if (highlightedAnswer) scheme.primary else scheme.onSurface,
                                )
                            } else if (isChoice) {
                                Text(
                                    text = "?",
                                    fontSize = 26.sp,
                                    color = scheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrillNumberPad(size: Int, onAnswer: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val columns = if (size <= 6) size else 5
    val rows = (size + columns - 1) / columns
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (col in 0 until columns) {
                    val digit = row * columns + col + 1
                    if (digit <= size) {
                        Surface(
                            onClick = { onAnswer(digit) },
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .testTag("drill_digit_$digit"),
                            shape = RoundedCornerShape(16.dp),
                            color = scheme.surface,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                scheme.outlineVariant,
                            ),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = digit.toString(),
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.onSurface,
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun DrillSummary(
    state: DrillUiState,
    onRestart: () -> Unit,
    onExit: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("🎉", fontSize = 46.sp)
        Spacer(Modifier.height(12.dp))
        Text(
            text = "练完啦！",
            style = MaterialTheme.typography.headlineSmall,
            color = scheme.onBackground,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "独立答对 ${state.correctFirstTry} / ${state.total} 题",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = scheme.secondary,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "不用提示就答对的算独立答对",
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(22.dp))
        Button(
            onClick = onRestart,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("drill_restart"),
            shape = RoundedCornerShape(16.dp),
        ) {
            Text("再来一组", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onExit) { Text("回到首页") }
    }
}
