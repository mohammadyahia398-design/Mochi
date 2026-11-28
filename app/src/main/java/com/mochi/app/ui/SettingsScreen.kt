package com.mochi.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.app.data.SettingsRepository
import com.mochi.app.settings.AppGlassSettings
import com.mochi.app.settings.MochiSettings
import com.mochi.app.settings.TargetApp
import com.mochi.glass.GlassConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private data class GlassPreset(val id: String, val label: String, val color: Int)

private val glassPresets = listOf(
    GlassPreset("night", "دخاني", 0xFF121212.toInt()),
    GlassPreset("ice", "ثلجي", 0xFFFAFAFA.toInt()),
    GlassPreset("ocean", "محيطي", 0xFF153B63.toInt()),
    GlassPreset("mint", "نعناعي", 0xFF123D3A.toInt()),
)

@Composable
fun SettingsScreen(repository: SettingsRepository) {
    val settings by repository.observeSettings().collectAsState(initial = MochiSettings())
    val instagram = settings[TargetApp.INSTAGRAM]
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var advancedOpen by rememberSaveable { mutableStateOf(false) }

    fun save(next: AppGlassSettings) {
        scope.launch {
            try {
                repository.saveAppSettings(TargetApp.INSTAGRAM, next)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                snackbar.showSnackbar("تعذر حفظ الإعدادات. حاول مرة أخرى.")
            }
        }
    }

    androidx.compose.runtime.CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
    ) {
        Scaffold(
            containerColor = Color(0xFF07111B),
            snackbarHost = { SnackbarHost(hostState = snackbar) },
        ) { insets ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(insets)
                    .padding(top = 14.dp, bottom = 34.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Header()
                StatusPanel()
                AppSection()
                SectionHeading("مظهر الزجاج", "عدّل التأثير واحفظه لإعداد Instagram.")
                PreviewPanel(instagram)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF101E2B)),
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("تفعيل إعداد Instagram", fontWeight = FontWeight.SemiBold)
                                Text(
                                    "يُحفظ الآن، ويُطبّق بعد ربط الدفعة الرابعة.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp,
                                )
                            }
                            Switch(
                                checked = instagram.enabled,
                                onCheckedChange = { save(instagram.copy(enabled = it)) },
                            )
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                        SectionHeading("الشفافية والوضوح", "القيم محفوظة بشكل مستقل لهذا التطبيق.")
                        SettingSlider(
                            title = "شفافية الزجاج",
                            value = instagram.transparency,
                            range = 0f..1f,
                            steps = 19,
                            valueText = "${(instagram.transparency * 100).roundToInt()}%",
                            onChange = { save(instagram.copy(transparency = it)) },
                        )
                        SettingSlider(
                            title = "تمويه الخلفية",
                            value = instagram.blurDp,
                            range = 0f..24f,
                            steps = 23,
                            valueText = "${instagram.blurDp.roundToInt()} dp",
                            onChange = { save(instagram.copy(blurDp = it)) },
                        )
                        SettingSlider(
                            title = "تشبّع الألوان",
                            value = instagram.saturation,
                            range = 0f..3f,
                            steps = 29,
                            valueText = String.format(Locale.US, "%.1f", instagram.saturation),
                            onChange = { save(instagram.copy(saturation = it)) },
                        )
                        SettingSlider(
                            title = "إضاءة الحواف",
                            value = instagram.highlightIntensity,
                            range = 0f..1f,
                            steps = 19,
                            valueText = "${(instagram.highlightIntensity * 100).roundToInt()}%",
                            onChange = { save(instagram.copy(highlightIntensity = it)) },
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("شكل الأطراف", fontWeight = FontWeight.Medium)
                                Text(
                                    if (instagram.cornerRadiusDp == GlassConfig.CAPSULE) "كبسولة ناعمة"
                                    else "زوايا مستديرة",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp,
                                )
                            }
                            Switch(
                                checked = instagram.cornerRadiusDp == GlassConfig.CAPSULE,
                                onCheckedChange = { capsule ->
                                    save(instagram.copy(
                                        cornerRadiusDp = if (capsule) GlassConfig.CAPSULE else 22f,
                                    ))
                                },
                            )
                        }
                        if (instagram.cornerRadiusDp != GlassConfig.CAPSULE) {
                            SettingSlider(
                                title = "استدارة الزوايا",
                                value = instagram.cornerRadiusDp.coerceIn(8f, 40f),
                                range = 8f..40f,
                                steps = 31,
                                valueText = "${instagram.cornerRadiusDp.roundToInt()} dp",
                                onChange = { save(instagram.copy(cornerRadiusDp = it)) },
                            )
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                        SectionHeading("لون الزجاج", "اختر درجة اللون التي ستظهر فوق الخلفية.")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            glassPresets.forEach { preset ->
                                FilterChip(
                                    selected = instagram.glassColor == preset.color,
                                    onClick = { save(instagram.copy(glassColor = preset.color)) },
                                    label = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(preset.color))
                                                    .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(preset.label)
                                        }
                                    },
                                )
                            }
                        }
                        TextButton(onClick = { advancedOpen = !advancedOpen }) {
                            Text(if (advancedOpen) "إخفاء الإعدادات المتقدمة" else "الإعدادات المتقدمة")
                        }
                        if (advancedOpen) {
                            SettingSlider(
                                title = "الظل الداخلي والخارجي",
                                value = instagram.shadowIntensity,
                                range = 0f..1f,
                                steps = 19,
                                valueText = "${(instagram.shadowIntensity * 100).roundToInt()}%",
                                onChange = { save(instagram.copy(shadowIntensity = it)) },
                            )
                            SettingSlider(
                                title = "الانعكاس الضوئي",
                                value = instagram.reflectionIntensity,
                                range = 0f..1f,
                                steps = 19,
                                valueText = "${(instagram.reflectionIntensity * 100).roundToInt()}%",
                                onChange = { save(instagram.copy(reflectionIntensity = it)) },
                            )
                            SettingSlider(
                                title = "قوة الانكسار",
                                value = instagram.refractionAmountDp,
                                range = 0f..48f,
                                steps = 47,
                                valueText = "${instagram.refractionAmountDp.roundToInt()} dp",
                                onChange = { save(instagram.copy(refractionAmountDp = it)) },
                            )
                            SettingSlider(
                                title = "تشتت الألوان",
                                value = instagram.chromaticAberration,
                                range = 0f..1f,
                                steps = 19,
                                valueText = "${(instagram.chromaticAberration * 100).roundToInt()}%",
                                onChange = { save(instagram.copy(chromaticAberration = it)) },
                            )
                            SettingSlider(
                                title = "نعومة الحركة",
                                value = instagram.animationIntensity,
                                range = 0f..1f,
                                steps = 19,
                                valueText = "${(instagram.animationIntensity * 100).roundToInt()}%",
                                onChange = { save(instagram.copy(animationIntensity = it)) },
                            )
                            SettingSlider(
                                title = "جودة التقاط الخلفية",
                                value = instagram.backdropResolutionScale,
                                range = 0.1f..1f,
                                steps = 17,
                                valueText = "${(instagram.backdropResolutionScale * 100).roundToInt()}%",
                                onChange = { save(instagram.copy(backdropResolutionScale = it)) },
                            )
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(onClick = { save(AppGlassSettings.defaultsFor(TargetApp.INSTAGRAM)) }) {
                                Text("استعادة الافتراضي")
                            }
                            Text(
                                "يحفظ تلقائياً",
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
                FutureAppsPanel()
                Text(
                    "MOCHI • إعدادات محلية على هذا الجهاز",
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFF71899A),
                    fontSize = 11.sp,
                )
            }
        }
    }
}

