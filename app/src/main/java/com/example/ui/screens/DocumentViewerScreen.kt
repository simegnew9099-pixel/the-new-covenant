package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DocumentEntity
import com.example.data.preferences.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.SereneCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentViewerScreen(
    document: DocumentEntity,
    onToggleCompleted: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    var fontScale by remember { mutableStateOf(16f) }
    var currentPageIndex by remember { mutableIntStateOf(0) }
    var totalPages by remember { mutableIntStateOf(0) }
    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val hasPdf = remember(document.pdfFilePath) {
        !document.pdfFilePath.isNullOrBlank() && File(document.pdfFilePath).exists()
    }

    LaunchedEffect(document.pdfFilePath, currentPageIndex) {
        if (!hasPdf) return@LaunchedEffect
        val path = document.pdfFilePath ?: return@LaunchedEffect
        withContext(Dispatchers.IO) {
            try {
                val fd = ParcelFileDescriptor.open(File(path), ParcelFileDescriptor.MODE_READ_ONLY)
                val renderer = PdfRenderer(fd)
                totalPages = renderer.pageCount
                val idx = currentPageIndex.coerceIn(0, (renderer.pageCount - 1).coerceAtLeast(0))
                if (renderer.pageCount > 0) {
                    val page = renderer.openPage(idx)
                    val width = (page.width * 2).coerceIn(400, 1400)
                    val height = (page.height * 2).coerceIn(500, 2000)
                    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(android.graphics.Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    page.close()
                    renderedBitmap = bmp
                }
                renderer.close()
                fd.close()
            } catch (_: Exception) {
                totalPages = 0
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("doc_viewer_back")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = strings.backToGate)
                    }
                },
                title = {
                    Text(
                        text = if (lang == AppLanguage.AM) document.titleAm else document.titleEn,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1
                    )
                },
                actions = {
                    if (!hasPdf) {
                        IconButton(onClick = { fontScale = (fontScale - 2f).coerceAtLeast(13f) }) {
                            Icon(Icons.Outlined.TextDecrease, contentDescription = "Decrease font")
                        }
                        IconButton(onClick = { fontScale = (fontScale + 2f).coerceAtMost(24f) }) {
                            Icon(Icons.Outlined.TextIncrease, contentDescription = "Increase font")
                        }
                    }
                    IconButton(
                        onClick = {
                            val title = if (lang == AppLanguage.AM) document.titleAm else document.titleEn
                            val body = if (lang == AppLanguage.AM) document.contentAm else document.contentEn
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, title)
                                putExtra(Intent.EXTRA_TEXT, "$title\n\n$body")
                            }
                            context.startActivity(Intent.createChooser(shareIntent, strings.exportShare))
                        },
                        modifier = Modifier.testTag("doc_share_button")
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = strings.exportShare)
                    }
                }
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasPdf && totalPages > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { if (currentPageIndex > 0) currentPageIndex-- },
                                enabled = currentPageIndex > 0,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(strings.prevPage)
                            }
                            Text(
                                text = "${strings.pageLabel} ${currentPageIndex + 1}/$totalPages",
                                style = MaterialTheme.typography.labelMedium
                            )
                            OutlinedButton(
                                onClick = { if (currentPageIndex < totalPages - 1) currentPageIndex++ },
                                enabled = currentPageIndex < totalPages - 1,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(strings.nextPage)
                            }
                        }
                    } else {
                        Text(
                            text = document.category,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = { onToggleCompleted(!document.isCompleted) },
                        colors = if (document.isCompleted) {
                            ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                        } else {
                            ButtonDefaults.buttonColors()
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("doc_complete_toggle")
                    ) {
                        Icon(
                            imageVector = if (document.isCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (document.isCompleted) strings.completedBadge else strings.markCompleted)
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (hasPdf && renderedBitmap != null) {
                Image(
                    bitmap = renderedBitmap!!.asImageBitmap(),
                    contentDescription = document.titleEn,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .background(Color.White)
                )
            } else {
                SereneCard(modifier = Modifier.widthIn(max = 680.dp)) {
                    Text(
                        text = if (lang == AppLanguage.AM) document.contentAm else document.contentEn,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = fontScale.sp,
                            lineHeight = (fontScale * 1.6f).sp
                        )
                    )
                }
            }
        }
    }
}
