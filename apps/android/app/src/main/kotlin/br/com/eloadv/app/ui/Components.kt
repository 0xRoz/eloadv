package br.com.eloadv.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.eloadv.app.R
import br.com.eloadv.app.data.AuthStatus
import br.com.eloadv.app.data.ChannelStatus
import br.com.eloadv.app.data.DemoFixtures
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun Screen(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 560.dp).fillMaxSize()
                .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
    }
}

@Composable
internal fun Heading(title: String, description: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
        description?.let { Muted(it) }
    }
}

@Composable
internal fun Muted(text: String, modifier: Modifier = Modifier, small: Boolean = false) {
    Text(
        text, modifier = modifier,
        style = if (small) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
internal fun AdvIcon(
    @DrawableRes id: Int,
    modifier: Modifier = Modifier,
    description: String? = null,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    size: Dp = 24.dp,
) {
    Icon(painterResource(id), description, modifier.size(size), tint = tint)
}

@Composable
internal fun IconTile(@DrawableRes icon: Int, size: Dp = 42.dp, iconSize: Dp = 24.dp) {
    Box(
        Modifier.size(size).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(13.dp)),
        contentAlignment = Alignment.Center,
    ) {
        AdvIcon(icon, tint = MaterialTheme.colorScheme.primary, size = iconSize)
    }
}

@Composable
internal fun Panel(
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = container,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

internal enum class ButtonStyle { Primary, Secondary, Danger, Text }

@Composable
internal fun AdvButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: ButtonStyle = ButtonStyle.Primary,
    @DrawableRes icon: Int? = null,
) {
    val shape = RoundedCornerShape(13.dp)
    val buttonModifier = modifier.fillMaxWidth().heightIn(min = 50.dp)
    val content: @Composable () -> Unit = {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            icon?.let {
                val color = when (style) {
                    ButtonStyle.Primary -> MaterialTheme.colorScheme.onPrimary
                    ButtonStyle.Danger -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.primary
                }
                AdvIcon(it, tint = color, size = 20.dp)
            }
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
    when (style) {
        ButtonStyle.Primary -> Button(onClick, buttonModifier, enabled = enabled, shape = shape) { content() }
        ButtonStyle.Secondary, ButtonStyle.Danger -> OutlinedButton(
            onClick, buttonModifier, enabled = enabled, shape = shape,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = if (style == ButtonStyle.Danger) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.primary,
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        ) { content() }
        ButtonStyle.Text -> TextButton(onClick, buttonModifier, enabled = enabled) { content() }
    }
}

@Composable
internal fun BackLink(onClick: () -> Unit) {
    TextButton(onClick, Modifier.heightIn(min = 48.dp)) {
        AdvIcon(R.drawable.ic_arrow, tint = MaterialTheme.colorScheme.primary, size = 20.dp)
        Text("Voltar", Modifier.padding(start = 6.dp))
    }
}

@Composable
internal fun MenuRow(
    title: String,
    description: String,
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.surface,
    detail: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    Surface(
        modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick),
        color = container,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            Modifier.heightIn(min = 72.dp).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            IconTile(icon)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Muted(description, small = true)
            }
            if (detail == null) AdvIcon(R.drawable.ic_chev, size = 18.dp) else detail()
        }
    }
}

@Composable
internal fun StatusLabel(label: String, tint: Color, @DrawableRes icon: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.widthIn(max = 112.dp),
    ) {
        AdvIcon(icon, tint = tint, size = 14.dp)
        Text(label, style = MaterialTheme.typography.labelSmall, color = tint)
    }
}

@Composable
internal fun AuthBadge(status: AuthStatus) {
    val colors = LocalStatusColors.current
    val theme = MaterialTheme.colorScheme
    val (label, tint, icon) = when (status) {
        AuthStatus.PENDING -> Triple("Aguardando", colors.warning, R.drawable.ic_clock)
        AuthStatus.CONFIRMED -> Triple("Confirmada", colors.success, R.drawable.ic_check)
        AuthStatus.REJECTED -> Triple("Recusada", theme.error, R.drawable.ic_x)
        AuthStatus.EXPIRED -> Triple("Prazo acabou", theme.onSurfaceVariant, R.drawable.ic_clock)
        AuthStatus.INCONCLUSIVE -> Triple("Sem confirmação", theme.error, R.drawable.ic_alert)
    }
    StatusLabel(label, tint, icon)
}

@Composable
internal fun ChannelBadge(status: ChannelStatus) {
    val colors = LocalStatusColors.current
    val (label, tint, icon) = when (status) {
        ChannelStatus.PENDING -> Triple("Pendente", colors.warning, R.drawable.ic_clock)
        ChannelStatus.OBSERVED -> Triple("Comprovado", colors.warning, R.drawable.ic_check)
        ChannelStatus.AUTHORIZED -> Triple("Autorizado", colors.success, R.drawable.ic_check)
        ChannelStatus.SUSPENDED -> Triple("Suspenso", MaterialTheme.colorScheme.error, R.drawable.ic_x)
    }
    StatusLabel(label, tint, icon)
}

@Composable
internal fun AdvField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboard: KeyboardType = KeyboardType.Text,
    secret: Boolean = false,
    limit: Int = 32,
    tag: String = label,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        OutlinedTextField(
            value, { if (it.length <= limit) onChange(it) },
            Modifier.fillMaxWidth().testTag(tag).semantics { contentDescription = label },
            placeholder = { Muted(placeholder) },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            ),
            keyboardOptions = KeyboardOptions(keyboardType = keyboard),
            visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        )
    }
}

@Composable
internal fun RegionField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Estado", style = MaterialTheme.typography.labelLarge)
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("select_region"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Text(value.ifEmpty { "Escolha" }, color = MaterialTheme.colorScheme.onSurface)
            }
            DropdownMenu(expanded, { expanded = false }, Modifier.heightIn(max = 320.dp)) {
                DemoFixtures.regions.forEach { region ->
                    DropdownMenuItem(
                        text = { Text(region) },
                        onClick = { onChange(region); expanded = false },
                    )
                }
            }
        }
    }
}

internal fun localTime(seconds: Long): String = Instant.ofEpochSecond(seconds)
    .atZone(ZoneId.systemDefault())
    .format(DateTimeFormatter.ofPattern("HH:mm", Locale.forLanguageTag("pt-BR")))
