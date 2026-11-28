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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.BasicText
import com.mochi.app.data.SettingsRepository
import com.mochi.app.settings.AppGlassSettings
import com.mochi.app.settings.MochiSettings
import com.mochi.app.settings.TargetApp
import com.mochi.glass.GlassConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private object MochiPalette {
    val background = Color(0xFF07131D)
    val surface = Color(0xFF102330)
    val raised = Color(0xFF183747)
    val border = Color(0xFF294858)
    val accent = Color(0xFF79E3E8)
    val accentDeep = Color(0xFF347F91)
    val text = Color(0xFFF1F8FA)
    val secondary = Color(0xFF9CB4C0)
    val muted = Color(0xFF718C9A)
    val warning = Color(0xFFFFC36D)
}

private data class GlassPreset(val label: String, val color: Int)

private val glassPresets = listOf(
    GlassPreset("دخاني", 0xFF121212.toInt()),
    GlassPreset("ثلجي", 0xFFFAFAFA.toInt()),
    GlassPreset("محيطي", 0xFF153B63.toInt()),
    GlassPreset("نعناعي", 0xFF123D3A.toInt()),
)

@Composable
fun SettingsScreen(repository: SettingsRepository) {
    val settings by repository.observeSettings().collectAsState(initial = MochiSettings())
    val instagram = settings[TargetApp.INSTAGRAM]
    val scope = rememberCoroutineScope()
    var advancedOpen by rememberSaveable { mutableStateOf(false) }
    var saveError by rememberSaveable { mutableStateOf(false) }

    fun save(next: AppGlassSettings) {
        scope.launch {
            try {
                repository.saveAppSettings(TargetApp.INSTAGRAM, next)
                saveError = false
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                saveError = true
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = Modifier.fillMaxSize()
                .background(MochiPalette.background)
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Header()
            StatusPanel(instagram.enabled)
            AppSection()
            SectionHeading("مظهر الزجاج", "اضبط خصائص السطح الزجاجي الخاص بـ Instagram.")
            PreviewPanel(instagram)
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Label("تفعيل التأثير داخل Instagram", 14, MochiPalette.text, FontWeight.SemiBold)
                        Label("يُرسل إلى محول Instagram عند توفر إطار تشغيل متوافق.", 11, MochiPalette.secondary)
                    }
                    Toggle(instagram.enabled) { save(instagram.copy(enabled = it)) }
                }
                DividerLine()
                SectionHeading("الشفافية والوضوح", "تحكم في المظهر الأساسي للزجاج.")
                SettingAdjuster("شفافية الزجاج", instagram.transparency, 0f..1f, "%", 0.05f) { save(instagram.copy(transparency = it)) }
                SettingAdjuster("تمويه الخلفية", instagram.blurDp, 0f..24f, " dp", 1f) { save(instagram.copy(blurDp = it)) }
                SettingAdjuster("تشبّع الألوان", instagram.saturation, 0f..3f, "", 0.1f) { save(instagram.copy(saturation = it)) }
                SettingAdjuster("إضاءة الحواف", instagram.highlightIntensity, 0f..1f, "%", 0.05f) { save(instagram.copy(highlightIntensity = it)) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Label("شكل الأطراف", 13, MochiPalette.text, FontWeight.Medium)
                        Label(if (instagram.cornerRadiusDp == GlassConfig.CAPSULE) "كبسولة ناعمة" else "زوايا مستديرة", 11, MochiPalette.secondary)
                    }
                    Toggle(instagram.cornerRadiusDp == GlassConfig.CAPSULE) { capsule ->
                        save(instagram.copy(cornerRadiusDp = if (capsule) GlassConfig.CAPSULE else 22f))
                    }
                }
                if (instagram.cornerRadiusDp != GlassConfig.CAPSULE) {
                    SettingAdjuster("استدارة الزوايا", instagram.cornerRadiusDp.coerceIn(8f, 40f), 8f..40f, " dp", 1f) { save(instagram.copy(cornerRadiusDp = it)) }
                }
                DividerLine()
                SectionHeading("لون الزجاج", "اختر لون الطبقة التي تمزج مع الخلفية.")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    glassPresets.forEach { preset ->
                        val selected = instagram.glassColor == preset.color
                        Column(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                                .background(if (selected) MochiPalette.raised else MochiPalette.background)
                                .border(1.dp, if (selected) MochiPalette.accent else MochiPalette.border, RoundedCornerShape(14.dp))
                                .clickable { save(instagram.copy(glassColor = preset.color)) }
                                .padding(vertical = 11.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Box(Modifier.size(20.dp).clip(CircleShape).background(Color(preset.color)).border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape))
                            Label(preset.label, 10, if (selected) MochiPalette.accent else MochiPalette.secondary, maxLines = 1)
                        }
                    }
                }
                ActionRow(if (advancedOpen) "إخفاء الإعدادات المتقدمة" else "الإعدادات المتقدمة") { advancedOpen = !advancedOpen }
                if (advancedOpen) {
                    SettingAdjuster("الظل الداخلي والخارجي", instagram.shadowIntensity, 0f..1f, "%", 0.05f) { save(instagram.copy(shadowIntensity = it)) }
                    SettingAdjuster("الانعكاس الضوئي", instagram.reflectionIntensity, 0f..1f, "%", 0.05f) { save(instagram.copy(reflectionIntensity = it)) }
                    SettingAdjuster("قوة الانكسار", instagram.refractionAmountDp, 0f..48f, " dp", 1f) { save(instagram.copy(refractionAmountDp = it)) }
                    SettingAdjuster("تشتت الألوان", instagram.chromaticAberration, 0f..1f, "%", 0.05f) { save(instagram.copy(chromaticAberration = it)) }
                    SettingAdjuster("نعومة الحركة", instagram.animationIntensity, 0f..1f, "%", 0.05f) { save(instagram.copy(animationIntensity = it)) }
                    SettingAdjuster("جودة التقاط الخلفية", instagram.backdropResolutionScale, 0.1f..1f, "%", 0.05f) { save(instagram.copy(backdropResolutionScale = it)) }
                }
                DividerLine()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    ActionRow("استعادة الافتراضي") { save(AppGlassSettings.defaultsFor(TargetApp.INSTAGRAM)) }
                    Label("يحفظ تلقائياً", 11, MochiPalette.accent)
                }
            }
            FutureAppsPanel()
            if (saveError) {
                Panel {
                    Label("تعذر حفظ الإعدادات. تحقق من مساحة التخزين ثم حاول مجدداً.", 12, MochiPalette.warning)
                }
            }
            Label("MOCHI  •  إعدادات محلية على هذا الجهاز", 11, MochiPalette.muted, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun Header() {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Label("MOCHI", 29, MochiPalette.text, FontWeight.ExtraBold, letterSpacing = 2f)
            Label("LIQUID GLASS CONTROL", 9, MochiPalette.secondary, letterSpacing = 2f)
        }
        Box(Modifier.size(52.dp).clip(CircleShape).background(Brush.linearGradient(listOf(MochiPalette.accent, Color(0xFF438CCB), Color(0xFF9BE5C9)))).padding(2.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxSize().clip(CircleShape).background(MochiPalette.background), contentAlignment = Alignment.Center) {
                Label("M", 21, MochiPalette.accent, FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun StatusPanel(enabled: Boolean) {
    Panel(container = MochiPalette.surface) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(8.dp).clip(CircleShape)
                    .background(if (enabled) MochiPalette.accent else MochiPalette.warning),
            )
            Spacer(Modifier.width(9.dp))
            Label(
                if (enabled) "التأثير مفعّل في إعدادات MOCHI" else "المحرك جاهز — التأثير متوقف",
                13,
                MochiPalette.text,
                FontWeight.SemiBold,
            )
        }
        Label(
            "تُرسل الإعدادات بأمان إلى محول Instagram. يتطلب ظهور التأثير إطار تشغيل Xposed متوافقاً وتفعيل MOCHI ضمن نطاق Instagram.",
            12,
            MochiPalette.secondary,
            lineHeight = 18,
        )
    }
}

@Composable
private fun AppSection() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeading("التطبيقات", "إعداد مستقل لكل تطبيق مدعوم.")
        TargetApp.entries.forEach { app ->
            val selected = app == TargetApp.INSTAGRAM
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                    .background(if (selected) MochiPalette.raised else MochiPalette.surface)
                    .border(1.dp, if (selected) MochiPalette.accent.copy(alpha = 0.45f) else MochiPalette.border, RoundedCornerShape(18.dp))
                    .padding(horizontal = 15.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(MochiPalette.background), contentAlignment = Alignment.Center) {
                    Label(app.title.take(1), 15, MochiPalette.accent, FontWeight.Bold)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Label(app.title, 13, MochiPalette.text, FontWeight.SemiBold)
                    Label(if (selected) "متاح لضبط الإعدادات" else "سيُضاف في تحديث لاحق", 11, MochiPalette.secondary)
                }
                Label(if (selected) "قيد الإعداد" else "قريباً", 10, if (selected) MochiPalette.accent else MochiPalette.muted)
            }
        }
    }
}

