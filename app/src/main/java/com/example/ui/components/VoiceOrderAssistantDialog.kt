package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ai.AiOrderAssistantRepository
import com.example.data.ai.AiOrderDraftResult
import com.example.data.ai.AiSuggestedCartLine
import com.example.data.ai.PlaceholderAiOrderAssistantRepository
import com.example.data.model.TileProduct
import com.example.data.model.formatDa
import com.example.data.model.formatM2
import com.example.data.model.formatProductDesignation
import com.example.data.model.isSoldByBag
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber400
import com.example.ui.theme.Amber500
import com.example.ui.theme.Amber950
import com.example.ui.theme.BannerGold
import com.example.ui.theme.Cyan300
import com.example.ui.theme.Cyan400
import com.example.ui.theme.Cyan500
import com.example.ui.theme.Cyan950
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Emerald950
import com.example.ui.theme.Navy950
import com.example.ui.theme.OnDark
import com.example.ui.theme.OnGold
import com.example.ui.theme.PosNumericTextStyle
import com.example.ui.theme.Purple300
import com.example.ui.theme.Purple500
import com.example.ui.theme.Purple950
import com.example.ui.theme.Rose300
import com.example.ui.theme.Rose500
import com.example.ui.theme.Rose950
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import kotlinx.coroutines.launch
import kotlin.math.round

private val SHOWROOM_PROMPT_EXAMPLES = listOf(
    "SDB 3×2.5m" to "SDB 3m par 2.5m hauteur 2.8m avec porte, faïence 30/60 beige brillant + motif + ciment colle",
    "Salon 5×4m" to "Salon 5m sur 4m dalle 60/60 beige + plinthes 8/60 + sacs de colle",
    "Cuisine 18 m²" to "Cuisine 18 m² faïence 30/60 blanc brillant + ciment colle"
)

