package com.example.bautagebuch.project

import com.example.bautagebuch.ui.common.*
import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bautagebuch.*
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TermineTabInhalt(
    termine: List<TerminEintrag>,
    auswahlAktiv: Boolean,
    ausgewaehlteIds: List<String>,
    onTerminClick: (TerminEintrag) -> Unit,
    onTerminLongClick: (TerminEintrag) -> Unit
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(termine) { t ->
            val istAusgewaehlt = ausgewaehlteIds.contains(t.id)
            InfoCard(
                modifier = Modifier.combinedClickable(
                    onClick = { onTerminClick(t) },
                    onLongClick = { onTerminLongClick(t) }
                )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (auswahlAktiv) {
                        Text(if (istAusgewaehlt) "✓" else "○", color = PrimaryOrange, fontSize = 22.sp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(t.gewerk, color = TextWhite, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text("📅 ${t.datum}", color = TextGray, fontSize = 13.sp)
                        if (t.notizen.isNotBlank()) Text(t.notizen, color = TextGray, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
