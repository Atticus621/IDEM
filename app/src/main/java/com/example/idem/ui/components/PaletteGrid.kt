package com.example.idem.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.idem.data.model.Defaults
import com.example.idem.ui.Ui

/** Shared colour swatches used by every label/category editor. */
@Composable
fun PaletteGrid(selected: String, onPick: (String) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Defaults.palette.chunked(8).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { hex ->
                    val isSelected = hex.equals(selected, ignoreCase = true)
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(7.dp))
                            .background(Ui.parse(hex))
                            .then(
                                if (isSelected) {
                                    Modifier.border(2.dp, Ui.TextHi.copy(alpha = 0.7f), RoundedCornerShape(7.dp))
                                } else {
                                    Modifier
                                },
                            )
                            .clickable { onPick(hex) },
                    )
                }
            }
        }
    }
}