@Composable
fun VoiceOrderAssistantDialog(
    products: List<TileProduct>,
    repository: AiOrderAssistantRepository = remember { PlaceholderAiOrderAssistantRepository() },
    onDismiss: () -> Unit,
    onAddItemsToCart: (List<AiSuggestedCartLine>) -> Unit
) {
    BackHandler { onDismiss() }

    val scope = rememberCoroutineScope()
    var promptText by remember { mutableStateOf("") }
    var voiceLocale by remember { mutableStateOf("fr-FR") }
    var isAnalyzing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var draftResult by remember { mutableStateOf<AiOrderDraftResult?>(null) }
    var editableLines by remember { mutableStateOf<List<AiSuggestedCartLine>>(emptyList()) }

    fun triggerAnalysis(input: String) {
        val cleaned = input.trim()
        if (cleaned.isEmpty() || isAnalyzing) return
        scope.launch {
            isAnalyzing = true
            errorMessage = null
            try {
                val result = repository.analyzeShowroomRequest(cleaned, products)
                draftResult = result
                editableLines = result.suggestedItems
            } catch (e: Exception) {
                errorMessage = e.localizedMessage ?: "Impossible d'analyser la demande."
            } finally {
                isAnalyzing = false
            }
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotBlank()) {
                promptText = spoken
                triggerAnalysis(spoken)
            }
        }
    }

    fun launchVoiceInput() {
        errorMessage = null
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, voiceLocale)
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                if (voiceLocale.startsWith("ar")) "تحدث الآن (الغرفة، المقاس، اللون...)"
                else "Dictez la commande (ex: SDB 3×2.5m faïence 30/60 beige...)"
            )
        }
        runCatching { voiceLauncher.launch(intent) }
            .onFailure {
                errorMessage = "La dictée vocale n'est pas disponible sur cet appareil — saisissez votre demande ci-dessous."
            }
    }

    val selectedLines = remember(editableLines) { editableLines.filter { it.included } }
    val selectedTotalDa = remember(selectedLines) {
        round(selectedLines.sumOf { it.lineTotalDa } * 100.0) / 100.0
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = true)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .fillMaxHeight(0.92f)
                    .imePadding()
                    .testTag("voice_order_assistant_dialog"),
                shape = RoundedCornerShape(20.dp),
                color = Slate950,
                border = BorderStroke(1.5.dp, Purple500.copy(alpha = 0.8f)),
                shadowElevation = 14.dp
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header
                    Surface(color = Navy950, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Purple950,
                                    border = BorderStroke(1.dp, Purple500)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = Purple300,
                                        modifier = Modifier.padding(7.dp).size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Assistant Commande & Surface IA",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Dictée vocale ou texte (FR / Darija / Arabe)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Slate400,
                                        maxLines = 1
                                    )
                                }
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("ai_assistant_close_btn")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Fermer", tint = Slate200)
                            }
                        }
                    }

                    // Body
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // In-app notice explaining Firebase requirement for live Gemini AI
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Amber950.copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, Amber500.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_firebase_notice_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = Amber300,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Mode aperçu — Les fonctions IA Gemini en direct nécessitent Firebase (Firebase AI Logic). Les calculs ci-dessous sont des réponses d'exemple.",
                                    style = MaterialTheme.typography.labelSmall.copy(lineHeight = 15.sp),
                                    color = Amber300,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        // Voice dictation bar + language switcher
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { launchVoiceInput() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("ai_voice_mic_btn"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Purple500,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(19.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (voiceLocale.startsWith("ar")) "Dicter (العربية / Darija)" else "Dicter la commande",
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Slate900,
                                border = BorderStroke(1.dp, Slate700)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (voiceLocale == "fr-FR") Cyan500 else Color.Transparent,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(9.dp))
                                            .clickable { voiceLocale = "fr-FR" }
                                            .testTag("ai_lang_fr_btn")
                                    ) {
                                        Text(
                                            text = "FR",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (voiceLocale == "fr-FR") OnGold else Slate400,
                                            fontWeight = FontWeight.Black,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (voiceLocale == "ar-DZ") Cyan500 else Color.Transparent,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(9.dp))
                                            .clickable { voiceLocale = "ar-DZ" }
                                            .testTag("ai_lang_ar_btn")
                                    ) {
                                        Text(
                                            text = "AR",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (voiceLocale == "ar-DZ") OnGold else Slate400,
                                            fontWeight = FontWeight.Black,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Prompt Text Input
                        OutlinedTextField(
                            value = promptText,
                            onValueChange = { promptText = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_order_prompt_input"),
                            label = { Text("Décrivez la pièce, le modèle ou les dimensions", color = Slate400) },
                            placeholder = {
                                Text(
                                    "Ex : SDB 3m×2.5m H 2.8m faïence 30/60 beige brillant + motif + colle...",
                                    color = Slate400.copy(alpha = 0.7f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Slate100,
                                unfocusedTextColor = Slate100,
                                focusedBorderColor = Cyan400,
                                unfocusedBorderColor = Slate700,
                                focusedContainerColor = Slate900,
                                unfocusedContainerColor = Slate900
                            )
                        )

                        // Quick Showroom Example Chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SHOWROOM_PROMPT_EXAMPLES.forEachIndexed { idx, (label, prompt) ->
                                Surface(
                                    onClick = {
                                        promptText = prompt
                                        triggerAnalysis(prompt)
                                    },
                                    shape = RoundedCornerShape(9.dp),
                                    color = Cyan950,
                                    border = BorderStroke(1.dp, Cyan500.copy(alpha = 0.65f)),
                                    modifier = Modifier.testTag("ai_example_chip_$idx")
                                ) {
                                    Text(
                                        text = "⚡ $label",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Cyan300,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        // Analyze CTA
                        Button(
                            onClick = { triggerAnalysis(promptText) },
                            enabled = promptText.isNotBlank() && !isAnalyzing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("ai_analyze_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Amber500,
                                contentColor = OnGold
                            )
                        ) {
                            if (isAnalyzing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = OnGold
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Préparation du brouillon...", fontWeight = FontWeight.Black)
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Calculer & Préparer le Panier", fontWeight = FontWeight.Black)
                            }
                        }

                        if (!errorMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Rose950,
                                border = BorderStroke(1.dp, Rose500)
                            ) {
                                Text(
                                    text = errorMessage!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Rose300,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        // Draft Result Preview
                        draftResult?.let { result ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Slate900,
                                border = BorderStroke(1.2.dp, Purple500.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ai_draft_result_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = result.detectedRoomSummary ?: "Brouillon de commande",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Cyan300,
                                            fontWeight = FontWeight.Black,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (result.isPlaceholderMode) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = Amber950,
                                                border = BorderStroke(1.dp, Amber400)
                                            ) {
                                                Text(
                                                    text = "EXEMPLE",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Amber300,
                                                    fontWeight = FontWeight.Black,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = result.summaryFr,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Slate200
                                    )

                                    HorizontalDivider(color = Slate800)

                                    editableLines.forEachIndexed { idx, line ->
                                        val isPieceLine = line.product.isSoldByPiece || isSoldByBag(line.product.name)
                                        val qtyValue = if (isPieceLine) line.pieces else line.cartons
                                        val unitText = when {
                                            isSoldByBag(line.product.name) -> "sac(s)"
                                            line.product.isSoldByPiece -> "pc(s)"
                                            else -> "crt (${formatM2(line.m2Total)} m²)"
                                        }
                                        val designation = remember(line.product) {
                                            formatProductDesignation(line.product)
                                        }
                                        val colorizedTitle = remember(designation) {
                                            buildColorizedDesignation(
                                                designation = designation,
                                                baseColor = Slate100,
                                                highlightEnabled = true
                                            )
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (line.included) Color(0xFF132036) else Slate950,
                                            border = BorderStroke(
                                                1.dp,
                                                if (line.included) Cyan500.copy(alpha = 0.5f) else Slate800
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("ai_draft_line_$idx")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Checkbox(
                                                    checked = line.included,
                                                    onCheckedChange = { checked ->
                                                        editableLines = editableLines.mapIndexed { i, item ->
                                                            if (i == idx) item.copy(included = checked) else item
                                                        }
                                                    },
                                                    colors = CheckboxDefaults.colors(
                                                        checkedColor = Emerald500,
                                                        checkmarkColor = OnDark
                                                    )
                                                )
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        text = line.roleLabel.uppercase(),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = BannerGold,
                                                        fontWeight = FontWeight.Black
                                                    )
                                                    Text(
                                                        text = colorizedTitle,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = Slate100,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = line.reason,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Slate400,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Text(
                                                            text = "$qtyValue $unitText",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = Cyan300,
                                                            fontWeight = FontWeight.Black
                                                        )
                                                        Text(
                                                            text = formatDa(line.lineTotalDa),
                                                            style = PosNumericTextStyle.copy(fontSize = 13.sp),
                                                            color = Emerald300
                                                        )
                                                    }
                                                }

                                                // Quick +/- quantity adjustment
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    IconButton(
                                                        onClick = {
                                                            editableLines = editableLines.mapIndexed { i, item ->
                                                                if (i != idx) item
                                                                else adjustSuggestedLineQty(item, -1)
                                                            }
                                                        },
                                                        modifier = Modifier.size(34.dp)
                                                    ) {
                                                        Icon(Icons.Default.Remove, contentDescription = "Diminuer", tint = Slate200, modifier = Modifier.size(16.dp))
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            editableLines = editableLines.mapIndexed { i, item ->
                                                                if (i != idx) item
                                                                else adjustSuggestedLineQty(item, +1)
                                                            }
                                                        },
                                                        modifier = Modifier.size(34.dp)
                                                    ) {
                                                        Icon(Icons.Default.Add, contentDescription = "Augmenter", tint = Cyan300, modifier = Modifier.size(16.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Pinned Bottom CTA Dock (always visible above system nav bar)
                    Surface(
                        color = Navy950,
                        border = BorderStroke(1.dp, Slate800),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Slate700),
                                contentPadding = PaddingValues(horizontal = 14.dp)
                            ) {
                                Text("Fermer", color = Slate200, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = {
                                    if (selectedLines.isNotEmpty()) {
                                        onAddItemsToCart(selectedLines)
                                    }
                                },
                                enabled = selectedLines.isNotEmpty(),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("ai_add_to_cart_btn"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Emerald500,
                                    contentColor = OnDark
                                )
                            ) {
                                Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (selectedLines.isEmpty()) {
                                        "Ajouter au Panier"
                                    } else {
                                        "Ajouter (${selectedLines.size}) • ${formatDa(selectedTotalDa)}"
                                    },
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun adjustSuggestedLineQty(line: AiSuggestedCartLine, delta: Int): AiSuggestedCartLine {
    val isPieceLine = line.product.isSoldByPiece || isSoldByBag(line.product.name)
    return if (isPieceLine) {
        val nextPcs = (line.pieces + delta).coerceAtLeast(1)
        line.copy(pieces = nextPcs)
    } else {
        val nextCartons = (line.cartons + delta).coerceAtLeast(1)
        val nextM2 = round(nextCartons * line.product.m2Carton.coerceAtLeast(0.01) * 100.0) / 100.0
        line.copy(cartons = nextCartons, m2Total = nextM2)
    }
}
