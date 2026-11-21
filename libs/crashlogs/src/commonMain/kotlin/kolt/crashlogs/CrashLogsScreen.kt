package kolt.crashlogs

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Save

internal val Blue = Color(0xFF1976D2) // Material blue 700

private val Scheme = lightColorScheme(
    primary = Blue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3E4FF),
    onPrimaryContainer = Color(0xFF001C3A),
    secondaryContainer = Color(0xFFDCE3F1),
    surface = Color(0xFFFAFAFD),
    background = Color(0xFFFAFAFD),
    surfaceContainerLow = Color(0xFFF1F3F9),
    surfaceContainerHigh = Color(0xFFE6E8EE),
)

/**
 * List → detail browser for [CrashLogs] (Chucker-style: searchable list, delete, share as
 * text/file) with Material 3 shapes, tonal cards and icons. [onBack] is the app bar's back action
 * (omit to hide it on the list). Plain Material3, no other Kolt lib; always light regardless of
 * the host theme. [Scaffold] + [TopAppBar] pad for system bars — the host must be edge-to-edge
 * (`CrashLogsActivity` is).
 */
@Composable
fun CrashLogsScreen(onBack: (() -> Unit)? = null) {
    MaterialTheme(colorScheme = Scheme, shapes = MaterialTheme.shapes) { CrashLogsContent(onBack) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CrashLogsContent(onBack: (() -> Unit)?) {
    var selected by remember { mutableStateOf<CrashEntry?>(null) }
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var items by remember { mutableStateOf(CrashLogs.all()) }
    var menu by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val entry = selected

    fun closeSearch() { searching = false; query = ""; items = CrashLogs.all() }
    val back: (() -> Unit)? = when {
        entry != null -> ({ selected = null })
        searching -> ::closeSearch
        else -> onBack
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    when {
                        entry != null -> Text(entry.summary.className.substringAfterLast('.'), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        searching -> SearchInput(query) { query = it; items = CrashLogs.search(it) }
                        else -> Text("Crash logs")
                    }
                },
                navigationIcon = {
                    if (back != null) IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                },
                actions = {
                    if (entry != null) {
                        IconButton(onClick = { shareText("Crash log", entry.toText()) }) { Icon(Icons.Filled.Share, "Share as text") }
                        IconButton(onClick = { shareFile("crash-${entry.summary.id}.txt", entry.toText()) }) { Icon(Icons.Filled.Save, "Share as file") }
                    } else {
                        if (searching) {
                            if (query.isNotEmpty()) IconButton(onClick = { query = ""; items = CrashLogs.all() }) { Icon(Icons.Filled.Close, "Clear search") }
                        } else {
                            IconButton(onClick = { searching = true }) { Icon(Icons.Filled.Search, "Search") }
                            IconButton(onClick = { confirmClear = true }, enabled = items.isNotEmpty()) { Icon(Icons.Filled.Delete, "Clear all") }
                            IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "More") }
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                DropdownMenuItem(text = { Text("Share all as text") }, onClick = { menu = false; shareText("Crash logs", allAsText()) })
                                DropdownMenuItem(text = { Text("Share all as file") }, onClick = { menu = false; shareFile("crashlogs.txt", allAsText()) })
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Blue,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White,
                ),
            )
        },
    ) { padding ->
        if (entry != null) CrashDetail(entry, Modifier.padding(padding))
        else CrashList(items, query, Modifier.padding(padding)) { selected = CrashLogs.get(it.id) }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear all crash logs?") },
            text = { Text("This permanently deletes every recorded entry.") },
            confirmButton = { TextButton(onClick = { confirmClear = false; CrashLogs.clear(); items = emptyList() }) { Text("Clear") } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun SearchInput(query: String, onChange: (String) -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    TextField(
        value = query,
        onValueChange = onChange,
        placeholder = { Text("Search tag, class or message", color = Color.White.copy(alpha = 0.7f)) },
        singleLine = true,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            cursorColor = Color.White,
        ),
        modifier = Modifier.focusRequester(focus),
    )
}
