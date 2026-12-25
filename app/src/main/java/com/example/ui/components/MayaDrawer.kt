package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.ScreenShare
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.MayaScreen
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private data class DrawerNavItem(
    val screen: MayaScreen,
    val label: String,
    val icon: ImageVector,
    val accent: Color
)

private val drawerCoreItems = listOf(
    DrawerNavItem(MayaScreen.HOME, "Maya Home", Icons.Rounded.Home, NeonCyan),
    DrawerNavItem(MayaScreen.PROFILE, "Profile", Icons.Rounded.PersonOutline, NeonViolet),
    DrawerNavItem(MayaScreen.CAMERA_VISION, "Camera Vision", Icons.Rounded.CameraAlt, ElectricBlue),
    DrawerNavItem(MayaScreen.CHAT, "Chat", Icons.Rounded.ChatBubbleOutline, NeonCyan),
    DrawerNavItem(MayaScreen.VOICE_CONVERSATION, "Voice Studio", Icons.Rounded.Mic, NeonCyan)
)

private val drawerEngineItems = listOf(
    DrawerNavItem(MayaScreen.VOICE_ENGINE, "Voice Engine", Icons.Rounded.GraphicEq, ElectricBlue),
    DrawerNavItem(MayaScreen.VOICE_PACK, "Voice Pack", Icons.Rounded.LibraryMusic, NeonViolet),
    DrawerNavItem(MayaScreen.AI_MODEL, "AI Model", Icons.Rounded.AutoAwesome, NeonCyan),
    DrawerNavItem(MayaScreen.API_KEY, "API Key", Icons.Rounded.Key, Color(0xFFFFB74D))
)

private val drawerSystemItems = listOf(
    DrawerNavItem(MayaScreen.CONVERSATION_HISTORY, "Conversation", Icons.Rounded.History, NeonCyan),
    DrawerNavItem(MayaScreen.MEMORY_CENTER, "Memory Center", Icons.Rounded.Memory, NeonViolet),
    DrawerNavItem(MayaScreen.AUTOMATION, "Automation", Icons.Rounded.Bolt, ElectricBlue),
    DrawerNavItem(MayaScreen.TASK_HISTORY, "Task History", Icons.Rounded.Psychology, NeonCyan),
    DrawerNavItem(MayaScreen.CONNECTED_TOOLS, "Connected Tools", Icons.Rounded.Extension, StatusOnline),
    DrawerNavItem(MayaScreen.SCREEN_SHARE, "Screen Share", Icons.Rounded.ScreenShare, ElectricBlue),
    DrawerNavItem(MayaScreen.PERMISSIONS, "Permissions", Icons.Rounded.Security, StatusOnline),
    DrawerNavItem(MayaScreen.PREFERENCES, "Preferences", Icons.Rounded.Tune, NeonViolet),
    DrawerNavItem(MayaScreen.ASSISTANT_SETTINGS, "Settings", Icons.Rounded.Settings, TextSecondary)
)

/**
 * Slide-out futuristic AI assistant navigation menu inspired by dark neon glassmorphism.
 */
@Composable
fun MayaDrawerContent(
    currentScreen: MayaScreen,
    userName: String,
    isOnline: Boolean,
    onSelectScreen: (MayaScreen) -> Unit,
    onClose: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_maya_portrait)
    } else null

    Column(
        modifier = Modifier
            .width(304.dp)
            .fillMaxHeight()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF0A1026),
                        DeepNavy,
                        Color(0xFF050816)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(NeonCyan.copy(alpha = 0.35f), NeonViolet.copy(alpha = 0.2f))
                ),
                shape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        // Header with Maya portrait & close button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = R.drawable.img_maya_portrait,
                contentDescription = stringResource(R.string.cd_avatar),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .border(
                        1.5.dp,
                        Brush.linearGradient(listOf(NeonCyan, NeonViolet)),
                        CircleShape
                    )
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "MAYA AI",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = "$userName • ${if (isOnline) "Online" else "Offline"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isOnline) StatusOnline else TextMuted
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("drawer_close_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_close_menu),
                    tint = TextSecondary
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
        Spacer(Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            DrawerSectionHeader("Companion")
            drawerCoreItems.forEach { item ->
                DrawerRow(
                    item = item,
                    selected = currentScreen == item.screen,
                    onClick = { onSelectScreen(item.screen) }
                )
            }

            Spacer(Modifier.height(10.dp))
            DrawerSectionHeader("AI & Voice Engines")
            drawerEngineItems.forEach { item ->
                DrawerRow(
                    item = item,
                    selected = currentScreen == item.screen,
                    onClick = { onSelectScreen(item.screen) }
                )
            }

            Spacer(Modifier.height(10.dp))
            DrawerSectionHeader("Memory & Control")
            drawerSystemItems.forEach { item ->
                DrawerRow(
                    item = item,
                    selected = currentScreen == item.screen,
                    onClick = { onSelectScreen(item.screen) }
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DrawerSectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = TextMuted,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
    )
}

@Composable
private fun DrawerRow(
    item: DrawerNavItem,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    val bgColor = if (selected) {
        Brush.horizontalGradient(
            listOf(item.accent.copy(alpha = 0.22f), NeonViolet.copy(alpha = 0.12f))
        )
    } else {
        Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .background(bgColor)
            .then(
                if (selected) Modifier.border(1.dp, item.accent.copy(alpha = 0.4f), shape)
                else Modifier
            )
            .clickable(onClick = onClick)
            .testTag("drawer_item_${item.screen.name.lowercase()}")
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(item.accent.copy(alpha = if (selected) 0.24f else 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = if (selected) item.accent else TextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = item.label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (selected) TextPrimary else TextSecondary,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(item.accent)
            )
        }
    }
}
