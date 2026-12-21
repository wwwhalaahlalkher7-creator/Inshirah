package com.inshirah.app.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Icons missing from material-icons-core, drawn locally to avoid the large extended set. */
object BrandIcons {
    val QiblaArrow: ImageVector by lazy {
        ImageVector.Builder("QiblaArrow", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f)
                lineTo(4.5f, 20.3f)
                lineTo(5.2f, 21f)
                lineTo(12f, 18f)
                lineTo(18.8f, 21f)
                lineTo(19.5f, 20.3f)
                close()
            }
        }.build()
    }
}
