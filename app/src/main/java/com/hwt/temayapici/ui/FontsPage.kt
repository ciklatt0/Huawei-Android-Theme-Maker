package com.hwt.temayapici.ui

import android.net.Uri
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hwt.temayapici.editor.EditorState
import com.hwt.temayapici.model.ThemeBrand
import com.hwt.temayapici.ui.common.FileChoice

@Composable
fun FontsPage(
    state: EditorState,
    brand: ThemeBrand,
    message: String?,
    chooseRegular: () -> Unit,
    chooseBold: () -> Unit,
) {
    if (brand == ThemeBrand.HUAWEI) {
        Text("Seçtiğiniz yerel TTF veya OTF fontlar HWT içindeki EMUI 10/11 uyumlu Roboto ve DroidSans girişlerine yazılır.")
        Spacer(Modifier.height(12.dp))
        FileChoice("Normal font", state.regularFont, chooseRegular) { state.regularFont = null }
        Spacer(Modifier.height(8.dp))
        FileChoice("Kalın font", state.boldFont, chooseBold) { state.boldFont = null }
        Spacer(Modifier.height(12.dp))
        Text("Tek font seçmeniz yeterlidir; seçilmemiş ağırlık aynı fontla doldurulur.")
    } else {
        Text("Seçtiğiniz TTF veya OTF font, MTZ içindeki fonts/Roboto-Regular girişlerine yazılır; MIUI buradan okur.")
        Spacer(Modifier.height(12.dp))
        FileChoice("Yazı tipi", state.regularFont, chooseRegular) { state.regularFont = null }
        Spacer(Modifier.height(12.dp))
        Text("Tek seçim yeterlidir; kalın ağırlık da aynı fontla doldurulur.")
    }
    message?.let {
        Spacer(Modifier.height(8.dp))
        Text(it, color = MaterialTheme.colorScheme.error)
    }
}

