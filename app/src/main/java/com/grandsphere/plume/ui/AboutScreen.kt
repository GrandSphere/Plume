package com.grandsphere.plume.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grandsphere.plume.BuildConfig
import com.grandsphere.plume.R
import com.grandsphere.plume.ui.chrome.ScreenBar
import com.grandsphere.plume.ui.chrome.SymbolIcon

private const val REPO = "https://github.com/GrandSphere/Plume"

@Composable
fun AboutScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize()) {
        ScreenBar(title = "About", onBack = onBack)
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_plume_logo),
                contentDescription = "Plume",
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(72.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text("Plume", fontSize = 24.sp, color = MaterialTheme.colorScheme.onBackground)
            Text(
                "Grand Sphere Studios",
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Version: ${BuildConfig.VERSION_NAME}",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            )
            Spacer(Modifier.height(20.dp))
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
                Text("License:", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
                AboutLink("GNU General Public License 3", "$REPO/blob/master/LICENSE", "(GPLv3)")
                Spacer(Modifier.height(16.dp))
                Text("Github:", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
                AboutLink("Github Repository", REPO)
                AboutLink("Latest Release", "$REPO/releases/latest")
                Spacer(Modifier.height(16.dp))
                Text("Donate:", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
                AboutLink("Ko-fi", "https://ko-fi.com/grandspherestudios")
                AboutLink("Liberapay", "https://liberapay.com/GrandSphere")
            }
        }
    }
}

@Composable
private fun AboutLink(title: String, url: String, subtitle: String? = null) {
    val context = LocalContext.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = MaterialTheme.colorScheme.primary, fontSize = 16.sp)
            if (subtitle != null) {
                Text(subtitle, color = MaterialTheme.colorScheme.primary, fontSize = 16.sp)
            }
        }
        SymbolIcon(
            "open_in_new",
            contentDescription = "Open link",
            tint = MaterialTheme.colorScheme.primary,
            size = 18.dp,
        )
    }
}
