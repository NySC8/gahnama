package ir.gahnama

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** اجزای مشترک رابط کاربری */
@Composable
fun Panel(modifier: Modifier = Modifier, pad: Dp = 16.dp, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier.fillMaxWidth(), MaterialTheme.shapes.medium,
        // contentColor صریح: بدون آن، در تم تاریک متن‌ها سیاه می‌ماند
        CardDefaults.cardColors(containerColor = glassFill(), contentColor = MaterialTheme.colorScheme.onSurface),
        border = BorderStroke(1.dp, glassStroke()),
    ) {
        Column(Modifier.padding(pad), content = content)
    }
}

@Composable
fun SectionTitle(text: String) =
    Text(text, Modifier.padding(start = 4.dp, top = 12.dp, bottom = 2.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)

@Composable
fun Hr() = HorizontalDivider(Modifier.padding(vertical = 6.dp), color = glassStroke())

@Composable
fun DayTile(text: String, size: Dp = 56.dp) {
    val cs = MaterialTheme.colorScheme
    Box(Modifier.size(size).clip(RoundedCornerShape(size / 3.5f)).background(cs.primary), Alignment.Center) {
        Text(text, color = cs.onPrimary, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
fun Tag(text: String, hot: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    Box(Modifier.clip(RoundedCornerShape(8.dp)).background(if (hot) cs.error.copy(alpha = 0.12f) else cs.surfaceVariant).padding(horizontal = 10.dp, vertical = 2.dp)) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = if (hot) cs.error else cs.onSurfaceVariant)
    }
}

/** ردیف مناسبت: نوار رنگی نوع مناسبت + عنوان + برچسب نوع */
@Composable
fun EventLine(e: Ev, onClick: (() -> Unit)? = null) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(enabled = onClick != null) { onClick?.invoke() }.padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(4.dp).height(26.dp).clip(RoundedCornerShape(2.dp)).background(evColor(e)))
        Spacer(Modifier.width(12.dp))
        Text(e.n, Modifier.weight(1f), color = if (e.h) cs.error else cs.onSurface, style = MaterialTheme.typography.bodyLarge)
        Text(if (e.h) "تعطیل" else e.typeName, color = if (e.h) cs.error else cs.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun Chips(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) =
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEachIndexed { k, l -> FilterChip(selected == k, { onSelect(k) }, { Text(l) }, Modifier.height(44.dp)) }
    }

@Composable
fun Toggle(title: String, checked: Boolean, subtitle: String? = null, onChange: (Boolean) -> Unit) =
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        Switch(checked, onChange)
    }

/** نوار بروزرسانی: وقتی نسخهٔ تازه‌تری در ریلیز گیت‌هاب باشد نمایش داده می‌شود. */
@Composable
fun UpdateBanner() {
    val ctx = LocalContext.current
    when (val s = Updater.state) {
        is Updater.S.New -> Panel {
            Text("نسخهٔ جدید ${s.tag} آماده است", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            Button({ Updater.install(ctx, s.url) }, Modifier.fillMaxWidth().height(52.dp)) {
                Icon(Ic.Download, null); Spacer(Modifier.width(8.dp)); Text("بروزرسانی")
            }
        }
        is Updater.S.Busy -> Panel {
            Text("در حال دانلود… ${s.pct.fa()}٪")
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(progress = { s.pct / 100f }, modifier = Modifier.fillMaxWidth())
        }
        is Updater.S.Err -> Panel { Text(s.msg, color = MaterialTheme.colorScheme.error) }
        else -> {}
    }
}
