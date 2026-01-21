package com.fitbuddy.wearos.presentation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.health.services.client.HealthServices
import androidx.health.services.client.MeasureCallback
import androidx.health.services.client.data.Availability
import androidx.health.services.client.data.DataPointContainer
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.DeltaDataType
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.Text
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable

private const val TAG = "MainActivity"
private const val HEART_RATE_PATH = "/heart_rate"
private const val HEART_RATE_KEY = "heart_rate"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            HeartRateScreen()
        }
    }
}

@Composable
fun HeartRateScreen() {
    val context = LocalContext.current
    var heartRate by remember { mutableStateOf(0) }
    var permissionGranted by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            Log.d(TAG, "Permission granted: $isGranted")
            permissionGranted = isGranted
        }
    )

    LaunchedEffect(Unit) {
        val permissionStatus = ContextCompat.checkSelfPermission(context, Manifest.permission.BODY_SENSORS) == PackageManager.PERMISSION_GRANTED
        permissionGranted = permissionStatus
        Log.d(TAG, "Initial permission status: $permissionStatus")
    }

    if (permissionGranted) {
        HeartRateMonitor(onHeartRateUpdate = { hr ->
            heartRate = hr
        })
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = "Heart Rate:")
            Text(text = "$heartRate")
        }
    } else {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Permission required to read heart rate")
            Button(onClick = { 
                Log.d(TAG, "Requesting permission...")
                permissionLauncher.launch(Manifest.permission.BODY_SENSORS) 
            }) {
                Text("Grant Permission")
            }
        }
    }
}

@Composable
fun HeartRateMonitor(onHeartRateUpdate: (Int) -> Unit) {
    val context = LocalContext.current
    val measureClient = remember { HealthServices.getClient(context).measureClient }
    val dataClient = remember { Wearable.getDataClient(context) }

    val callback = remember { 
        object : MeasureCallback {
            override fun onAvailabilityChanged(dataType: DeltaDataType<*, *>, availability: Availability) {
                Log.d(TAG, "Sensor availability changed: $availability")
            }

            override fun onDataReceived(data: DataPointContainer) {
                data.getData(DataType.HEART_RATE_BPM).lastOrNull()?.let { 
                    val hr = it.value.toInt()
                    Log.d(TAG, "Heart rate received: $hr")
                    onHeartRateUpdate(hr)

                    val putDataMapReq = PutDataMapRequest.create(HEART_RATE_PATH)
                    putDataMapReq.dataMap.putInt(HEART_RATE_KEY, hr)
                    val putDataReq = putDataMapReq.asPutDataRequest().setUrgent()
                    dataClient.putDataItem(putDataReq).addOnSuccessListener { Log.d(TAG, "Heart rate data sent to phone.") }
                }
            }
        }
    }


}