@Composable
private fun Header() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                "MOCHI",
                color = Color(0xFFF0F7FC),
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.sp,
            )
            Text(
                "LIQUID GLASS CONTROL",
                color = Color(0xFF82A1B6),
                fontSize = 9.sp,
                letterSpacing = 2.sp,
            )
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF75E7EF), Color(0xFF438CCB), Color(0xFF9BE5C9)),
                    ),
                )
                .padding(2.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(Color(0xFF0B1B29)),
                contentAlignment = Alignment.Center,
            ) {
                Text("M", color = Color(0xFF8CEAF0), fontWeight = FontWeight.Bold, fontSize = 20.sp)
            }
        }
    }
}

@Composable
private fun StatusPanel() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF102633)),
        shape = RoundedCornerShape(22.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFFFC36D)))
                Spacer(Modifier.width(8.dp))
                Text("المحرك جاهز — الربط النهائي لم يكتمل", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
            Text(
                "يمكنك ضبط المظهر وحفظه الآن. تطبيق الإعدادات داخل Instagram يحتاج الدفعة الرابعة وإطار تشغيل متوافق.",
                color = Color(0xFFB5C8D5),
                fontSize = 12.sp,
                lineHeight = 18.sp,
            )
        }
    }
}

@Composable
private fun AppSection() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeading("التطبيقات", "إعداد مستقل لكل تطبيق مدعوم.")
        TargetApp.entries.forEach { app ->
            val selected = app == TargetApp.INSTAGRAM
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = if (selected) Color(0xFF183445) else Color(0xFF0E1B27),
                border = if (selected) androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF5CCEDB).copy(alpha = 0.45f)) else null,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(36.dp).clip(RoundedCornerShape(12.dp))
                            .background(if (selected) Color(0xFF24566A) else Color(0xFF1A2A38)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(app.title.take(1), color = Color(0xFFBFEFF2), fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(app.title, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (selected) "متاح لضبط الإعدادات" else "سيُضاف في تحديث لاحق",
                            color = Color(0xFF9DB1BF),
                            fontSize = 11.sp,
                        )
                    }
                    Text(
                        if (selected) "قيد الإعداد" else "قريباً",
                        color = if (selected) Color(0xFF82E3E8) else Color(0xFF71899A),
                        fontSize = 11.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewPanel(settings: AppGlassSettings) {
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        SectionHeading("معاينة مباشرة", "تتغير مع قيم الشفافية واللون والاستدارة.")
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF1D4260), Color(0xFF4D8D9C), Color(0xFF152B46), Color(0xFF7A8B9B)),
                    ),
                )
                .padding(15.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Instagram", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("Preview", color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
                }
                Text(
                    "Liquid surfaces, naturally.",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                )
                val radius = if (settings.cornerRadiusDp == GlassConfig.CAPSULE) 50.dp
                    else settings.cornerRadiusDp.coerceIn(8f, 40f).dp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(radius))
                        .background(Color(settings.glassColor).copy(alpha = (1f - settings.transparency).coerceIn(0.08f, 0.95f)))
                        .border(
                            1.dp,
                            Color.White.copy(alpha = settings.highlightIntensity.coerceIn(0.05f, 0.8f)),
                            RoundedCornerShape(radius),
                        )
                        .padding(vertical = 11.dp, horizontal = 7.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf("الرئيسية", "ريلز", "رسائل", "بحث", "حسابي").forEachIndexed { index, label ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                Modifier.size(if (index == 0) 8.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(if (index == 0) Color.White else Color.White.copy(alpha = 0.5f)),
                            )
                            Text(label, color = Color.White, fontSize = 8.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
        Text(
            "هذه معاينة شكلية داخل MOCHI وليست تصويراً حقيقياً لخلفية Instagram.",
            color = Color(0xFF91A8B8),
            fontSize = 11.sp,
        )
    }
}

@Composable
private fun SettingSlider(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    valueText: String,
    onChange: (Float) -> Unit,
) {
    var draft by remember(value) { mutableFloatStateOf(value.coerceIn(range.start, range.endInclusive)) }
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        val liveValueText = when {
            valueText.endsWith("%") -> "${(draft * 100f).roundToInt()}%"
            valueText.endsWith(" dp") -> "${draft.roundToInt()} dp"
            else -> String.format(Locale.US, "%.1f", draft)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, fontWeight = FontWeight.Medium, fontSize = 13.sp)
            Text(liveValueText, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
        }
        Slider(
            value = draft,
            onValueChange = { draft = it },
            valueRange = range,
            steps = steps,
            onValueChangeFinished = { onChange(draft) },
        )
    }
}

@Composable
private fun FutureAppsPanel() {
    Text(
        "دعم WhatsApp وYouTube وTikTok وDouyin غير مفعّل بعد. لن تظهر مفاتيح تشغيل غير متصلة بوظيفة حقيقية.",
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF111F2B))
            .padding(14.dp),
        color = Color(0xFF9DB1BF),
        fontSize = 11.sp,
        lineHeight = 17.sp,
    )
}

@Composable
private fun SectionHeading(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, color = Color(0xFFF0F7FC), fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = Color(0xFF93AABB), fontSize = 11.sp, lineHeight = 16.sp)
    }
}
