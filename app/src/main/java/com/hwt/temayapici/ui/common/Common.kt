package com.hwt.temayapici.ui.common

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun WizardNavigationBar(
    currentStep: Int,
    totalSteps: Int,
    nextEnabled: Boolean,
    onPrevious: (() -> Unit)?,
    onNext: (() -> Unit)?,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(
            text = "${currentStep + 1} / $totalSteps",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onPrevious != null) {
                OutlinedButton(onClick = onPrevious) {
                    Text("Geri")
                }
            }
            Spacer(Modifier.weight(1f))
            if (onNext != null) {
                Button(onClick = onNext, enabled = nextEnabled) {
                    Text("Sonraki")
                }
            }
        }
    }
}

@Composable
fun FileChoice(label: String, value: Uri?, choose: () -> Unit, clear: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = choose,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(label)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(if (value == null) "Seçilmedi" else "Seçildi", modifier = Modifier.weight(1f))
            if (value != null) {
                TextButton(onClick = clear) {
                    Text("Kaldır")
                }
            }
        }
    }
}

@Composable
fun LoadingPane(message: String) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        CircularProgressIndicator()
        Spacer(Modifier.height(12.dp))
        Text(message)
    }
}


