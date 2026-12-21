package com.inshirah.app.features.personal

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inshirah.app.core.designsystem.AccentLabel
import com.inshirah.app.core.designsystem.BrandPalette
import com.inshirah.app.core.designsystem.DarkCard
import com.inshirah.app.core.designsystem.GradientActionButton
import com.inshirah.app.core.designsystem.MutedNote
import com.inshirah.app.core.designsystem.ScreenHeading
import com.inshirah.app.core.designsystem.ScreenPage
import com.inshirah.app.core.designsystem.SectionTitle
import com.inshirah.app.data.repository.PersonalRepository
import com.inshirah.app.data.repository.PersonalVaultState
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

private fun formatDay(epochDay: Long): String = LocalDate.ofEpochDay(epochDay)
    .format(DateTimeFormatter.ofPattern("d MMMM", Locale("ar")))

@Composable
fun PersonalScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val repository = remember(context) { PersonalRepository(context) }
    val state by repository.state.collectAsState(initial = PersonalVaultState())
    val scope = rememberCoroutineScope()
    var storageError by remember { mutableStateOf(false) }
    val today = LocalDate.now().toEpochDay()
    val records = state.records

    ScreenPage(modifier.verticalScroll(rememberScrollState())) {
        ScreenHeading("مساحتك الشخصية", "متابعة خاصة تُحفظ مشفّرة على هذا الجهاز")

        when {
            state.isLoading -> MutedNote("جارٍ تحميل بياناتك الشخصية…")
            state.hasError || records == null -> {
                MutedNote("تعذّر فك تشفير بيانات المتابعة. لم نحذف السجل أو نعيد تهيئته؛ لا تحذف بيانات التطبيق قبل استعادة الوصول إلى مفتاح الجهاز.")
            }
            else -> {
                DarkCard {
                    Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionTitle("متابعة الدورة")
                        if (records.isPeriodActive) {
                            val activePeriod = records.periods.last()
                            AccentLabel("تسجيل نشط")
                            Text(
                                "الدورة جارية منذ ${(today - activePeriod.startEpochDay + 1).coerceAtLeast(1)} يوم",
                                color = BrandPalette.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                            MutedNote("تذكيرات الصلاة متوقفة حالياً، بينما تبقى تذكيرات الأذكار متاحة.")
                            GradientActionButton(
                                "تسجيل انتهاء الدورة",
                                onClick = { scope.launch { runCatching { repository.endPeriod() }.onFailure { storageError = true } } }
                            )
                        } else {
                            val lastPeriod = records.periods.lastOrNull()
                            if (lastPeriod != null) {
                                val nextStart = lastPeriod.startEpochDay + records.averageCycleLength()
                                Text("آخر بداية مسجلة: ${formatDay(lastPeriod.startEpochDay)}", color = BrandPalette.White)
                                Text(
                                    "التوقع التقريبي للدورة القادمة: ${formatDay(nextStart)}",
                                    color = BrandPalette.GradientEnd,
                                    fontWeight = FontWeight.SemiBold
                                )
                                MutedNote("التوقع مبني على متوسط السجلات السابقة، وليس تشخيصاً أو نتيجة طبية مؤكدة.")
                            } else {
                                Text("سجّلي أول دورة لبدء إنشاء سجل شخصي.", color = BrandPalette.White)
                            }
                            GradientActionButton(
                                "تسجيل بداية الدورة",
                                onClick = { scope.launch { runCatching { repository.startPeriod() }.onFailure { storageError = true } } }
                            )
                        }
                    }
                }

                DarkCard {
                    Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionTitle("قضاء الصيام")
                        AnimatedContent(records.qadaDays, label = "qada") { days ->
                            Text("$days يوم", color = BrandPalette.GradientEnd, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { scope.launch { runCatching { repository.adjustQada(-1) }.onFailure { storageError = true } } },
                                enabled = records.qadaDays > 0
                            ) { Text("− يوم") }
                            OutlinedButton(
                                onClick = { scope.launch { runCatching { repository.adjustQada(1) }.onFailure { storageError = true } } }
                            ) { Text("+ يوم") }
                        }
                        records.lastCompletedPeriodLength()?.let { length ->
                            TextButton(
                                onClick = { scope.launch { runCatching { repository.addQada(length) }.onFailure { storageError = true } } }
                            ) { Text("إضافة مدة آخر دورة ($length أيام)", color = BrandPalette.GradientEnd) }
                            MutedNote("أضيفي هذه المدة فقط عندما تكون أياماً واجبة القضاء.")
                        }
                    }
                }
            }
        }
        if (storageError) MutedNote("تعذّر حفظ التعديل. لم تُستبدل بياناتك القديمة.")
        MutedNote("يُشفّر سجل الدورة وأيام قضاء الصيام باستخدام AES-256-GCM ومفتاح محفوظ في Android Keystore. لا تُرسل هذه البيانات إلى خادم.")
        MutedNote("هذا القسم للتسجيل والمتابعة فقط. التوقعات لا تحدد أحكاماً شرعية ولا تستبدل استشارة مختصة.")
    }
}
