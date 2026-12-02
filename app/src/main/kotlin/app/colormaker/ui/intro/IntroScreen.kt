package app.colormaker.ui.intro

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.colormaker.R
import app.colormaker.engine.color.Srgb
import app.colormaker.ui.components.PaintDot
import kotlinx.coroutines.launch

private class IntroPage(@StringRes val title: Int, @StringRes val text: Int, val illustration: List<IllustrationPart>)

/** A small colour sum such as "yellow + blue = green", drawn with paint dots. */
private sealed interface IllustrationPart {
    data class Dot(val hex: String) : IllustrationPart
    data class Sign(val text: String) : IllustrationPart
}

private fun dots(vararg parts: String) = parts.map { if (it.startsWith("#")) IllustrationPart.Dot(it) else IllustrationPart.Sign(it) }

private val pages = listOf(
    IntroPage(R.string.intro_match_title, R.string.intro_match_text, dots("#F0B400", "+", "#1F2B7A", "=", "#4F6B3A")),
    IntroPage(R.string.intro_paints_title, R.string.intro_paints_text, dots("#1F2B7A", "→", "#8C96C8")),
    IntroPage(R.string.intro_light_title, R.string.intro_light_text, dots("#B0772A", "→", "#C89646")),
    IntroPage(R.string.intro_test_title, R.string.intro_test_text, dots("#D7341F", "≈", "#C42E1C")),
)

@Composable
fun IntroScreen(onDone: () -> Unit) {
    val pagerState = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val last = pagerState.currentPage == pages.lastIndex

    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(24.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (!last) TextButton(onClick = onDone) { Text(stringResource(R.string.intro_skip)) }
            }
            HorizontalPager(pagerState, Modifier.weight(1f)) { index ->
                Page(pages[index])
            }
            val pageDescription = stringResource(R.string.intro_page, pagerState.currentPage + 1, pages.size)
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
                    .clearAndSetSemantics { contentDescription = pageDescription },
                horizontalArrangement = Arrangement.Center,
            ) {
                repeat(pages.size) { index ->
                    val colour = if (index == pagerState.currentPage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    Box(Modifier.padding(4.dp).size(8.dp).clip(CircleShape).background(colour))
                }
            }
            Button(
                onClick = { if (last) onDone() else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(if (last) R.string.intro_start else R.string.intro_next))
            }
        }
    }
}

@Composable
private fun Page(page: IntroPage) {
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            Modifier.clearAndSetSemantics {},
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            page.illustration.forEach { part ->
                when (part) {
                    is IllustrationPart.Dot -> PaintDot(requireNotNull(Srgb.parseHex(part.hex)), size = 56.dp)
                    is IllustrationPart.Sign -> Text(part.text, style = MaterialTheme.typography.headlineMedium)
                }
            }
        }
        Text(stringResource(page.title), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Text(stringResource(page.text), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
    }
}
