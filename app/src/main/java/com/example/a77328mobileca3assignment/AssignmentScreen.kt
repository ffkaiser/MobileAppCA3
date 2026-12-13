package com.example.a77328mobileca3assignment

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.MetadataChanges
import java.math.RoundingMode
import java.util.Locale

@Composable
internal fun AssignmentScreen(
    store: AssignmentStore?,
    auth: FirebaseAuth?,
    reading: AccelerationReading
) {
    var attempt by remember { mutableStateOf(0) }
    var connected by remember { mutableStateOf(false) }
    var customersReady by remember { mutableStateOf(false) }
    var connectionError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(store, auth, attempt) {
        if (store == null || auth == null) return@LaunchedEffect
        connectionError = null
        if (auth.currentUser != null) {
            connected = true
        } else {
            auth.signInAnonymously()
                .addOnSuccessListener { connected = true }
                .addOnFailureListener { connectionError = "Firebase sign-in failed: ${it.localizedMessage}" }
        }
    }

    LaunchedEffect(store, connected, attempt) {
        if (store == null || !connected) return@LaunchedEffect
        store.seedCustomers()
            .addOnSuccessListener { customersReady = true }
            .addOnFailureListener { connectionError = "Could not initialize Customers: ${it.localizedMessage}" }
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).imePadding()
                .verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Mobile Apps Assignment 3", style = MaterialTheme.typography.headlineSmall)
            when {
                store == null -> Text("Add app/google-services.json to connect to Firebase.")
                connectionError != null -> {
                    Text(requireNotNull(connectionError), color = MaterialTheme.colorScheme.error)
                    Button(onClick = { attempt++ }) { Text("Retry connection") }
                }
                !customersReady -> Text("Preparing the customer collection…")
            }
            CustomerForm(store.takeIf { customersReady })
            HorizontalDivider()
            SensorCapture(store.takeIf { connected }, reading)
        }
    }
}

@Composable
private fun CustomerForm(store: AssignmentStore?) {
    var name by rememberSaveable { mutableStateOf("") }
    var location by rememberSaveable { mutableStateOf("") }
    var balanceInput by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var saveMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var totalMessage by rememberSaveable { mutableStateOf<String?>(null) }
    val balance = parseBalance(balanceInput)

    Text("Customers", style = MaterialTheme.typography.titleLarge)
    CustomerField("Name", name, { name = it }, !busy, submitted && name.isBlank(), "Enter a name.")
    CustomerField(
        "Location", location, { location = it }, !busy,
        submitted && location.isBlank(), "Enter a location."
    )
    CustomerField(
        "Balance", balanceInput, { balanceInput = it }, !busy, submitted && balance == null,
        "Enter a finite number greater than zero.", KeyboardType.Decimal
    )
    Button(enabled = store != null && !busy, onClick = {
        submitted = true
        saveMessage = null
        if (store != null && name.isNotBlank() && location.isNotBlank() && balance != null) {
            busy = true
            store.addCustomer(name.trim(), location.trim(), balance)
                .addOnSuccessListener { id ->
                    name = ""
                    location = ""
                    balanceInput = ""
                    submitted = false
                    saveMessage = "Customer saved (ID $id)."
                    totalMessage = null
                }
                .addOnFailureListener { saveMessage = "Customer save failed: ${it.localizedMessage}" }
                .addOnCompleteListener { busy = false }
        }
    }) { Text("Save customer") }
    saveMessage?.let { Text(it) }

    Button(enabled = store != null && !busy, onClick = {
        if (store != null) {
            busy = true
            totalMessage = "Calculating total…"
            store.totalBalance()
                .addOnSuccessListener {
                    totalMessage = "Total balance: ${it.setScale(2, RoundingMode.HALF_UP).toPlainString()}"
                }
                .addOnFailureListener { totalMessage = "Could not calculate total: ${it.localizedMessage}" }
                .addOnCompleteListener { busy = false }
        }
    }) { Text("Calculate total balance") }
    totalMessage?.let { Text(it) }
}

@Composable
private fun CustomerField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    enabled: Boolean,
    invalid: Boolean,
    error: String,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        modifier = Modifier.fillMaxWidth(),
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        enabled = enabled,
        isError = invalid,
        supportingText = if (invalid) ({ Text(error) }) else null,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = true
    )
}

@Composable
private fun SensorCapture(store: AssignmentStore?, reading: AccelerationReading) {
    var samples by remember(store) { mutableStateOf<List<Double>?>(null) }
    var readError by remember(store) { mutableStateOf<String?>(null) }
    var captureMessage by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var listenAttempt by remember { mutableStateOf(0) }

    DisposableEffect(store, listenAttempt) {
        val listener = store?.samples?.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            if (error != null) {
                readError = "Could not read samples: ${error.localizedMessage}"
            } else if (snapshot != null && !snapshot.metadata.isFromCache && !snapshot.metadata.hasPendingWrites()) {
                readError = null
                samples = snapshot.documents.mapNotNull { it.getDouble("value")?.takeIf(Double::isFinite) }
            }
        }
        onDispose { listener?.remove() }
    }

    Text("Accelerometer", style = MaterialTheme.typography.titleLarge)
    val current = reading.value
    Text(
        when {
            !reading.available -> "Accelerometer unavailable on this device."
            current == null -> "Waiting for an acceleration reading…"
            else -> "Current acceleration: ${formatAcceleration(current)}"
        }
    )
    Button(enabled = store != null && current != null && !saving, onClick = {
        if (store != null && current != null) {
            saving = true
            captureMessage = "Saving sample…"
            store.capture(current)
                .addOnSuccessListener { captureMessage = "Captured: ${formatAcceleration(current)}" }
                .addOnFailureListener { captureMessage = "Sample save failed: ${it.localizedMessage}" }
                .addOnCompleteListener { saving = false }
        }
    }) { Text("Capture reading") }
    captureMessage?.let { Text(it) }
    val saved = samples
    val error = readError
    when {
        error != null -> {
            Text(error, color = MaterialTheme.colorScheme.error)
            Button(onClick = { readError = null; listenAttempt++ }) { Text("Retry sample query") }
        }
        store == null -> Text("Connect to Firebase to load samples.")
        saved == null -> Text("Loading saved samples…")
        saved.isEmpty() -> Text("No samples captured yet.")
        else -> Text("Average: ${formatAcceleration(saved.average())} (${saved.size} samples)")
    }
}

private fun formatAcceleration(value: Double): String = String.format(Locale.ROOT, "%.2f m/s²", value)