@Composable
private fun PreviewPanel(settings: AppGlassSettings) {
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        SectionHeading("معاينة مباشرة", "تتغير مع قيم الشفافية واللون والاستدارة.")
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Brush.linearGradient(listOf(Color(0xFF1D4260), Color(0xFF4D8D9C), Color(0xFF152B46), Color(0xFF7A8B9B)))).padding(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Label("Instagram", 13, Color.White, FontWeight.SemiBold)
                    Label("PREVIEW", 10, Color.White.copy(alpha = 0.75f))
                }
                Label("Liquid surfaces, naturally.", 17, Color.White, FontWeight.Medium)
                val radius = if (settings.cornerRadiusDp == GlassConfig.CAPSULE) 50.dp else settings.cornerRadiusDp.coerceIn(8f, 40f).dp
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(radius))
                        .background(Color(settings.glassColor).copy(alpha = (1f - settings.transparency).coerceIn(0.08f, 0.95f)))
                        .border(1.dp, Color.White.copy(alpha = settings.highlightIntensity.coerceIn(0.05f, 0.8f)), RoundedCornerShape(radius))
                        .padding(vertical = 12.dp, horizontal = 5.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf("الرئيسية", "ريلز", "رسائل", "بحث", "حسابي").forEachIndexed { index, label ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(Modifier.size(if (index == 0) 8.dp else 6.dp).clip(CircleShape).background(Color.White.copy(alpha = if (index == 0) 1f else 0.55f)))
                            Label(label, 8, Color.White, maxLines = 1)
                        }
                    }
                }
            }
        }
        Label("معاينة تقريبية داخل MOCHI وليست تصويراً حقيقياً لخلفية Instagram.", 11, MochiPalette.secondary)
    }
}

