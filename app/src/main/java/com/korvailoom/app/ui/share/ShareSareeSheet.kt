package com.korvailoom.app.ui.share

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.korvailoom.app.data.ProgressRepository
import com.korvailoom.app.domain.model.SareeChapter
import com.korvailoom.app.domain.model.WovenSnapshot
import com.korvailoom.app.ui.theme.KorvaiColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareSareeSheet(
    saree: SareeChapter,
    bands: List<WovenSnapshot>,
    initialWeaverName: String,
    onUpdateWeaverName: (String) -> Unit,
    onDismiss: () -> Unit,
    headerEyebrow: String? = null,
    customColophon: String? = null,
    shareButtonLabel: String = "Share Saree Card ✦"
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var nameInput by remember(saree.id) { mutableStateOf(initialWeaverName) }
    var previewBitmap by remember(saree.id) { mutableStateOf<Bitmap?>(null) }
    var isSharing by remember { mutableStateOf(false) }
    var shareError by remember { mutableStateOf<String?>(null) }
    var hasRenderedOnce by remember(saree.id) { mutableStateOf(false) }

    // Render crisp half-scale preview (540x675, 4x less RAM) immediately on open, debounced while typing.
    // Weaver name is persisted cleanly on dismiss / share to avoid disk writes & parent recompositions per keystroke.
    LaunchedEffect(saree.id, saree.englishName, bands, nameInput, headerEyebrow, customColophon) {
        if (hasRenderedOnce) {
            delay(150)
        }
        val rendered = withContext(Dispatchers.Default) {
            SareeShareCardRenderer.renderBitmap(
                saree = saree,
                bands = bands,
                weaverName = nameInput,
                scale = 0.5f,
                headerEyebrow = headerEyebrow,
                customColophon = customColophon
            )
        }
        previewBitmap = rendered
        hasRenderedOnce = true
    }

    ModalBottomSheet(
        onDismissRequest = {
            onUpdateWeaverName(nameInput)
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = KorvaiColors.CardSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "HEIRLOOM SHARE CARD · 4:5",
                    style = MaterialTheme.typography.labelSmall,
                    color = KorvaiColors.ZariAccent,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${saree.tamilName} · ${saree.englishName}",
                    style = MaterialTheme.typography.titleMedium,
                    color = KorvaiColors.PrimaryInk
                )
            }

            // Live 4:5 poster preview matching the exact exported 1080x1350 PNG
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = KorvaiColors.Parchment,
                border = BorderStroke(1.dp, KorvaiColors.HairlineBorder),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .widthIn(max = 260.dp)
                    .fillMaxWidth()
                    .aspectRatio(4f / 5f)
            ) {
                val bmp = previewBitmap
                val imageBitmap = remember(bmp) { bmp?.takeUnless { it.isRecycled }?.asImageBitmap() }
                if (imageBitmap != null) {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = "Heirloom share card preview for ${saree.englishName}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            color = KorvaiColors.ZariAccent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = nameInput,
                onValueChange = { raw ->
                    nameInput = raw.replace(Regex("[\\r\\n\\t]"), " ").take(ProgressRepository.MAX_WEAVER_NAME_LENGTH)
                    shareError = null
                },
                label = { Text("Weaver's signature (optional)") },
                placeholder = { Text("e.g. Ganesh") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = KorvaiColors.ZariAccent,
                    unfocusedBorderColor = KorvaiColors.HairlineBorder,
                    focusedLabelColor = KorvaiColors.ZariAccent,
                    cursorColor = KorvaiColors.ZariAccent
                ),
                modifier = Modifier.fillMaxWidth()
            )

            shareError?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        if (isSharing) return@Button
                        isSharing = true
                        shareError = null
                        onUpdateWeaverName(nameInput)
                        scope.launch {
                            try {
                                SareeShareCardRenderer.exportAndShare(
                                    context = context,
                                    saree = saree,
                                    bands = bands,
                                    weaverName = nameInput,
                                    headerEyebrow = headerEyebrow,
                                    customColophon = customColophon
                                )
                            } catch (_: Exception) {
                                shareError = "Could not open share sheet on this device."
                            } finally {
                                isSharing = false
                            }
                        }
                    },
                    enabled = !isSharing,
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KorvaiColors.ZariAccent,
                        contentColor = KorvaiColors.CardSurface
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isSharing) {
                        CircularProgressIndicator(
                            color = KorvaiColors.CardSurface,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text(
                            text = shareButtonLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = KorvaiColors.CardSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
