package com.example.bautagebuch

import com.example.bautagebuch.ui.common.*
import android.Manifest
import android.app.DatePickerDialog
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.os.Build
import androidx.core.app.NotificationCompat
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import java.util.Calendar
import java.text.SimpleDateFormat
import java.util.Locale
import androidx.core.content.FileProvider
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.io.File
import kotlin.math.roundToInt
import kotlin.math.abs
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val currentDensity = LocalDensity.current
            val activity = this@MainActivity
            val gespeicherteSettings = remember { ladeBauPlannerDaten(activity).pdfSettings ?: PdfSettings() }
            var entsperrt by remember { mutableStateOf(!gespeicherteSettings.biometrischeAppSperreAktiv) }
            var authGestartet by remember { mutableStateOf(false) }

            fun starteBiometrie() {
                val manager = BiometricManager.from(activity)
                val erlaubt = BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
                if (manager.canAuthenticate(erlaubt) != BiometricManager.BIOMETRIC_SUCCESS) {
                    Toast.makeText(activity, "Biometrie/Geräte-PIN ist auf diesem Gerät nicht eingerichtet.", Toast.LENGTH_LONG).show()
                    entsperrt = true
                    return
                }
                val executor = ContextCompat.getMainExecutor(activity)
                val prompt = BiometricPrompt(activity, executor, object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        super.onAuthenticationSucceeded(result)
                        entsperrt = true
                    }
                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        super.onAuthenticationError(errorCode, errString)
                        if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON && errorCode != BiometricPrompt.ERROR_USER_CANCELED) {
                            Toast.makeText(activity, errString, Toast.LENGTH_SHORT).show()
                        }
                    }
                })
                val info = BiometricPrompt.PromptInfo.Builder()
                    .setTitle("BauPlanner entsperren")
                    .setSubtitle("Mit Fingerabdruck, Gesichtserkennung oder Geräte-PIN öffnen")
                    .setAllowedAuthenticators(erlaubt)
                    .build()
                prompt.authenticate(info)
            }

            LaunchedEffect(gespeicherteSettings.biometrischeAppSperreAktiv) {
                if (gespeicherteSettings.biometrischeAppSperreAktiv && !authGestartet) {
                    authGestartet = true
                    starteBiometrie()
                }
            }

            CompositionLocalProvider(
                LocalDensity provides Density(currentDensity.density, fontScale = 1f)
            ) {
                MaterialTheme {
                    Surface(modifier = Modifier.fillMaxSize(), color = BauBackground) {
                        if (entsperrt) {
                            BauPlanerApp()
                        } else {
                            Column(Modifier.fillMaxSize().background(BauBackground).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Text("BauPlanner ist geschützt", color = PrimaryOrange, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                                Spacer(Modifier.height(10.dp))
                                Text("Bitte entsperren, um fortzufahren.", color = TextGray, fontSize = 14.sp)
                                Spacer(Modifier.height(18.dp))
                                Button(onClick = { starteBiometrie() }, colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange)) { Text("Entsperren") }
                            }
                        }
                    }
                }
            }
        }
    }


}
