package com.example.presentation.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PinDrop
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.model.AppLanguage
import com.example.domain.model.ServiceCategory

private data class MapPinPreset(
    val label: String,
    val lat: Double,
    val lng: Double
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostJobScreen(
    language: AppLanguage,
    categories: List<ServiceCategory>,
    initialCategoryId: String?,
    defaultCity: String,
    onBack: () -> Unit,
    onSubmitJob: (
        category: ServiceCategory,
        title: String,
        description: String,
        photoUris: List<String>,
        addressText: String,
        lat: Double,
        lng: Double,
        preferredTimeSlot: String
    ) -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedCatId by rememberSaveable {
        mutableStateOf(initialCategoryId ?: categories.firstOrNull()?.id.orEmpty())
    }
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var addressText by rememberSaveable { mutableStateOf(if (defaultCity.isNotBlank()) "Main Road, $defaultCity" else "") }
    var pinLat by rememberSaveable { mutableDoubleStateOf(12.9716) }
    var pinLng by rememberSaveable { mutableDoubleStateOf(77.5946) }
    var selectedSlot by rememberSaveable { mutableStateOf("Today, 4:00 PM – 6:00 PM") }
    var photoUris by rememberSaveable { mutableStateOf(listOf<String>()) }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    val pinPresets = listOf(
        MapPinPreset("Indiranagar, Bengaluru", 12.9784, 77.6408),
        MapPinPreset("Connaught Place, Delhi", 28.6315, 77.2167),
        MapPinPreset("Bandra West, Mumbai", 19.0596, 72.8295),
        MapPinPreset("Kothrud, Pune", 18.5074, 73.8077)
    )

    val timeSlots = listOf(
        "Immediate (Within 2 hrs)",
        "Today, 4:00 PM – 6:00 PM",
        "Tomorrow, 9:00 AM – 11:00 AM",
        "Tomorrow, 2:00 PM – 5:00 PM"
    )

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 3)
    ) { uris ->
        if (uris.isNotEmpty()) {
            photoUris = (photoUris + uris.map { it.toString() }).distinct().take(3)
        }
    }

    val isHi = language == AppLanguage.HI

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("post_job_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isHi) "समस्या पोस्ट करें" else "Post a Service Request",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = if (isHi) "श्रेणी चुनें" else "Service Category",
                    style = MaterialTheme.typography.titleSmall
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCatId == cat.id,
                            onClick = { selectedCatId = cat.id },
                            label = { Text(cat.localizedName(language)) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorText = null },
                    label = { Text(if (isHi) "समस्या का शीर्षक" else "Problem Title") },
                    placeholder = { Text("e.g., Split AC not cooling") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("job_title_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it; errorText = null },
                    label = { Text(if (isHi) "विस्तार से बताएं" else "Describe the issue") },
                    placeholder = { Text("Model, symptoms, floor/parking info...") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("job_description_input")
                )

                // Zero-permission Android Photo Picker (max 3 photos)
                Text(
                    text = if (isHi) "फ़ोटो जोड़ें (${photoUris.size}/3)" else "Problem Photos (${photoUris.size}/3)",
                    style = MaterialTheme.typography.titleSmall
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = photoUris.size < 3,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pick_job_photos_button")
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isHi) "गैलरी से चुनें" else "Add Photos")
                    }

                    photoUris.forEach { uri ->
                        Box(modifier = Modifier.size(64.dp)) {
                            AsyncImage(
                                model = uri,
                                contentDescription = "Selected problem photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Surface(
                                onClick = { photoUris = photoUris - uri },
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(22.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Remove photo",
                                    modifier = Modifier.padding(3.dp)
                                )
                            }
                        }
                    }
                }

                // Map Pin Address Card
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.PinDrop, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isHi) "लोकेशन पिन (${"%.4f".format(pinLat)}, ${"%.4f".format(pinLng)})" else "Map Address Pin (${"%.4f".format(pinLat)}, ${"%.4f".format(pinLng)})",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        OutlinedTextField(
                            value = addressText,
                            onValueChange = { addressText = it; errorText = null },
                            label = { Text(if (isHi) "पूरा पता / लैंडमार्क" else "House / Flat & Landmark") },
                            leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("job_address_input")
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pinPresets.forEach { preset ->
                                FilterChip(
                                    selected = addressText == preset.label,
                                    onClick = {
                                        addressText = preset.label
                                        pinLat = preset.lat
                                        pinLng = preset.lng
                                    },
                                    label = { Text(preset.label) }
                                )
                            }
                        }
                    }
                }

                // Preferred Time Slot
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isHi) "पसंदीदा समय" else "Preferred Time Slot",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    timeSlots.forEach { slot ->
                        FilterChip(
                            selected = selectedSlot == slot,
                            onClick = { selectedSlot = slot },
                            label = { Text(slot) }
                        )
                    }
                }

                if (!errorText.isNullOrBlank()) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Button(
                onClick = {
                    val cat = categories.firstOrNull { it.id == selectedCatId } ?: categories.firstOrNull()
                    when {
                        cat == null -> errorText = "Select a service category"
                        title.trim().length < 4 -> errorText = if (isHi) "कम से कम 4 अक्षरों का शीर्षक लिखें" else "Enter a problem title (min 4 chars)"
                        description.trim().length < 10 -> errorText = if (isHi) "समस्या का विवरण कम से कम 10 अक्षरों में लिखें" else "Describe the issue in at least 10 characters"
                        addressText.trim().length < 5 -> errorText = if (isHi) "पूरा पता दर्ज करें" else "Please enter your service address"
                        else -> onSubmitJob(cat, title, description, photoUris, addressText, pinLat, pinLng, selectedSlot)
                    }
                },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("submit_job_button")
            ) {
                Text(if (isHi) "काम पोस्ट करें और ऑफ़र पाएं" else "Post Job & Get Verified Offers")
            }
        }
    }
}
