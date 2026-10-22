package com.ganpanchange.app.ui.screen.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ganpanchange.app.R
import com.ganpanchange.app.ui.component.SubTopBar
import com.ganpanchange.app.ui.theme.GanpanColors
import com.ganpanchange.app.ui.theme.GanpanType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Bundled font and icon licences (assets/licenses: Nunito OFL, Jua OFL, Material Symbols Apache 2.0). */
@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val assets = LocalContext.current.assets
    var licenses by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    LaunchedEffect(assets) {
        licenses = withContext(Dispatchers.IO) {
            assets.list("licenses").orEmpty().sorted().map { name ->
                name.substringBeforeLast('.') to assets.open("licenses/$name").bufferedReader().use { it.readText() }
            }
        }
    }
    Column(Modifier.fillMaxSize().background(GanpanColors.background).statusBarsPadding().navigationBarsPadding()) {
        SubTopBar(stringResource(R.string.licenses), R.drawable.ms_arrow_back, stringResource(R.string.back), onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            licenses.forEach { (name, text) ->
                Text(name, style = GanpanType.rowTitleStrong, color = GanpanColors.textPrimary, modifier = Modifier.padding(top = 8.dp, bottom = 6.dp))
                Text(
                    text, style = GanpanType.caption.copy(fontWeight = GanpanType.rowSubtitle.fontWeight), color = GanpanColors.textSecondary,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(GanpanColors.surface).padding(12.dp),
                )
            }
        }
    }
}
