package pl.pszczelistraznik.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pl.pszczelistraznik.app.ui.icons.BeeIcons
import pl.pszczelistraznik.app.ui.theme.BeeType
import pl.pszczelistraznik.app.ui.theme.LocalPalette
import pl.pszczelistraznik.app.ui.theme.Mac

// --------------------------------------------------------------- tło

@Composable
fun BeeBackground(content: @Composable () -> Unit) {
    val p = LocalPalette.current
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(p.bgTop, p.bgBottom)))
    ) {
        // miękkie „poświaty” jak na tapecie macOS
        Box(
            Modifier
                .size(420.dp)
                .offset(x = (-140).dp, y = (-120).dp)
                .background(
                    Brush.radialGradient(listOf(Mac.Honey.copy(alpha = if (p.isDark) 0.18f else 0.28f), Color.Transparent)),
                    CircleShape
                )
        )
        Box(
            Modifier
                .size(360.dp)
                .align(Alignment.BottomEnd)
                .offset(x = 120.dp, y = 60.dp)
                .background(
                    Brush.radialGradient(listOf(Mac.Orange.copy(alpha = if (p.isDark) 0.10f else 0.16f), Color.Transparent)),
                    CircleShape
                )
        )
        content()
    }
}

// ------------------------------------------------------- pasek tytułu

@Composable
fun TrafficLights(modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        listOf(Mac.LightRed, Mac.LightYellow, Mac.LightGreen).forEach { c ->
            Box(
                Modifier
                    .size(11.dp)
                    .background(c, CircleShape)
                    .border(0.5.dp, Color.Black.copy(alpha = 0.12f), CircleShape)
            )
        }
    }
}

@Composable
fun MacTitleBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 10.dp, bottom = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TrafficLights()
            Spacer(Modifier.weight(1f))
            trailing()
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(p.card)
                        .border(0.5.dp, p.border, RoundedCornerShape(10.dp))
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(BeeIcons.ChevronLeft, "Wstecz", Modifier.size(18.dp), tint = p.accent)
                }
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = BeeType.LargeTitle, color = p.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) {
                    Text(subtitle, style = BeeType.Callout, color = p.textSecondary, maxLines = 2)
                }
            }
        }
    }
}

@Composable
fun ToolbarButton(icon: ImageVector, description: String, onClick: () -> Unit, tint: Color? = null) {
    val p = LocalPalette.current
    Box(
        Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(p.card)
            .border(0.5.dp, p.border, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, description, Modifier.size(18.dp), tint = tint ?: p.text)
    }
}

// ------------------------------------------------------------ karty

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(16.dp),
    corner: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(corner)
    Column(
        modifier
            .shadow(if (p.isDark) 0.dp else 10.dp, shape, ambientColor = Color(0x22000000), spotColor = Color(0x1A8A5A00))
            .clip(shape)
            .background(p.card)
            .border(BorderStroke(0.6.dp, p.border), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content
    )
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = BeeType.Section,
        color = LocalPalette.current.textSecondary,
        modifier = modifier.padding(start = 6.dp, top = 18.dp, bottom = 8.dp)
    )
}

/** Kolorowy kafelek z białą ikoną – jak w Ustawieniach systemowych macOS. */
@Composable
fun IconTile(icon: ImageVector, color: Color, size: Dp = 30.dp, corner: Dp = 8.dp) {
    val top = lerp(color, Color.White, 0.22f)
    Box(
        Modifier
            .size(size)
            .shadow(2.dp, RoundedCornerShape(corner), spotColor = color.copy(alpha = 0.4f))
            .clip(RoundedCornerShape(corner))
            .background(Brush.verticalGradient(listOf(top, color))),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, Modifier.size(size * 0.62f), tint = Color.White)
    }
}

@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconColor: Color = Mac.Honey,
    showDivider: Boolean = true,
    showChevron: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    val p = LocalPalette.current
    Column(modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                IconTile(icon, iconColor)
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = BeeType.Body, color = p.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) {
                    Text(subtitle, style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
            trailing()
            if (showChevron) {
                Spacer(Modifier.width(6.dp))
                Icon(BeeIcons.ChevronRight, null, Modifier.size(14.dp), tint = p.textTertiary)
            }
        }
        if (showDivider) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(start = if (icon != null) 56.dp else 14.dp)
                    .height(0.5.dp)
                    .background(p.separator)
            )
        }
    }
}

// ------------------------------------------------------- przełączniki

@Composable
fun MacSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = Mac.Green,
            checkedBorderColor = Mac.Green,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = LocalPalette.current.field.copy(alpha = 0.35f),
            uncheckedBorderColor = Color.Transparent
        )
    )
}

