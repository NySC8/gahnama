package ir.gahnama

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import kotlin.math.abs

private data class DayRow(val d: Int, val weekday: String, val date: LocalDate, val evs: List<Ev>)

@Composable
fun EventsScreen() {
    val cs = MaterialTheme.colorScheme
    val now = remember { Dates.info(LocalDate.now()).fa }
    var y by remember { mutableIntStateOf(now.y) }
    var m by remember { mutableIntStateOf(now.m) }
    var editing by remember { mutableStateOf<Pair<LocalDate, Ev>?>(null) }
    fun step(k: Int) { val n = m - 1 + k; y += Math.floorDiv(n, 12); m = Math.floorMod(n, 12) + 1 }
    val rows = remember(y, m, Prefs.offset, Prefs.world, Prefs.religious, Events.all) {
        (1..Dates.monthLength(y, m)).mapNotNull { d ->
            val dt = Dates.fromPersian(y, m, d)
            Events.forDay(dt).takeIf { it.isNotEmpty() }?.let { DayRow(d, Dates.info(dt, Prefs.offset).weekday, dt, it) }
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton({ step(-1) }) { Icon(Ic.Right, "ماه قبل") }
            AnimatedContent(y * 12 + m, Modifier.weight(1f), transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) }, label = "t") { _ ->
                Text("${Dates.faMonths[m - 1]} ${y.fa()}", Modifier.fillMaxWidth(), textAlign = TextAlign.Center, style = MaterialTheme.typography.headlineMedium)
            }
            FilledTonalIconButton({ step(1) }) { Icon(Ic.Left, "ماه بعد") }
        }
        Panel(Modifier.animateContentSize()) {
            if (rows.isEmpty()) Text("مناسبتی برای این ماه ثبت نشده است.", Modifier.padding(vertical = 8.dp), color = cs.onSurfaceVariant)
            rows.forEachIndexed { k, r ->
                if (k > 0) Hr()
                Row(Modifier.padding(vertical = 4.dp)) {
                    DayTile(r.d.fa(), 48.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(r.weekday, color = cs.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                        r.evs.forEach { e -> EventLine(e) { editing = r.date to e } }
                    }
                }
            }
        }
    }
    editing?.let { (dt, e) -> EventDialog(e, dt) { editing = null } }
}

