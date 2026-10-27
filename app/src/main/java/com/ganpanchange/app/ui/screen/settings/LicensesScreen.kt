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
            assets.list("licenses").orEmpty().sortedBy { LICENSE_ORDER.indexOf(it).let { i -> if (i < 0) Int.MAX_VALUE else i } }.map { name ->
                (LICENSE_TITLES[name] ?: name.substringBeforeLast('.')) to reflow(assets.open("licenses/$name").bufferedReader().use { it.readText() })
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

/** QA-09: readable titles instead of file names; libraries first. */
private val LICENSE_TITLES = mapOf(
    "libraries.txt" to "Open-source libraries (Apache License 2.0)",
    "jua-OFL.txt" to "Jua font (SIL Open Font License 1.1)",
    "nunito-OFL.txt" to "Nunito font (SIL Open Font License 1.1)",
    "material-symbols-LICENSE.txt" to "Material Symbols (Apache License 2.0)",
)
private val LICENSE_ORDER = LICENSE_TITLES.keys.toList()
private val LIST_ITEM = Regex("""^(\d+\.|\(?[a-z0-9]\)|[•*]).*""")

/**
 * QA-09: licence files are hard-wrapped at about 80 columns, which breaks oddly on a phone. Lines inside a
 * paragraph are joined; blank lines, rules (----) and list items keep their line breaks.
 */
internal fun reflow(text: String): String =
    text.replace("\r\n", "\n").split(Regex("\n[ \t]*\n")).joinToString("\n\n") { para ->
        para.lines().fold(StringBuilder()) { out, raw ->
            val line = raw.trim()
            val keepBreak = out.isEmpty() || line.startsWith("-") || line.matches(LIST_ITEM) ||
                out.endsWith("-") || out.lines().last().trim().all { it == '-' }
            if (out.isNotEmpty()) out.append(if (keepBreak) "\n" else " ")
            out.append(line)
        }.toString()
    }