@Composable
fun Segmented(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalPalette.current
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(p.field)
            .padding(2.dp)
    ) {
        val segW = maxWidth / options.size
        val x by animateDpAsState(segW * selected, spring(dampingRatio = 0.8f, stiffness = 500f), label = "seg")
        Box(
            Modifier
                .offset(x = x)
                .width(segW)
                .height(30.dp)
                .shadow(3.dp, RoundedCornerShape(7.dp))
                .clip(RoundedCornerShape(7.dp))
                .background(if (p.isDark) Color(0xFF636366) else Color.White)
        )
        Row(Modifier.fillMaxSize()) {
            options.forEachIndexed { i, label ->
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(7.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(i) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label,
                        style = BeeType.Caption.copy(fontWeight = if (i == selected) FontWeight.SemiBold else FontWeight.Medium),
                        color = p.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------------ przyciski

enum class ButtonStyle { Primary, Secondary, Destructive, Plain }

@Composable
fun MacButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.Primary,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val p = LocalPalette.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, label = "btn")
    val shape = RoundedCornerShape(12.dp)
    val (bg, fg) = when (style) {
        ButtonStyle.Primary -> Brush.verticalGradient(listOf(Mac.HoneyLight, Mac.HoneyDeep)) to Color.White
        ButtonStyle.Destructive -> SolidColor(Mac.Red.copy(alpha = 0.12f)) to Mac.Red
        ButtonStyle.Secondary -> SolidColor(p.cardStrong) to p.text
        ButtonStyle.Plain -> SolidColor(Color.Transparent) to p.accent
    }
    Row(
        modifier
            .scale(scale)
            .then(if (style == ButtonStyle.Primary && enabled) Modifier.shadow(6.dp, shape, spotColor = Mac.HoneyDeep.copy(alpha = 0.5f)) else Modifier)
            .clip(shape)
            .background(bg)
            .then(if (style == ButtonStyle.Secondary) Modifier.border(0.6.dp, p.border, shape) else Modifier)
            .clickable(enabled = enabled, interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .then(if (!enabled) Modifier.background(Color.Transparent) else Modifier),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val c = if (enabled) fg else fg.copy(alpha = 0.4f)
        if (icon != null) {
            Icon(icon, null, Modifier.size(18.dp), tint = c)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = BeeType.Headline, color = c, maxLines = 1)
    }
}

@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.15f))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(12.dp), tint = color)
            Spacer(Modifier.width(4.dp))
        }
        Text(text, style = BeeType.Caption.copy(fontWeight = FontWeight.SemiBold), color = color, maxLines = 1)
    }
}

@Composable
fun Chip(text: String, selected: Boolean, color: Color = Mac.Honey, onClick: () -> Unit) {
    val p = LocalPalette.current
    val bg by animateColorAsState(if (selected) color else p.cardStrong, label = "chip")
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(0.6.dp, if (selected) Color.Transparent else p.border, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(text, style = BeeType.Caption.copy(fontWeight = FontWeight.SemiBold), color = if (selected) Color.White else p.text, maxLines = 1)
    }
}

// ---------------------------------------------------------- pola tekstowe

@Composable
fun MacTextField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text,
    leading: ImageVector? = null
) {
    val p = LocalPalette.current
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(p.field)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top
    ) {
        if (leading != null) {
            Icon(leading, null, Modifier.size(16.dp), tint = p.textSecondary)
            Spacer(Modifier.width(8.dp))
        }
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(placeholder, style = BeeType.Body, color = p.textTertiary)
            }
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = singleLine,
                minLines = minLines,
                textStyle = BeeType.Body.copy(color = p.text),
                cursorBrush = SolidColor(p.accent),
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// ---------------------------------------------------------------- dok

data class DockItem(val label: String, val icon: ImageVector)

@Composable
fun Dock(items: List<DockItem>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier
            .shadow(18.dp, shape, ambientColor = Color(0x33000000), spotColor = Color(0x33000000))
            .clip(shape)
            .background(p.dock)
            .border(0.6.dp, p.border, shape)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { i, item ->
            val isSel = i == selected
            val s by animateFloatAsState(if (isSel) 1.12f else 1f, spring(dampingRatio = 0.5f, stiffness = 400f), label = "dock")
            val tint by animateColorAsState(if (isSel) p.accent else p.textSecondary, label = "dockTint")
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(i) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(item.icon, item.label, Modifier.size(24.dp).scale(s), tint = tint)
                Spacer(Modifier.height(3.dp))
                Text(
                    item.label,
                    style = BeeType.Caption.copy(fontSize = BeeType.Caption.fontSize * 0.88f),
                    color = tint,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                Box(
                    Modifier
                        .size(4.dp)
                        .background(if (isSel) p.accent else Color.Transparent, CircleShape)
                )
            }
        }
    }
}

// --------------------------------------------------------- stany puste

@Composable
fun EmptyState(icon: ImageVector, title: String, text: String, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Column(modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        IconTile(icon, Mac.Honey, size = 52.dp, corner = 14.dp)
        Spacer(Modifier.height(12.dp))
        Text(title, style = BeeType.Headline, color = p.text)
        Spacer(Modifier.height(4.dp))
        Text(text, style = BeeType.Callout, color = p.textSecondary, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
fun Banner(icon: ImageVector, color: Color, title: String, text: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val p = LocalPalette.current
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(color.copy(alpha = if (p.isDark) 0.18f else 0.12f))
            .border(0.6.dp, color.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = color)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = BeeType.Headline.copy(fontSize = BeeType.Callout.fontSize), color = p.text)
            Text(text, style = BeeType.Caption.copy(fontWeight = FontWeight.Normal), color = p.textSecondary)
        }
    }
}

@Composable
fun Bullet(text: String, color: Color = Mac.Honey, style: TextStyle = BeeType.Callout) {
    val p = LocalPalette.current
    Row(Modifier.padding(vertical = 3.dp)) {
        Box(
            Modifier
                .padding(top = 7.dp)
                .size(6.dp)
                .background(color, CircleShape)
        )
        Spacer(Modifier.width(10.dp))
        Text(text, style = style, color = p.text)
    }
}

/** Gradientowy „glow” do kart pogody. */
fun heroBrush(top: Color, bottom: Color) = Brush.linearGradient(listOf(top, bottom), start = Offset.Zero, end = Offset.Infinite)