@Composable
fun SettingsScreen() {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        Prefs.update { notif = ok }; Notifier.refresh(ctx)
    }
    var sure by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("تنظیمات", style = MaterialTheme.typography.headlineMedium)

        SectionTitle("ظاهر")
        Panel {
            Text("حالت نمایش", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Chips(listOf("سیستم", "روشن", "تاریک"), Prefs.theme) { k -> Prefs.update { theme = k } }
            Hr()
            Text("رنگ‌بندی", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            Swatches()
        }

        SectionTitle("مناسبت‌ها و تاریخ")
        Panel {
            Toggle("مناسبت‌های مذهبی", Prefs.religious) { v -> Prefs.update { religious = v } }
            Hr()
            Toggle("مناسبت‌های جهانی", Prefs.world) { v -> Prefs.update { world = v } }
            Hr()
            Toggle("نمایش تاریخ قمری", Prefs.hijri) { v -> Prefs.update { hijri = v }; Notifier.refresh(ctx) }
            Hr()
            Text("اصلاح روز قمری", style = MaterialTheme.typography.titleMedium)
            Text("اگر روز قمری با تقویم رسمی یک روز اختلاف داشت، اینجا جابه‌جا کنید.", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            Chips(listOf(-2, -1, 0, 1, 2).map { (if (it > 0) "+" else if (it < 0) "−" else "") + abs(it).fa() }, Prefs.offset + 2) { k ->
                Prefs.update { offset = k - 2 }; Notifier.refresh(ctx)
            }
            Hr()
            Text("برای ویرایش یا حذف هر مناسبت، در صفحهٔ تقویم روی آن بزنید.", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            TextButton({ if (sure) { Events.reset(ctx); sure = false } else sure = true }) {
                Text(if (sure) "برای تأیید دوباره بزنید (ویرایش‌ها پاک می‌شود)" else "بازنشانی مناسبت‌ها به پیش‌فرض", color = cs.error)
            }
        }

        SectionTitle("نوار وضعیت و ویجت")
        Panel {
            Toggle("عدد روز در نوار بالای گوشی", Prefs.notif, "عدد امروز همیشه در نوار وضعیت دیده می‌شود") { on ->
                if (on && Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                    ask.launch(Manifest.permission.POST_NOTIFICATIONS)
                else { Prefs.update { notif = on }; Notifier.refresh(ctx) }
            }
            Hr()
            Text("برای تغییر خودکار عدد در نیمه‌شب، «شروع خودکار» را روشن و باتری را «بدون محدودیت» کنید (گوشی‌های شیائومی).", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            TextButton({ ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))) }) { Text("باز کردن تنظیمات برنامه") }
            Hr()
            Text("ویجت: صفحهٔ اصلی گوشی را نگه دارید ← ویجت‌ها ← گاه‌نما.", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }

        SectionTitle("بروزرسانی")
        Panel {
            Text("نسخهٔ فعلی: ${Updater.versionName(ctx)}", style = MaterialTheme.typography.bodyLarge)
            val s = Updater.state
            val msg = when (s) { is Updater.S.Latest -> "نسخهٔ شما به‌روز است"; is Updater.S.New -> "نسخهٔ ${s.tag} آماده است (در صفحهٔ تقویم)"; is Updater.S.Err -> s.msg; else -> "" }
            if (msg.isNotEmpty()) Text(msg, color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(10.dp))
            FilledTonalButton({ Updater.check(ctx, true) }, Modifier.fillMaxWidth().height(52.dp)) { Text("بررسی بروزرسانی") }
        }
    }
}

/** انتخاب رنگ‌بندی با دایره‌های رنگی؛ حلقهٔ انتخاب با انیمیشن ظاهر می‌شود */
@Composable
private fun Swatches() {
    val dark = LocalDark.current
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Palettes.forEachIndexed { k, p ->
            val scheme = if (dark) p.dark else p.light
            val sel = Prefs.palette == k
            val ring by animateColorAsState(if (sel) cs.onSurface else Color.Transparent, tween(200), label = "ring")
            Box(
                Modifier.size(52.dp).border(2.5.dp, ring, CircleShape).padding(4.dp).clip(CircleShape).background(scheme.primary)
                    .clickable { Prefs.update { palette = k } },
                Alignment.Center,
            ) { if (sel) Icon(Ic.Check, null, tint = scheme.onPrimary) }
        }
    }
    Text(Palettes[Prefs.palette.coerceIn(0, Palettes.lastIndex)].name, Modifier.padding(top = 8.dp), color = cs.onSurfaceVariant)
}

@Composable
fun AboutScreen() {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(88.dp).clip(RoundedCornerShape(26.dp)).background(cs.primary), Alignment.Center) {
                Icon(Ic.Calendar, null, Modifier.size(46.dp), tint = cs.onPrimary)
            }
            Spacer(Modifier.height(14.dp))
            Text("گاه‌نما", style = MaterialTheme.typography.headlineMedium, color = cs.primary)
            Text("GAHNAMA · نسخهٔ ${Updater.versionName(ctx)}", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        Panel {
            Text("دقت تاریخ‌ها", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                "تاریخ شمسی و میلادی با ICU سیستم محاسبه می‌شود. تاریخ قمری و تعطیلات مذهبی، برای ماه‌هایی که گزارش استهلال یا تقویم رسمی کشور منتشر شده، از جدول رسمی می‌آید؛ برای بقیهٔ ماه‌ها محاسبه‌ای است و ممکن است یک روز اختلاف داشته باشد (با «اصلاح روز قمری» در تنظیمات قابل تنظیم است).",
                style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant,
            )
            Hr()
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://gahnama.bipolarchat.ir"))) }.padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("وب‌سایت گاه‌نما", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Icon(Ic.Left, null, tint = cs.onSurfaceVariant)
            }
        }
    }
}
