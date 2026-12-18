package com.grandsphere.plume.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val DrawerInset = 16.dp

@Composable
fun SideMenu(
    open: Boolean,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    onGroup: () -> Unit,
    onOverview: () -> Unit,
    onProfile: () -> Unit,
    onNotes: () -> Unit,
    onAbout: () -> Unit,
    onSettings: () -> Unit,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    Box(Modifier.fillMaxSize()) {
        content()
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .width(72.dp)
                .height(180.dp)
                .background(Color.Black.copy(alpha = 0.01f))
                .systemGestureExclusion()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        var opened = false
                        drag(down.id) { change ->
                            if (!opened && change.position.x > down.position.x + 8f) {
                                opened = true
                                onOpen()
                            }
                        }
                    }
                },
        )
        if (open) {
            BackHandler(onBack = onClose)
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.55f))
                    .clickable(onClick = onClose),
            )
            Column(
                Modifier
                    .align(Alignment.CenterStart)
                    .width(280.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { _, dragAmount ->
                            if (dragAmount < -24f) onClose()
                        }
                    },
            ) {
                Box(
                    Modifier
                        .padding(horizontal = DrawerInset)
                        .height(64.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text("Plume", color = MaterialTheme.colorScheme.onBackground, fontSize = 22.sp)
                }
                DrawerDivider()
                DrawerItem("Group", onGroup)
                DrawerItem("Overview", onOverview)
                DrawerItem("Profile", onProfile)
                DrawerItem("Notes", onNotes)
                DrawerDivider()
                DrawerItem("About", onAbout)
                DrawerItem("Settings", onSettings)
                DrawerDivider()
                DrawerItem("Quit") { (context as Activity).finish() }
            }
        }
    }
}

@Composable
private fun DrawerDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 4.dp),
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
        thickness = 1.dp,
    )
}

@Composable
private fun DrawerItem(label: String, onClick: () -> Unit) {
    Text(
        label,
        color = MaterialTheme.colorScheme.onBackground,
        fontSize = 16.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = DrawerInset, vertical = 14.dp),
    )
}
