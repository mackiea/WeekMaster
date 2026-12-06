package com.mackiea.weekmaster

import android.content.res.Resources
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

class AboutScreen(val resources: Resources) {
    @Composable
    fun ShowAboutScreen(closeDialog: () -> Unit) {
        AlertDialog(
            title = { Text(text = "About") },

            onDismissRequest = {
                closeDialog()
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        closeDialog()
                    }
                ) { Text("OK") }
            },
            dismissButton = {
            },
            text = {
                Column(modifier = Modifier
                    .padding(16.dp)
                    .fillMaxSize()) {
                    ShowItem(R.string.versionKey, R.string.versionValue)
                    ShowItems(R.string.testersKey, R.array.testersValues)
                }
            }
        )
    }

    @Composable
    fun ShowItem(keyId: Int, valueId: Int) {
        Row {
            Text(text = resources.getString(keyId), fontWeight = FontWeight.Bold)
        }
        Row {
            Text(text = resources.getString(valueId))
        }
        Row {
            Text(text = "")
        }
    }

    @Composable
    fun ShowItems(keyId: Int, valueId: Int) {
        Row() {
            Text(text = resources.getString(keyId), fontWeight = FontWeight.Bold)
        }
        resources.getStringArray(valueId).forEach {
            Row {
                Text(text=it)
            }
        }
    }
}