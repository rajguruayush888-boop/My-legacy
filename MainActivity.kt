package com.mylegacy.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mylegacy.app.auth.AuthRepository
import com.mylegacy.app.data.*
import com.mylegacy.app.ui.MyLegacyTheme
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppContext.context = applicationContext
        setContent {
            MyLegacyTheme {
                val db = remember { LegacyDatabase.get(applicationContext) }
                val repo = remember { LegacyRepository(db.legacyDao()) }
                val documentRepo = remember { DocumentRepository(applicationContext, db.documentDao()) }
                val vm = remember { LegacyViewModel(repo, documentRepo, AuthRepository(applicationContext)) }
                LegacyRoot(vm)
            }
        }
    }
}

class LegacyViewModel(
    private val repository: LegacyRepository,
    private val documentRepository: DocumentRepository,
    private val authRepository: AuthRepository
) : ViewModel() {
    val entries = repository.entries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val documents = documentRepository.documents.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    var message by mutableStateOf<String?>(null)
    var signedIn by mutableStateOf(false)
    var busy by mutableStateOf(false)

    fun importDocument(uri: Uri, category: String) = viewModelScope.launch {
        busy = true
        try {
            documentRepository.importUri(uri, category)
            message = "Document imported into your vault."
        } catch (e: Exception) {
            message = e.localizedMessage ?: "Could not import this document."
        } finally { busy = false }
    }

    fun retryDocumentUpload(id: Long) = viewModelScope.launch {
        busy = true
        try {
            documentRepository.upload(id)
            message = "Document backed up to your private cloud storage."
        } catch (e: Exception) {
            message = e.localizedMessage ?: "Upload failed. Your local copy is still available."
        } finally { busy = false }
    }

    fun add(title: String, description: String, category: String, progress: Int = 0) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.add(LegacyEntry(title = title.trim(), description = description.trim(),
                category = category, progress = progress.coerceIn(0, 100)))
        }
    }

    fun signIn(email: String, password: String, register: Boolean) = viewModelScope.launch {
        busy = true
        try {
            if (register) authRepository.emailRegister(email, password)
            else authRepository.emailSignIn(email, password)
            signedIn = true
            message = "Signed in successfully."
            repository.syncPending()
            documentRepository.uploadPending()
        } catch (e: Exception) { message = e.localizedMessage ?: "Sign-in failed." }
        busy = false
    }

    fun googleSignIn() = viewModelScope.launch {
        busy = true
        try {
            authRepository.googleSignIn()
            signedIn = true
            message = "Google sign-in successful."
            repository.syncPending()
            documentRepository.uploadPending()
        } catch (e: Exception) { message = e.localizedMessage ?: "Google sign-in failed." }
        busy = false
    }
}

private val categories = listOf("Academic", "Certificate", "Skill", "Portfolio", "Milestone", "Goal")

@Composable
fun LegacyRoot(vm: LegacyViewModel) {
    var tab by remember { mutableStateOf("Home") }
    var showAdd by remember { mutableStateOf(false) }
    var showAuth by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") }
    val entries by vm.entries.collectAsState()
    val documents by vm.documents.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val imagePicker = androidx.activity.compose.rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let {
            try { context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            catch (_: Exception) { /* Photo Picker may grant a transient read permission only. */ }
            vm.importDocument(it, "Photo")
        }
    }
    val pdfPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            try { context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            catch (_: Exception) { }
            vm.importDocument(it, "PDF")
        }
    }

    val visible = entries.filter {
        (filter == "All" || it.category == filter) &&
        (query.isBlank() || it.title.contains(query, true) || it.description.contains(query, true))
    }

    Scaffold(
        containerColor = Color(0xFF0B0B0D),
        topBar = {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("MY LEGACY", color = Color(0xFFD6B35A), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                    Text("YOUR LIFE. YOUR STORY.", color = Color(0xFFAAA39A), style = MaterialTheme.typography.labelSmall)
                }
                IconButton(onClick = { showAuth = true }) {
                    Icon(Icons.Default.AccountCircle, "Account", tint = Color(0xFFD6B35A))
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }, containerColor = Color(0xFFD6B35A), contentColor = Color.Black) {
                Icon(Icons.Default.Add, "Add record")
            }
        },
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF151518)) {
                listOf("Home", "Records", "Vault", "Timeline", "Goals").forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item },
                        icon = {
                            Icon(when(item) {
                                "Home" -> Icons.Default.Dashboard
                                "Records" -> Icons.Default.Folder
                                "Vault" -> Icons.Default.Lock
                                "Timeline" -> Icons.Default.Timeline
                                else -> Icons.Default.Flag
                            }, item)
                        },
                        label = { Text(item) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = Color(0xFFD6B35A),
                            selectedTextColor = Color(0xFFD6B35A), indicatorColor = Color(0xFF38301D),
                            unselectedIconColor = Color.Gray, unselectedTextColor = Color.Gray)
                    )
                }
            }
        }
    ) { padding ->
        when (tab) {
            "Home" -> Dashboard(entries, Modifier.padding(padding), onAdd = { showAdd = true })
            "Vault" -> DocumentVault(
                documents = documents,
                modifier = Modifier.padding(padding),
                onPickPhoto = {
                    imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onPickPdf = { pdfPicker.launch(arrayOf("application/pdf")) },
                onRetryUpload = vm::retryDocumentUpload
            )
            "Timeline" -> EntryList(visible, Modifier.padding(padding), "Life timeline")
            "Goals" -> EntryList(visible.filter { it.category == "Goal" }, Modifier.padding(padding), "Yearly goals")
            else -> Column(Modifier.padding(padding).fillMaxSize()) {
                OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    label = { Text("Search your legacy") }, leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true)
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (listOf("All") + categories).forEach { category ->
                        FilterChip(selected = filter == category, onClick = { filter = category }, label = { Text(category) })
                    }
                }
                EntryList(visible, Modifier.weight(1f), "Your records")
            }
        }
    }

    if (showAdd) AddEntryDialog(onDismiss = { showAdd = false }, onSave = { t, d, c, p ->
        vm.add(t, d, c, p); showAdd = false
    })
    if (showAuth) AuthDialog(vm, onDismiss = { showAuth = false })
    vm.message?.let { msg ->
        AlertDialog(onDismissRequest = { vm.message = null }, confirmButton = {
            TextButton(onClick = { vm.message = null }) { Text("OK", color = Color(0xFFD6B35A)) }
        }, title = { Text("MY LEGACY") }, text = { Text(msg) }, containerColor = Color(0xFF19191D))
    }
}



