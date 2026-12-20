package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.TimeSlot
import com.example.ui.theme.HotPinkAccent
import com.example.ui.theme.RoseGoldBorder
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.SlotAvailableGreen
import com.example.ui.theme.SlotBusyGrey
import com.example.ui.theme.SoftPinkCreamCard

/**
 * 15-Minute Gap Slot Picker (10:00 AM - 8:00 PM) with clean period filter tabs
 * and 2-column / 3-column crisp slot cards matching the reference calendar-slot layout.
 */
@Composable
fun SlotSelector(
    slots: List<TimeSlot>,
    selectedSlot: String?,
    onSlotSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    selectedDateHeading: String? = null,
    emptyMessage: String? = null
) {
    val morningSlots = remember(slots) { slots.filter { it.startTimeMinutes < 720 } } // 10:00 AM - 11:45 AM
    val afternoonSlots = remember(slots) { slots.filter { it.startTimeMinutes in 720..959 } } // 12:00 PM - 3:45 PM
    val eveningSlots = remember(slots) { slots.filter { it.startTimeMinutes >= 960 } } // 4:00 PM - 8:00 PM

    var selectedPeriod by remember { mutableStateOf("All") } // All | Morning | Afternoon | Evening

    val visibleSlots = when (selectedPeriod) {
        "Morning" -> morningSlots
        "Afternoon" -> afternoonSlots
        "Evening" -> eveningSlots
        else -> slots
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SoftPinkCreamCard),
        border = BorderStroke(1.2.dp, RoseGoldBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            if (!selectedDateHeading.isNullOrBlank()) {
                Text(
                    text = selectedDateHeading,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF1E1A1D),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            // Legend Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(bottom = 10.dp)
            ) {
                LegendItem(color = SlotAvailableGreen, label = "Available")
                LegendItem(color = HotPinkAccent, label = "Selected")
                LegendItem(color = SlotBusyGrey, label = "Busy")
            }

            // Period Quick Filter Pills (All / Morning / Afternoon / Evening — never clipped)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                listOf("All", "Morning", "Afternoon", "Evening").forEach { periodLabel ->
                    val isSel = selectedPeriod == periodLabel
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSel) HotPinkAccent else Color.White,
                        border = BorderStroke(1.dp, if (isSel) HotPinkAccent else RoseGoldBorder.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(if (periodLabel == "Afternoon") 1.25f else if (periodLabel == "All") 0.75f else 1f)
                            .heightIn(min = 38.dp)
                            .clickable { selectedPeriod = periodLabel }
                            .testTag("slot_filter_${periodLabel.lowercase()}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = periodLabel,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isSel) Color.White else Color(0xFF3E3036),
                                maxLines = 1,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            if (visibleSlots.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp, horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val message = when {
                        slots.isEmpty() && !emptyMessage.isNullOrBlank() -> emptyMessage
                        slots.isNotEmpty() && visibleSlots.isEmpty() ->
                            "$selectedPeriod ke sabhi slots nikal chuke hain. All ya agla time period dekhein."
                        else -> "No slots available for this selection."
                    }
                    Text(
                        text = message,
                        fontSize = 13.sp,
                        color = Color(0xFF6B5D63),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                // Crisp 3-column grid of 15-minute slot pills matching reference image
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    visibleSlots.chunked(3).forEach { rowSlots ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowSlots.forEach { slot ->
                                val isSelected = slot.timeText == selectedSlot
                                SlotChip(
                                    slot = slot,
                                    isSelected = isSelected,
                                    onClick = {
                                        if (slot.isAvailable) {
                                            onSlotSelected(slot.timeText)
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(3 - rowSlots.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 11.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SlotChip(
    slot: TimeSlot,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isAvailable = slot.isAvailable

    val backgroundColor by animateColorAsState(
        targetValue = when {
            isSelected -> RosePrimary
            isAvailable -> Color.White
            else -> Color(0xFFF5F3F4)
        },
        label = "slot_bg"
    )

    val contentColor by animateColorAsState(
        targetValue = when {
            isSelected -> Color.White
            isAvailable -> Color(0xFF1E1A1D)
            else -> SlotBusyGrey
        },
        label = "slot_fg"
    )

    val borderColor = when {
        isSelected -> RosePrimary
        isAvailable -> Color(0xFFDCD3D6)
        else -> Color(0xFFEBE6E8)
    }

    Surface(
        color = backgroundColor,
        shape = RoundedCornerShape(11.dp),
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .heightIn(min = 46.dp)
            .clickable(enabled = isAvailable, onClick = onClick)
            .testTag("slot_chip_${slot.timeText.replace(" ", "_")}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
            } else if (!isAvailable) {
                Icon(
                    imageVector = Icons.Default.Block,
                    contentDescription = null,
                    tint = SlotBusyGrey,
                    modifier = Modifier.size(11.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
            }

            Text(
                text = slot.timeText,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = contentColor,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}
