package com.example.satisfaction.ui.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.satisfaction.data.AppReleaseInfo
import com.example.satisfaction.data.UpdateState
import com.example.satisfaction.data.formatBytes
import com.example.satisfaction.ui.SatisfactionUiState
import com.example.satisfaction.ui.theme.ChampagneGold
import com.example.satisfaction.ui.theme.CrimsonPulse
import com.example.satisfaction.ui.theme.EmeraldShield
import com.example.satisfaction.ui.theme.ObsidianElevated
import com.example.satisfaction.ui.theme.ObsidianHairline
import com.example.satisfaction.ui.theme.ObsidianSurface
import com.example.satisfaction.ui.theme.ObsidianVoid
import com.example.satisfaction.ui.theme.PearlText
import com.example.satisfaction.ui.theme.SlateMuted

@Composable
fun VaultScreen(
    uiState: SatisfactionUiState,
    onRefreshVault: () -> Unit,
    onImportZipPackage: () -> Unit,
    onImportFolderToVault: () -> Unit,
    onPickExternalFolder: () -> Unit,
    onUnlinkExternalFolder: () -> Unit,
    onTogglePrivacyShield: () -> Unit,
    onToggleAutoAdvance: () -> Unit,
    onOpenHudCustomizer: () -> Unit,
    onCheckForUpdate: () -> Unit,
    onDownloadUpdate: (AppReleaseInfo) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .navigationBarsPadding()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(CrimsonPulse)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "BÓVEDA SATISFACTION",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.4.sp
                ),
                color = PearlText
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Hero Stats Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF230C15),
                            ObsidianSurface,
                            ObsidianElevated
                        )
                    )
                )
                .border(1.dp, CrimsonPulse.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                .padding(20.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "CONTENIDO INTEGRADO",
                            style = MaterialTheme.typography.labelSmall,
                            color = CrimsonPulse,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${uiState.stats.totalCount} archivos",
                            style = MaterialTheme.typography.headlineSmall,
                            color = PearlText
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianVoid.copy(alpha = 0.65f))
                            .border(1.dp, ObsidianHairline, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = uiState.stats.formattedTotalSize,
                            style = MaterialTheme.typography.titleMedium,
                            color = ChampagneGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatMiniTile("Videos", "${uiState.stats.videoCount}", Modifier.weight(1f))
                    StatMiniTile("Fotos", "${uiState.stats.imageCount}", Modifier.weight(1f))
                    StatMiniTile("Carpetas", "${uiState.virtualFolders.size}", Modifier.weight(1f), ChampagneGold)
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Import Section (ZIP & Folder with deduplication)
        SectionTitle("Importar Contenido (Anti-Duplicados)")
        Spacer(modifier = Modifier.height(8.dp))
        VaultCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(icon = Icons.Rounded.Lock, tint = ChampagneGold)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bóveda Autocontenida",
                        style = MaterialTheme.typography.titleMedium,
                        color = PearlText
                    )
                    Text(
                        text = "Detecta archivos repetidos por nombre y tamaño en .zip y carpetas.",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onImportZipPackage,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPulse),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Importar .zip", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onImportFolderToVault,
                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianElevated),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.FolderCopy, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Carpeta", color = PearlText, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRefreshVault,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = PearlText, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Re-escanear", color = PearlText, fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = onPickExternalFolder,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = PearlText, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Vincular", color = PearlText, fontWeight = FontWeight.SemiBold)
                }
            }

            if (uiState.stats.linkedFolderName != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianElevated)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Carpeta externa vinculada", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        Text(uiState.stats.linkedFolderName, style = MaterialTheme.typography.bodyMedium, color = PearlText)
                    }
                    Text(
                        text = "Desvincular",
                        style = MaterialTheme.typography.labelMedium,
                        color = CrimsonPulse,
                        modifier = Modifier
                            .clickable(onClick = onUnlinkExternalFolder)
                            .padding(8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Modular Shorts UI & Playback
        SectionTitle("Shorts y Personalización")
        Spacer(modifier = Modifier.height(8.dp))
        VaultCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenHudCustomizer)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconBadge(icon = Icons.Rounded.Tune, tint = ChampagneGold)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Interfaz Modular de Shorts", style = MaterialTheme.typography.titleMedium, color = PearlText)
                    Text(
                        text = "Agregar, quitar y reordenar botones · Lado ${uiState.shortsHudConfig.railSide.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMuted
                    )
                }
                Text("Editar", style = MaterialTheme.typography.labelMedium, color = CrimsonPulse, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(14.dp))

            VaultToggleRow(
                icon = Icons.Rounded.SkipNext,
                title = "Auto-avanzar Shorts",
                subtitle = "Pasa automáticamente al siguiente video al finalizar",
                checked = uiState.isAutoAdvance,
                onCheckedChange = { onToggleAutoAdvance() }
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Privacy Shield Section
        SectionTitle("Privacidad y Aislamiento")
        Spacer(modifier = Modifier.height(8.dp))
        VaultCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconBadge(icon = Icons.Rounded.VisibilityOff, tint = EmeraldShield)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Oculto de la Galería (.nomedia)", style = MaterialTheme.typography.titleMedium, color = PearlText)
                    Text(
                        text = if (uiState.stats.hasNoMediaShield) "Activo · Invisible para Fotos del sistema" else "Pendiente",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldShield
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            VaultToggleRow(
                icon = Icons.Rounded.Security,
                title = "Escudo Anti-Capturas",
                subtitle = "Bloquea capturas de pantalla y oculta la app en recientes",
                checked = uiState.isPrivacyShieldEnabled,
                onCheckedChange = { onTogglePrivacyShield() }
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // GitHub Releases Self-Updater
        SectionTitle("Actualizaciones por GitHub")
        Spacer(modifier = Modifier.height(8.dp))
        VaultCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(icon = Icons.Rounded.SystemUpdate, tint = CrimsonPulse)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Satisfaction v${uiState.currentAppVersion}",
                        style = MaterialTheme.typography.titleMedium,
                        color = PearlText
                    )
                    val subtitle = when (val st = uiState.updateState) {
                        is UpdateState.Idle -> "github.com/mowkxy/Satisfaction"
                        is UpdateState.Checking -> "Consultando GitHub Releases..."
                        is UpdateState.UpToDate -> "Ya tienes la última versión (v${st.currentVersion})"
                        is UpdateState.Available -> "Nueva versión disponible: ${st.release.versionTag}"
                        is UpdateState.Downloading -> "Descargando ${st.release.versionTag} (${formatBytes(st.downloadedBytes)})..."
                        is UpdateState.Error -> st.message
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = when (uiState.updateState) {
                            is UpdateState.Available -> ChampagneGold
                            is UpdateState.UpToDate -> EmeraldShield
                            is UpdateState.Error -> CrimsonPulse
                            else -> SlateMuted
                        }
                    )
                }
            }

            when (val st = uiState.updateState) {
                is UpdateState.Downloading -> {
                    Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { st.fraction },
                        color = CrimsonPulse,
                        trackColor = ObsidianHairline,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }

                is UpdateState.Available -> {
                    if (st.release.notes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = st.release.notes,
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { onDownloadUpdate(st.release) },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonPulse),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Descargar e instalar ${st.release.versionTag}", fontWeight = FontWeight.Bold)
                    }
                }

                else -> {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onCheckForUpdate,
                        enabled = uiState.updateState !is UpdateState.Checking,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (uiState.updateState is UpdateState.Checking) "Buscando..." else "Buscar actualización",
                            color = PearlText,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(100.dp))
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = SlateMuted,
        letterSpacing = 1.4.sp,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun VaultCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(ObsidianSurface)
            .border(1.dp, ObsidianHairline, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        content()
    }
}

@Composable
private fun StatMiniTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Color = PearlText
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianVoid.copy(alpha = 0.55f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp, horizontal = 12.dp)
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
    }
}

@Composable
private fun IconBadge(icon: ImageVector, tint: Color) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun VaultToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon = icon, tint = CrimsonPulse)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = PearlText)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PearlText,
                checkedTrackColor = CrimsonPulse,
                uncheckedThumbColor = SlateMuted,
                uncheckedTrackColor = ObsidianElevated
            )
        )
    }
}