@Composable
fun DocumentVault(
    documents: List<LegacyDocument>,
    modifier: Modifier = Modifier,
    onPickPhoto: () -> Unit,
    onPickPdf: () -> Unit,
    onRetryUpload: (Long) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var category by remember { mutableStateOf("All") }
    val filtered = documents.filter { category == "All" || it.category == category }
    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(10.dp))
        Text("YOUR PRIVATE ARCHIVE", color = Color(0xFFAAA39A), style = MaterialTheme.typography.labelMedium)
        Text("Document Vault", color = Color(0xFFD6B35A), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("${documents.size} saved documents", color = Color.LightGray)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = onPickPhoto, modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD6B35A), contentColor = Color.Black)) {
                Icon(Icons.Default.AddPhotoAlternate, null); Spacer(Modifier.width(6.dp)); Text("Add photo")
            }
            OutlinedButton(onClick = onPickPdf, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.PictureAsPdf, null, tint = Color(0xFFD6B35A)); Spacer(Modifier.width(6.dp)); Text("Add PDF")
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("All", "Photo", "PDF").forEach {
                FilterChip(selected = category == it, onClick = { category = it }, label = { Text(it) })
            }
        }
        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.FolderOpen, null, tint = Color(0xFFD6B35A), modifier = Modifier.size(44.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Your vault is waiting.", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("Import a certificate photo or PDF to begin.", color = Color.Gray)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(top = 8.dp, bottom = 100.dp)) {
                items(filtered, key = { it.id }) { doc ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF19191D)),
                        shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(44.dp).background(Color(0xFF302719), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center) {
                                Icon(if (doc.mimeType.startsWith("image/")) Icons.Default.Image else Icons.Default.PictureAsPdf,
                                    null, tint = Color(0xFFD6B35A))
                            }
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(doc.displayName, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 2)
                                Text("${doc.category} • ${doc.uploadState}", color = Color(0xFFBDB8AF),
                                    style = MaterialTheme.typography.labelSmall)
                                TextButton(onClick = {
                                    try {
                                        val intent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(Uri.parse(doc.localUri), doc.mimeType)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(intent)
                                    } catch (_: Exception) { }
                                }, contentPadding = PaddingValues(0.dp)) {
                                    Text("Open document", color = Color(0xFFD6B35A))
                                }
                            }
                            if (doc.uploadState.contains("PENDING") || doc.uploadState.contains("FAILED")) {
                                IconButton(onClick = { onRetryUpload(doc.id) }) {
                                    Icon(Icons.Default.CloudUpload, "Upload to cloud", tint = Color(0xFFD6B35A))
                                }
                            } else if (doc.uploadState == "BACKED UP") {
                                Icon(Icons.Default.CloudDone, "Backed up", tint = Color(0xFFD6B35A))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Dashboard(entries: List<LegacyEntry>, modifier: Modifier = Modifier, onAdd: () -> Unit) {
    val academic = entries.count { it.category == "Academic" }
    val skills = entries.count { it.category == "Skill" }
    val creative = entries.count { it.category == "Portfolio" }
    Column(modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(6.dp))
        Text("THE JOURNEY SO FAR", color = Color(0xFFAAA39A), style = MaterialTheme.typography.labelMedium)
        Text("Your legacy,\nin the making.", color = Color(0xFFF4F0E7), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("TOTAL RECORDS", entries.size.toString(), Modifier.weight(1f))
            StatCard("MILESTONES", entries.count { it.category == "Milestone" }.toString(), Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("ACADEMICS", academic.toString(), Modifier.weight(1f))
            StatCard("SKILLS", skills.toString(), Modifier.weight(1f))
            StatCard("CREATIVE", creative.toString(), Modifier.weight(1f))
        }
        Spacer(Modifier.height(22.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("RECENT ACHIEVEMENTS", color = Color(0xFFD6B35A), fontWeight = FontWeight.Bold)
            TextButton(onClick = onAdd) { Text("＋ Add new", color = Color(0xFFD6B35A)) }
        }
        if (entries.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.AutoAwesome, null, tint = Color(0xFFD6B35A), modifier = Modifier.size(42.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("Your story starts here.", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("Add your first achievement.", color = Color.Gray)
                }
            }
        } else {
            EntryList(entries.take(5), Modifier.weight(1f), "Recent")
        }
    }
}

@Composable
fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Color(0xFF19191D)),
        shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp)) {
            Text(value, color = Color(0xFFD6B35A), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(label, color = Color(0xFFAAA39A), style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun EntryList(entries: List<LegacyEntry>, modifier: Modifier = Modifier, heading: String) {
    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        if (heading != "Recent") Text(heading, color = Color(0xFFD6B35A), fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(vertical = 12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(bottom = 90.dp)) {
            items(entries, key = { it.id }) { entry ->
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF19191D)),
                    shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(40.dp).background(Color(0xFF302719), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center) {
                            Icon(categoryIcon(entry.category), null, tint = Color(0xFFD6B35A))
                        }
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(entry.title, color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text("${entry.category}  •  ${SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(entry.createdAt))}",
                                color = Color.Gray, style = MaterialTheme.typography.labelSmall)
                            if (entry.description.isNotBlank()) Text(entry.description, color = Color(0xFFBDB8AF), maxLines = 2)
                            if (entry.category == "Goal") LinearProgressIndicator(progress = { entry.progress / 100f },
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp), color = Color(0xFFD6B35A))
                        }
                    }
                }
            }
        }
    }
}

