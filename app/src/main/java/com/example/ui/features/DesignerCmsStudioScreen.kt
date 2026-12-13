package com.example.ui.features

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainViewModel
import com.example.model.RoleProfile
import com.example.ui.components.*
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.LocalSaraswatiColors
import com.example.utils.FestivalThemeEngine

@Composable
fun DesignerCmsStudioScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current

    val cmsOverrides by viewModel.cmsOverrides.collectAsStateWithLifecycle()
    val activeFestival by viewModel.activeFestival.collectAsStateWithLifecycle()

    val currentFestMode = cmsOverrides["site.festival_theme"] ?: "auto"
    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                val mime = context.contentResolver.getType(uri) ?: "image/png"
                if (bytes != null) {
                    viewModel.uploadCmsCrestLogo("crest_${System.currentTimeMillis()}.png", bytes, mime)
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        SectionHeader("Designer CMS & Festival Studio", "Live site_cms_overrides synced to Website & Android App")
                    }
                    OutlinedButton(onClick = { viewModel.resetAllCmsOverrides() }, modifier = Modifier.height(48.dp)) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset")
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.enterDesignerPublicStudio(openToolbar = true) },
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoDeep),
                        modifier = Modifier.weight(1f).height(46.dp),
                    ) {
                        Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Public Studio", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { viewModel.exitDesignerPublicStudioToPortal(com.example.model.NavView.PAGES_MANAGER) },
                        modifier = Modifier.weight(1f).height(46.dp),
                    ) {
                        Icon(Icons.Default.Web, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pages Manager", maxLines = 1)
                    }
                }
            }
        }

        // Crest Logo Studio
        item {
            Surface(shape = MaterialTheme.shapes.large, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFFFDF9))
                            .border(1.5.dp, ext.saffron.copy(alpha = 0.6f), CircleShape)
                            .padding(5.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        SaraswatiCrestImage(
                            contentDescription = "Current Crest Logo",
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Official School Crest Emblem", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            cmsOverrides["site.crest_logo"]?.take(48) ?: "Using bundled high-res emblem",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText,
                        )
                        Button(
                            onClick = { logoPicker.launch("image/*") },
                            colors = ButtonDefaults.buttonColors(containerColor = IndigoDeep),
                            modifier = Modifier.height(48.dp).testTag("cms_upload_logo_button"),
                        ) {
                            Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Upload New Crest")
                        }
                    }
                }
            }
        }

        // Active Festival Preview + Selector
        item {
            Surface(shape = MaterialTheme.shapes.large, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Indian Festival Theme Engine (2026–2075)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    activeFestival?.let { af ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .background(Brush.horizontalGradient(listOf(Color(af.festival.accentStartHex), Color(af.festival.accentEndHex))))
                                .padding(12.dp),
                        ) {
                            Column {
                                Text("${af.festival.badgeEmoji} ${af.festival.hindiTitle} (${af.source})", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text(af.festival.greeting, color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    } ?: Text("Standard Clean Campus Theme Active", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)

                    FestivalThemeEngine.DESIGNER_FESTIVAL_OPTIONS.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { (id, label, emoji) ->
                                FilterChip(
                                    selected = currentFestMode == id,
                                    onClick = { viewModel.setFestivalThemeMode(id) },
                                    label = { Text("$emoji $label", maxLines = 1) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        item { SectionHeader("Live Website Copy Overrides", "Tap Save on any field to update public landing page immediately") }

        items(FestivalThemeEngine.CMS_EDITABLE_TEXT_FIELDS, key = { it.first }) { (key, label, defaultVal) ->
            var draft by remember(cmsOverrides[key]) { mutableStateOf(cmsOverrides[key] ?: defaultVal) }
            Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = if (key == "hero.subtext") 2 else 1,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Button(
                            onClick = { viewModel.saveCmsOverride(key, draft, "text") },
                            colors = ButtonDefaults.buttonColors(containerColor = IndigoDeep),
                            modifier = Modifier.height(44.dp),
                        ) { Text("Save Live") }
                    }
                }
            }
        }
    }
}
