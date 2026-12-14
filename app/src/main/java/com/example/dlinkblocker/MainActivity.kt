package com.example.dlinkblocker

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private fun wifiNetwork() = (getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager)
        .allNetworks.firstOrNull {
            (getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager)
                .getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                val scope = rememberCoroutineScope()
                var ip by remember { mutableStateOf("192.168.1.1") }
                var user by remember { mutableStateOf("admin") }
                var pass by remember { mutableStateOf("") }
                var name by remember { mutableStateOf("") }
                var mac by remember { mutableStateOf("") }
                var start by remember { mutableStateOf("22:00") }
                var end by remember { mutableStateOf("06:00") }
                var status by remember { mutableStateOf("") }
                var busy by remember { mutableStateOf(false) }

                Column(
                    Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("مسدودسازی مک آدرس - D-Link 2750U", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(ip, { ip = it }, label = { Text("آی‌پی مودم") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(user, { user = it }, label = { Text("نام کاربری") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        pass, { pass = it }, label = { Text("رمز مودم") },
                        visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth()
                    )
                    HorizontalDivider()
                    OutlinedTextField(name, { name = it }, label = { Text("نام قانون (انگلیسی)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(mac, { mac = it }, label = { Text("MAC  (AA:BB:CC:DD:EE:FF)") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(start, { start = it }, label = { Text("از ساعت") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(end, { end = it }, label = { Text("تا ساعت") }, modifier = Modifier.weight(1f))
                    }
                    Button(
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            busy = true; status = "در حال ارسال..."
                            scope.launch {
                                status = withContext(Dispatchers.IO) {
                                    try {
                                        ModemClient(ip.trim(), user.trim(), pass, wifiNetwork())
                                            .blockMac(name.ifBlank { "rule" }, mac.trim(), start.trim(), end.trim())
                                        "قانون ارسال شد. در پنل مودم (Parental Control) بررسی کنید."
                                    } catch (e: Exception) {
                                        "خطا: ${e.message}"
                                    }
                                }
                                busy = false
                            }
                        }
                    ) { Text("بلاک کن") }
                    Text(status)
                }
            }
        }
    }
}
