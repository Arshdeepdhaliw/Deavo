package com.example.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AppLanguage
import com.example.domain.model.DpdpConsentState
import com.example.presentation.components.LanguageTogglePill
import com.example.presentation.components.PrivacyPolicyDialog
import com.example.presentation.strings.AppStrings

@Composable
fun DpdpConsentScreen(
    language: AppLanguage,
    strings: AppStrings,
    consentState: DpdpConsentState,
    onToggleLanguage: () -> Unit,
    onUpdateConsent: (Boolean, Boolean, Boolean) -> Unit,
    onAcceptAndContinue: () -> Unit
) {
    var showPolicyDialog by remember { mutableStateOf(false) }

    if (showPolicyDialog) {
        PrivacyPolicyDialog(
            strings = strings,
            onDismiss = { showPolicyDialog = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "DPDP Act India",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }

                    LanguageTogglePill(
                        currentLanguage = language,
                        onToggle = onToggleLanguage
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Image(
                    painter = painterResource(id = R.drawable.img_escrow_trust),
                    contentDescription = strings.dpdpHeaderTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(MaterialTheme.shapes.large)
                )

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = strings.dpdpHeaderTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = strings.dpdpHeaderSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(18.dp))

                ConsentItemCard(
                    title = strings.dpdpConsent1Title,
                    body = strings.dpdpConsent1Body,
                    checked = consentState.profileAndPhoneAccepted,
                    testTag = "dpdp_checkbox_profile",
                    onCheckedChange = { checked ->
                        onUpdateConsent(
                            checked,
                            consentState.locationAccepted,
                            consentState.verificationDisclosureAccepted
                        )
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                ConsentItemCard(
                    title = strings.dpdpConsent2Title,
                    body = strings.dpdpConsent2Body,
                    checked = consentState.locationAccepted,
                    testTag = "dpdp_checkbox_location",
                    onCheckedChange = { checked ->
                        onUpdateConsent(
                            consentState.profileAndPhoneAccepted,
                            checked,
                            consentState.verificationDisclosureAccepted
                        )
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                ConsentItemCard(
                    title = strings.dpdpConsent3Title,
                    body = strings.dpdpConsent3Body,
                    checked = consentState.verificationDisclosureAccepted,
                    testTag = "dpdp_checkbox_kyc",
                    onCheckedChange = { checked ->
                        onUpdateConsent(
                            consentState.profileAndPhoneAccepted,
                            consentState.locationAccepted,
                            checked
                        )
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { showPolicyDialog = true },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("read_privacy_policy_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Policy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.readPrivacyPolicy)
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onAcceptAndContinue,
                    enabled = consentState.allRequiredAccepted,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("dpdp_accept_button")
                ) {
                    Text(
                        text = strings.acceptAndContinue,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun ConsentItemCard(
    title: String,
    body: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        onClick = { onCheckedChange(!checked) },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (checked) 1.5.dp else 1.dp,
            color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