@Composable
private fun SettingAdjuster(title: String, value: Float, range: ClosedFloatingPointRange<Float>, suffix: String, step: Float, onChange: (Float) -> Unit) {
    val safeStep = step.coerceAtLeast(0.001f)
    var draft by remember(value) { mutableFloatStateOf(value.coerceIn(range.start, range.endInclusive)) }
    val display = if (suffix == "%") "${(draft * 100f).roundToInt()}%" else if (suffix.isBlank()) String.format(Locale.US, "%.1f", draft) else "${draft.roundToInt()}$suffix"
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Label(title, 13, MochiPalette.text, FontWeight.Medium)
            Label(display, 12, MochiPalette.accent, FontWeight.SemiBold)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AdjustButton("−", enabled = draft > range.start) { draft = (draft - safeStep).coerceAtLeast(range.start); onChange(draft) }
            Box(Modifier.weight(1f).height(8.dp).clip(CircleShape).background(MochiPalette.border)) {
                val fraction = ((draft - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
                Box(Modifier.fillMaxWidth(fraction).height(8.dp).clip(CircleShape).background(Brush.horizontalGradient(listOf(MochiPalette.accentDeep, MochiPalette.accent))))
            }
            AdjustButton("+", enabled = draft < range.endInclusive) { draft = (draft + safeStep).coerceAtMost(range.endInclusive); onChange(draft) }
        }
    }
}

@Composable
private fun AdjustButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).clip(RoundedCornerShape(13.dp)).background(if (enabled) MochiPalette.raised else MochiPalette.surface).clickable(enabled = enabled, onClick = onClick), contentAlignment = Alignment.Center) {
        Label(label, 20, if (enabled) MochiPalette.accent else MochiPalette.muted, FontWeight.Medium)
    }
}

@Composable
private fun Toggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Box(
        Modifier.width(54.dp).height(48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.fillMaxWidth().height(32.dp).clip(CircleShape)
                .background(if (checked) MochiPalette.accentDeep else MochiPalette.border)
                .padding(4.dp),
            contentAlignment = if (checked) Alignment.CenterStart else Alignment.CenterEnd,
        ) {
            Box(Modifier.size(24.dp).clip(CircleShape).background(if (checked) Color.White else MochiPalette.secondary))
        }
    }
}

@Composable
private fun Panel(container: Color = MochiPalette.surface, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(container).border(1.dp, MochiPalette.border.copy(alpha = 0.72f), RoundedCornerShape(24.dp)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp), content = content)
}

@Composable
private fun DividerLine() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.09f)))
}

@Composable
private fun ActionRow(label: String, onClick: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 11.dp)) {
        Label(label, 12, MochiPalette.accent, FontWeight.SemiBold)
    }
}

@Composable
private fun FutureAppsPanel() {
    Panel(container = MochiPalette.background) {
        Label("دعم WhatsApp وYouTube وTikTok وDouyin غير مفعّل بعد. لن تظهر مفاتيح تشغيل غير متصلة بوظيفة حقيقية.", 11, MochiPalette.secondary, lineHeight = 17)
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Label(title, 17, MochiPalette.text, FontWeight.Bold)
        Label(subtitle, 11, MochiPalette.secondary, lineHeight = 16)
    }
}

@Composable
private fun Label(
    value: String,
    size: Int,
    color: Color,
    weight: FontWeight = FontWeight.Normal,
    modifier: Modifier = Modifier,
    maxLines: Int = 2,
    letterSpacing: Float = 0f,
    lineHeight: Int = size + 5,
) {
    BasicText(
        text = value,
        modifier = modifier,
        style = TextStyle(color = color, fontSize = size.sp, fontWeight = weight, letterSpacing = letterSpacing.sp, lineHeight = lineHeight.sp),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}
