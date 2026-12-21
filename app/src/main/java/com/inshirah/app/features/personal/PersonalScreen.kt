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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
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
import com.inshirah.app.data.preferences.Prefs
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun formatDay(epochDay: Long): String = LocalDate.ofEpochDay(epochDay)
    .format(DateTimeFormatter.ofPattern("d MMMM", Locale("ar")))

@Composable
fun PersonalScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    var refresh by remember { mutableIntStateOf(0) }
    val today = LocalDate.now().toEpochDay()
    val active = remember(refresh) { prefs.periodActive }
    val lastPeriod = remember(refresh) { prefs.periods.lastOrNull() }
    val qadaDays = remember(refresh) { prefs.qadaDays }

    ScreenPage(modifier.verticalScroll(rememberScrollState())) {
        ScreenHeading("مساحتك الشخصية", "متابعة خاصة تبقى بياناتها على هذا الجهاز")
        DarkCard {
            Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle("متابعة الدورة")
                if (active && lastPeriod != null) {
                    AccentLabel("تسجيل نشط")
                    Text("الدورة جارية منذ ${(today - lastPeriod.start + 1).coerceAtLeast(1)} يوم", color = BrandPalette.White,
                        fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    MutedNote("تذكيرات الصلاة متوقفة حالياً، بينما تبقى تذكيرات الأذكار متاحة.")
                    GradientActionButton("تسجيل انتهاء الدورة", onClick = { prefs.endPeriod(); refresh++ })
                } else {
                    if (lastPeriod != null) {
                        val nextStart = lastPeriod.start + prefs.avgCycle()
                        Text("آخر بداية مسجلة: ${formatDay(lastPeriod.start)}", color = BrandPalette.White)
                        Text("التوقع التقريبي للدورة القادمة: ${formatDay(nextStart)}", color = BrandPalette.GradientEnd,
                            fontWeight = FontWeight.SemiBold)
                        MutedNote("التوقع مبني على متوسط السجلات السابقة، وليس تشخيصاً أو نتيجة طبية مؤكدة.")
                    } else {
                        Text("سجّلي أول دورة لبدء إنشاء سجل شخصي.", color = BrandPalette.White)
                    }
                    GradientActionButton("تسجيل بداية الدورة", onClick = { prefs.startPeriod(); refresh++ })
                }
            }
        }

        DarkCard {
            Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitle("قضاء الصيام")
                AnimatedContent(qadaDays, label = "qada") { days ->
                    Text("$days يوم", color = BrandPalette.GradientEnd, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { prefs.qadaDays = qadaDays - 1; refresh++ }, enabled = qadaDays > 0) {
                        Text("− يوم")
                    }
                    OutlinedButton(onClick = { prefs.qadaDays = qadaDays + 1; refresh++ }) {
                        Text("+ يوم")
                    }
                }
                prefs.lastLength()?.let { length ->
                    TextButton(onClick = { prefs.qadaDays = qadaDays + length; refresh++ }) {
                        Text("إضافة مدة آخر دورة ($length أيام)", color = BrandPalette.GradientEnd)
                    }
                    MutedNote("أضيفي هذه المدة فقط عندما تكون أياماً واجبة القضاء.")
                }
            }
        }
        MutedNote("هذا القسم للتسجيل والمتابعة فقط. التوقعات لا تحدد أحكاماً شرعية ولا تستبدل استشارة مختصة.")
        MutedNote("حماية البيانات بالتشفير والقفل وترحيل التخزين ستأتي في إصدار لاحق؛ لا تشاركي الجهاز قبل اكتمال تلك المرحلة.")
    }
}
