package com.example.idem.ui.week

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.idem.core.Dates
import com.example.idem.data.model.CalendarEvent
import com.example.idem.ui.Ui
import com.example.idem.ui.components.AppButton
import com.example.idem.ui.components.Modal

/** Lets the user choose which of several overlapping events to edit. */
@Composable
fun EventPickerDialog(vm: WeekViewModel, events: List<CalendarEvent>) {
    Modal(onDismiss = { vm.closeEventPicker() }) {
        Text("Select event", color = Ui.TextHi, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text("These events overlap. Tap one to edit it.", color = Ui.TextLow, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))

        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 300.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            events.forEach { event ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { vm.selectPickedEvent(event.id) }
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(12.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Ui.parse(event.categoryColor)),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            event.title.ifEmpty { event.categoryName },
                            color = Ui.TextHi,
                            fontSize = 14.sp,
                        )
                        Text(
                            "${Dates.hhmm(event.start)} – ${Dates.hhmm(event.end)} · ${event.categoryName}",
                            color = Ui.TextLow,
                            fontSize = 12.sp,
                        )
                    }
                    Text("✎", color = Ui.Primary, fontSize = 16.sp)
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        AppButton(
            "Close",
            onClick = { vm.closeEventPicker() },
            container = Ui.Btn,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
