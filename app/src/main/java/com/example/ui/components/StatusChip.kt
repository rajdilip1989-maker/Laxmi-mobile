package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.JobStatus
import com.example.ui.theme.StatusCompletedBg
import com.example.ui.theme.StatusCompletedBgDark
import com.example.ui.theme.StatusCompletedFg
import com.example.ui.theme.StatusCompletedFgDark
import com.example.ui.theme.StatusDeliveredBg
import com.example.ui.theme.StatusDeliveredBgDark
import com.example.ui.theme.StatusDeliveredFg
import com.example.ui.theme.StatusDeliveredFgDark
import com.example.ui.theme.StatusPendingBg
import com.example.ui.theme.StatusPendingBgDark
import com.example.ui.theme.StatusPendingFg
import com.example.ui.theme.StatusPendingFgDark
import com.example.ui.theme.StatusWorkingBg
import com.example.ui.theme.StatusWorkingBgDark
import com.example.ui.theme.StatusWorkingFg
import com.example.ui.theme.StatusWorkingFgDark

@Composable
fun statusColors(status: JobStatus): Pair<Color, Color> {
    val dark = isSystemInDarkTheme()
    return when (status) {
        JobStatus.PENDING -> if (dark) StatusPendingBgDark to StatusPendingFgDark else StatusPendingBg to StatusPendingFg
        JobStatus.WORKING -> if (dark) StatusWorkingBgDark to StatusWorkingFgDark else StatusWorkingBg to StatusWorkingFg
        JobStatus.COMPLETED -> if (dark) StatusCompletedBgDark to StatusCompletedFgDark else StatusCompletedBg to StatusCompletedFg
        JobStatus.DELIVERED -> if (dark) StatusDeliveredBgDark to StatusDeliveredFgDark else StatusDeliveredBg to StatusDeliveredFg
    }
}

@Composable
fun StatusDropdownPill(
    status: JobStatus,
    onStatusSelected: (JobStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = statusColors(status)
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            color = bg,
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(50))
                .clickable { expanded = true }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(fg)
                )
                Text(
                    text = status.label,
                    color = fg,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Icon(
                    imageVector = Icons.Rounded.ArrowDropDown,
                    contentDescription = "Change status",
                    tint = fg,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            JobStatus.entries.forEach { option ->
                val (_, optFg) = statusColors(option)
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(optFg)
                            )
                            Text(
                                text = option.label,
                                fontWeight = if (option == status) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    },
                    onClick = {
                        expanded = false
                        if (option != status) onStatusSelected(option)
                    }
                )
            }
        }
    }
}
