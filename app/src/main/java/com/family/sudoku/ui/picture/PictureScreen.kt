package com.family.sudoku.ui.picture

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import com.family.sudoku.game.PictureSet
import com.family.sudoku.game.PictureSets

/**
 * Picture Sudoku: the same 4x4 rules, but each digit is an animal or fruit so a child who
 * cannot read digits can still practise "no repeats in a row, column or box".
 */
@Composable
fun PictureScreen(
    state: PictureUiState,
    onSelectCell: (Int) -> Unit,
    onPlace: (Int) -> Unit,
    onErase: () -> Unit,
    onSelectSet: (PictureSet) -> Unit,
    onRestart: () -> Unit,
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
            TextButton(onClick = onExit) { Text("返回", style = MaterialTheme.typography.labelLarge) }
            Spacer(Modifier.weight(1f))
            Text(
                text = "${state.pictureSet.title}数独",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = scheme.onBackground,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "失误 ${state.mistakes}",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(6.dp))

        Text(
            text = "每一行、每一列、每一宫都不能重复",
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PictureSets.all.forEach { set ->
                val selected = set.id == state.pictureSet.id
                Surface(
                    onClick = { onSelectSet(set) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("picture_set_${set.id}"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) scheme.primaryContainer else scheme.surface,
                    border = androidx.compose.foundation.BorderStroke(
                        if (selected) 2.dp else 1.dp,
                        if (selected) scheme.primary else scheme.outlineVariant,
                    ),
                ) {
                    Text(
                        text = set.symbols.joinToString("") ,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(scheme.surface)
                    .border(2.dp, scheme.outline, RoundedCornerShape(18.dp))
                    .testTag("picture_board"),
            ) {
                for (row in 0 until 4) {
                    Row(Modifier.weight(1f).fillMaxWidth()) {
                        for (col in 0 until 4) {
                            val index = row * 4 + col
                            val value = state.board.getOrElse(index) { 0 }
                            val given = state.puzzle.getOrElse(index) { 0 } != 0
                            val selected = state.selectedCell == index
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .background(
                                        if (selected) scheme.primaryContainer else scheme.surface,
                                    )
                                    .clickable { onSelectCell(index) },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (value != 0) {
                                    Text(
                                        text = state.pictureSet.symbolFor(value),
                                        fontSize = 38.sp,
                                    )
                                } else {
                                    Text(
                                        text = "·",
                                        fontSize = 20.sp,
                                        color = scheme.outlineVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        state.feedback?.let { text ->
            Surface(
                color = scheme.tertiaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("picture_feedback"),
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
        }

        if (state.isComplete) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🎉 完成啦！", style = MaterialTheme.typography.titleLarge, color = scheme.secondary)
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onRestart,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("picture_restart"),
                    shape = RoundedCornerShape(16.dp),
                ) { Text("再来一局", fontWeight = FontWeight.Bold) }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                state.pictureSet.symbols.forEachIndexed { index, symbol ->
                    Surface(
                        onClick = { onPlace(index + 1) },
                        modifier = Modifier
                            .weight(1f)
                            .height(62.dp)
                            .testTag("picture_pick_${index + 1}"),
                        shape = RoundedCornerShape(16.dp),
                        color = scheme.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, scheme.outlineVariant),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(symbol, fontSize = 28.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onErase, modifier = Modifier.fillMaxWidth()) {
                Text("擦掉这一格")
            }
        }
        Spacer(Modifier.height(14.dp))
    }
}
