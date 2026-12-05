package com.alfredang.mindfulnesspractice

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val WHATSAPP_NUMBER = "6588666375"   // +65 8866 6375, Tertiary Infotech
private const val WEBSITE = "https://www.tertiaryinfotech.com"
private const val PRIVACY = "https://www.tertiaryinfotech.com/privacy"
private const val TERMS = "https://www.tertiaryinfotech.com/terms"

/** Feedback tab — Title + Message that opens WhatsApp (or wa.me in the browser) pre-filled. */
@Composable
fun FeedbackScreen() {
    val context = LocalContext.current
    var title by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    val canSend = title.isNotBlank() || message.isNotBlank()

    Page("Feedback") {
        Text("Tell us what you love or what we can improve — your note opens in WhatsApp ready to send.",
            color = Theme.mutedInk, fontSize = 15.sp)
        Label("Title")
        Field(title, { title = it }, "A short subject", singleLine = true)
        Label("Message")
        Field(message, { message = it }, "Share your thoughts…", minHeight = 160)
        Row(
            Modifier.fillMaxWidth().padding(top = 6.dp).alpha(if (canSend) 1f else 0.5f).clip(CircleShape)
                .background(Theme.accent).clickable(enabled = canSend) {
                    val body = buildString {
                        if (title.isNotBlank()) append("*${title.trim()}*\n")
                        append(message.trim())
                    }
                    val url = "https://wa.me/$WHATSAPP_NUMBER?text=" + Uri.encode(body)
                    error = runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }.isFailure
                }.padding(vertical = 15.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.AutoMirrored.Filled.Send, null, tint = Theme.auraBottom)
            Text("Send via WhatsApp", color = Theme.auraBottom, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        }
        if (error) Text("Couldn’t open WhatsApp on this phone.", color = Theme.mutedInk, fontSize = 13.sp)
    }
}

/** About tab — app summary, developer, website, privacy & terms, version. */
@Composable
fun AboutScreen() {
    val context = LocalContext.current
    val version = remember {
        runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            "${info.versionName} (${androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(info)})"
        }.getOrDefault("")
    }
    val open = { url: String -> runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }; Unit }

    Page("About") {
        Card {
            Text("Mindfulness Practice", color = Theme.ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("A quiet space for guided breath meditation. Press Start, follow the soothing voice and the " +
                "gently moving backgrounds, and let each session bring you back to calm — choose a session, a " +
                "voice, a calming animated background and soft background music: our own soundtracks or your own songs.",
                color = Theme.mutedInk, fontSize = 15.sp, modifier = Modifier.padding(top = 10.dp))
        }
        Label("Developer")
        Card(padded = false) {
            LinkRow(Icons.Filled.Business, "Tertiary Infotech Academy Pte Ltd", isLink = false) {}
            HorizontalDivider(color = Theme.hairline)
            LinkRow(Icons.Filled.Language, "tertiaryinfotech.com") { open(WEBSITE) }
            HorizontalDivider(color = Theme.hairline)
            LinkRow(Icons.Filled.Lock, "Privacy Policy") { open(PRIVACY) }
            HorizontalDivider(color = Theme.hairline)
            LinkRow(Icons.Filled.Description, "Terms of Use") { open(TERMS) }
        }
        Label("About")
        Card {
            Text("Narration is pre-recorded with neural text-to-speech and warmed for calm. No login, no accounts, " +
                "no data collection — everything plays locally on your phone.", color = Theme.mutedInk, fontSize = 15.sp)
        }
        Card {
            Row {
                Text("Version", color = Theme.ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
                Text(version, color = Theme.mutedInk, fontSize = 16.sp)
            }
        }
    }
}

@Composable
private fun Page(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Theme.background).verticalScroll(rememberScrollState())
            .statusBarsPadding().padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(title, color = Theme.ink, fontSize = 34.sp, fontWeight = FontWeight.Bold)
        content()
    }
}

@Composable
private fun Label(text: String) =
    Text(text.uppercase(), color = Theme.mutedInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 4.dp))

@Composable
private fun Card(padded: Boolean = true, content: @Composable ColumnScope.() -> Unit) =
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Theme.card)
            .border(1.dp, Theme.hairline, RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = if (padded) 16.dp else 0.dp),
        content = content,
    )

@Composable
private fun LinkRow(icon: ImageVector, text: String, isLink: Boolean = true, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(enabled = isLink, onClick = onClick).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, null, tint = Theme.accent, modifier = Modifier.width(26.dp))
        Text(text, color = if (isLink) Theme.accent else Theme.ink, fontSize = 16.sp)
    }
}

@Composable
private fun Field(value: String, onChange: (String) -> Unit, placeholder: String,
                  singleLine: Boolean = false, minHeight: Int = 0) =
    OutlinedTextField(
        value, onChange, placeholder = { Text(placeholder, color = Theme.mutedInk) }, singleLine = singleLine,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Theme.ink, unfocusedTextColor = Theme.ink, cursorColor = Theme.accent,
            focusedBorderColor = Theme.accent, unfocusedBorderColor = Theme.hairline,
            focusedContainerColor = Theme.card, unfocusedContainerColor = Theme.card),
        modifier = Modifier.fillMaxWidth().heightIn(min = minHeight.dp),
    )