fun categoryIcon(category: String) = when(category) {
    "Academic" -> Icons.Default.School
    "Certificate" -> Icons.Default.Verified
    "Skill" -> Icons.Default.Code
    "Portfolio" -> Icons.Default.Movie
    "Milestone" -> Icons.Default.EmojiEvents
    else -> Icons.Default.Flag
}

@Composable
fun AddEntryDialog(onDismiss: () -> Unit, onSave: (String, String, String, Int) -> Unit) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Milestone") }
    var progress by remember { mutableFloatStateOf(0f) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to your legacy", color = Color(0xFFD6B35A)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Title *") }, singleLine = true)
                OutlinedTextField(description, { description = it }, label = { Text("Description / details") })
                Text("CATEGORY", color = Color(0xFFD6B35A), style = MaterialTheme.typography.labelSmall)
                var expanded by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(onClick = { expanded = true }) { Text(category) }
                    DropdownMenu(expanded, { expanded = false }) {
                        categories.forEach { DropdownMenuItem(text = { Text(it) }, onClick = { category = it; expanded = false }) }
                    }
                }
                if (category == "Goal") {
                    Text("Progress: ${progress.toInt()}%")
                    Slider(value = progress, onValueChange = { progress = it }, valueRange = 0f..100f)
                }
            }
        },
        confirmButton = { TextButton(onClick = { if (title.isNotBlank()) onSave(title, description, category, progress.toInt()) }) {
            Text("SAVE", color = Color(0xFFD6B35A))
        } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCEL") } },
        containerColor = Color(0xFF19191D)
    )
}

@Composable
fun AuthDialog(vm: LegacyViewModel, onDismiss: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var register by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Your private account", color = Color(0xFFD6B35A)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Sign in to sync your legacy across devices.", color = Color.LightGray)
                OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true)
                OutlinedTextField(password, { password = it }, label = { Text("Password") },
                    visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), singleLine = true)
                TextButton(onClick = { register = !register }) {
                    Text(if (register) "Already have an account? Sign in" else "New here? Create account")
                }
                OutlinedButton(onClick = { vm.googleSignIn() }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.AccountCircle, null); Spacer(Modifier.width(8.dp)); Text("Continue with Google")
                }
                if (vm.busy) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Color(0xFFD6B35A))
            }
        },
        confirmButton = { TextButton(onClick = { vm.signIn(email, password, register) }) {
            Text(if (register) "CREATE ACCOUNT" else "SIGN IN", color = Color(0xFFD6B35A))
        } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CLOSE") } },
        containerColor = Color(0xFF19191D)
    )
}
