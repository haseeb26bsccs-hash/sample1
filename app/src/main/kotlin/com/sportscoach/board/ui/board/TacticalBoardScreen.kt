package com.sportscoach.board.ui.board

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.sportscoach.board.model.*
import com.sportscoach.board.ui.TacticalBoardState
import com.sportscoach.board.ui.theme.HardwoodTan
import com.sportscoach.board.ui.theme.SlateBoard
import com.sportscoach.board.ui.theme.TurfGreen
import com.sportscoach.board.ui.theme.TurfGreenAlt
import com.sportscoach.board.util.BoardImageExporter
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private val TacticalInkPalette = listOf(
    0xFFFFFFFFL, // White
    0xFFFBBF24L, // Gold
    0xFF38BDF8L, // Sky Blue
    0xFFF87171L, // Coral Red
    0xFF4ADE80L  // Neon Mint
)

@Composable
fun TacticalBoardScreen(
    boardState: TacticalBoardState,
    savedPlays: List<TacticalPlay>,
    onSelectSport: (SportType) -> Unit,
    onSelectTool: (DrawingToolType) -> Unit,
    onSelectColor: (Long) -> Unit,
    onAddStroke: (List<NormalizedPoint>) -> Unit,
    onEraseNear: (NormalizedPoint) -> Unit,
    onMoveToken: (String, Float, Float) -> Unit,
    onRemoveToken: (String) -> Unit,
    onAddToken: (TokenType) -> Unit,
    onUndoStroke: () -> Unit,
    onClearStrokes: () -> Unit,
    onApplyPreset: (String) -> Unit,
    onNewBlankBoard: () -> Unit,
    onSavePlay: (name: String, notes: String, saveAsNew: Boolean) -> Unit,
    onLoadPlay: (TacticalPlay) -> Unit,
    onDeletePlay: (String) -> Unit,
    currentPlaySnapshot: () -> TacticalPlay,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showPlaybookDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showPresetsMenu by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Top Playbook & Action Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalButton(
                onClick = { showPlaybookDialog = true },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    boardState.playName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(Modifier.width(6.dp))

            Box {
                OutlinedButton(
                    onClick = { showPresetsMenu = true },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.GridView, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Formations", style = MaterialTheme.typography.labelMedium)
                }
                DropdownMenu(
                    expanded = showPresetsMenu,
                    onDismissRequest = { showPresetsMenu = false }
                ) {
                    listOf("4-3-3", "4-4-2", "3-5-2", "5-Out", "2-3 Zone", "Agility Grid").forEach { preset ->
                        DropdownMenuItem(
                            text = { Text(preset) },
                            onClick = {
                                onApplyPreset(preset)
                                showPresetsMenu = false
                            }
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("New Blank Board") },
                        onClick = {
                            onNewBlankBoard()
                            showPresetsMenu = false
                        }
                    )
                }
            }

            Spacer(Modifier.width(6.dp))

            IconButton(
                onClick = { showSaveDialog = true },
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
            ) {
                Icon(
                    Icons.Rounded.Save,
                    contentDescription = "Save Play",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(Modifier.width(4.dp))

            IconButton(
                onClick = {
                    runCatching {
                        BoardImageExporter.exportAndSharePlay(context, currentPlaySnapshot())
                    }.onFailure {
                        Toast.makeText(context, "Unable to export board image", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Icon(
                    Icons.Rounded.Share,
                    contentDescription = "Share Play PNG",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Sport Field Switcher + Quick Hint
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SportType.entries.forEach { sport ->
                FilterChip(
                    selected = boardState.sport == sport,
                    onClick = { onSelectSport(sport) },
                    label = { Text(sport.label, style = MaterialTheme.typography.labelMedium) }
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                when (boardState.selectedTool) {
                    DrawingToolType.MOVE -> "Drag tokens"
                    DrawingToolType.ERASER -> "Tap ink/token"
                    else -> "Draw on field"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Interactive Pitch / Court Canvas
        InteractiveTacticalCanvas(
            boardState = boardState,
            onAddStroke = onAddStroke,
            onEraseNear = onEraseNear,
            onMoveToken = onMoveToken,
            onRemoveToken = onRemoveToken,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        // Bottom Tactical Tool Dock
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Tool Selector + Ink Colors
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(DrawingToolType.entries) { tool ->
                        val selected = boardState.selectedTool == tool
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectTool(tool) },
                            label = { Text(tool.label, style = MaterialTheme.typography.labelMedium) },
                            leadingIcon = {
                                Icon(
                                    imageVector = when (tool) {
                                        DrawingToolType.MOVE -> Icons.Rounded.OpenWith
                                        DrawingToolType.PEN -> Icons.Rounded.Draw
                                        DrawingToolType.ARROW -> Icons.Rounded.ArrowOutward
                                        DrawingToolType.DASHED -> Icons.Rounded.MoreHoriz
                                        DrawingToolType.ERASER -> Icons.Rounded.AutoFixOff
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Color Swatches
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TacticalInkPalette.forEach { hex ->
                            val isSelected = boardState.selectedColorHex == hex
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.DarkGray,
                                        shape = CircleShape
                                    )
                                    .clickable { onSelectColor(hex) }
                            )
                        }
                    }

                    // Token Spawners & Canvas Actions
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SmallTokenAddChip("+Home", Color(0xFF0284C7)) {
                            onAddToken(TokenType.HOME_PLAYER)
                        }
                        SmallTokenAddChip("+Away", Color(0xFFDC2626)) {
                            onAddToken(TokenType.AWAY_PLAYER)
                        }
                        SmallTokenAddChip("+Ball", Color(0xFF334155)) {
                            onAddToken(TokenType.BALL)
                        }
                        SmallTokenAddChip("+Cone", Color(0xFFF97316)) {
                            onAddToken(TokenType.CONE)
                        }
                        IconButton(onClick = onUndoStroke, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo Stroke", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onClearStrokes, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.LayersClear, contentDescription = "Clear Drawings", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showPlaybookDialog) {
        PlaybookDialog(
            savedPlays = savedPlays,
            activePlayId = boardState.activePlayId,
            onDismiss = { showPlaybookDialog = false },
            onSelectPlay = { play ->
                onLoadPlay(play)
                showPlaybookDialog = false
            },
            onDeletePlay = onDeletePlay,
            onNewPlay = {
                onNewBlankBoard()
                showPlaybookDialog = false
            }
        )
    }

    if (showSaveDialog) {
        SavePlayDialog(
            initialName = boardState.playName,
            initialNotes = boardState.notes,
            hasExistingId = boardState.activePlayId != null,
            onDismiss = { showSaveDialog = false },
            onSave = { name, notes, asCopy ->
                onSavePlay(name, notes, asCopy)
                showSaveDialog = false
                Toast.makeText(context, "Saved '$name' to Playbook", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
private fun SmallTokenAddChip(
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = tint,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            label,
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun InteractiveTacticalCanvas(
    boardState: TacticalBoardState,
    onAddStroke: (List<NormalizedPoint>) -> Unit,
    onEraseNear: (NormalizedPoint) -> Unit,
    onMoveToken: (String, Float, Float) -> Unit,
    onRemoveToken: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    val activeDragPoints = remember { mutableStateListOf<NormalizedPoint>() }
    var draggingTokenId by remember { mutableStateOf<String?>(null) }

    val latestState by rememberUpdatedState(boardState)
    val latestOnAddStroke by rememberUpdatedState(onAddStroke)
    val latestOnEraseNear by rememberUpdatedState(onEraseNear)
    val latestOnMoveToken by rememberUpdatedState(onMoveToken)
    val latestOnRemoveToken by rememberUpdatedState(onRemoveToken)

    fun toNormalized(offset: Offset): NormalizedPoint {
        val w = canvasSize.width.coerceAtLeast(1).toFloat()
        val h = canvasSize.height.coerceAtLeast(1).toFloat()
        return NormalizedPoint(
            x = (offset.x / w).coerceIn(0f, 1f),
            y = (offset.y / h).coerceIn(0f, 1f)
        )
    }

    fun findNearestToken(pt: NormalizedPoint, maxDist: Float = 0.08f): BoardToken? {
        return latestState.tokens.minByOrNull { tok ->
            hypot((tok.x - pt.x).toDouble(), (tok.y - pt.y).toDouble())
        }?.takeIf { tok ->
            hypot((tok.x - pt.x).toDouble(), (tok.y - pt.y).toDouble()) <= maxDist
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .border(2.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .onSizeChanged { canvasSize = it }
            .pointerInput(Unit) {
                detectTapGestures { tapOffset ->
                    if (latestState.selectedTool == DrawingToolType.ERASER) {
                        val pt = toNormalized(tapOffset)
                        val nearToken = findNearestToken(pt, maxDist = 0.06f)
                        if (nearToken != null) {
                            latestOnRemoveToken(nearToken.id)
                        } else {
                            latestOnEraseNear(pt)
                        }
                    }
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { startOffset ->
                        val norm = toNormalized(startOffset)
                        when (latestState.selectedTool) {
                            DrawingToolType.MOVE -> {
                                draggingTokenId = findNearestToken(norm)?.id
                            }
                            DrawingToolType.ERASER -> {
                                latestOnEraseNear(norm)
                            }
                            else -> {
                                activeDragPoints.clear()
                                activeDragPoints.add(norm)
                            }
                        }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val norm = toNormalized(change.position)
                        when (latestState.selectedTool) {
                            DrawingToolType.MOVE -> {
                                draggingTokenId?.let { id ->
                                    latestOnMoveToken(id, norm.x, norm.y)
                                }
                            }
                            DrawingToolType.ERASER -> {
                                latestOnEraseNear(norm)
                            }
                            else -> {
                                activeDragPoints.add(norm)
                            }
                        }
                    },
                    onDragEnd = {
                        if (latestState.selectedTool != DrawingToolType.MOVE &&
                            latestState.selectedTool != DrawingToolType.ERASER &&
                            activeDragPoints.size >= 2
                        ) {
                            latestOnAddStroke(activeDragPoints.toList())
                        }
                        activeDragPoints.clear()
                        draggingTokenId = null
                    },
                    onDragCancel = {
                        activeDragPoints.clear()
                        draggingTokenId = null
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawPitchOrCourt(boardState.sport)

            // Draw saved strokes
            boardState.strokes.forEach { stroke ->
                drawTacticalStroke(stroke)
            }

            // Draw live active stroke
            if (activeDragPoints.size >= 2) {
                val previewPoints = if (boardState.selectedTool == DrawingToolType.ARROW) {
                    listOf(activeDragPoints.first(), activeDragPoints.last())
                } else {
                    activeDragPoints.toList()
                }
                drawTacticalStroke(
                    TacticalStroke(
                        id = "preview",
                        tool = boardState.selectedTool,
                        colorHex = boardState.selectedColorHex,
                        strokeWidth = 7f,
                        points = previewPoints
                    )
                )
            }

            // Draw tokens
            boardState.tokens.forEach { token ->
                drawBoardToken(token, isDragging = token.id == draggingTokenId)
            }
        }
    }
}

private fun DrawScope.drawPitchOrCourt(sport: SportType) {
    val w = size.width
    val h = size.height
    val pad = 20f
    val lineColor = Color.White.copy(alpha = 0.82f)
    val lineStroke = Stroke(width = 3.5f)

    when (sport) {
        SportType.SOCCER -> {
            drawRect(TurfGreen)
            val stripes = 8
            val stripeH = (h - pad * 2) / stripes
            for (i in 0 until stripes step 2) {
                drawRect(
                    color = TurfGreenAlt,
                    topLeft = Offset(pad, pad + i * stripeH),
                    size = Size(w - pad * 2, stripeH)
                )
            }
            drawRect(lineColor, topLeft = Offset(pad, pad), size = Size(w - pad * 2, h - pad * 2), style = lineStroke)
            drawLine(lineColor, Offset(pad, h / 2f), Offset(w - pad, h / 2f), strokeWidth = 3.5f)
            drawCircle(lineColor, radius = w * 0.14f, center = Offset(w / 2f, h / 2f), style = lineStroke)
            drawCircle(lineColor, radius = 5f, center = Offset(w / 2f, h / 2f))

            val boxW = w * 0.48f
            val boxH = h * 0.14f
            drawRect(lineColor, Offset((w - boxW) / 2f, pad), Size(boxW, boxH), style = lineStroke)
            drawRect(lineColor, Offset((w - boxW) / 2f, h - pad - boxH), Size(boxW, boxH), style = lineStroke)

            val goalW = w * 0.24f
            val goalH = h * 0.055f
            drawRect(lineColor, Offset((w - goalW) / 2f, pad), Size(goalW, goalH), style = lineStroke)
            drawRect(lineColor, Offset((w - goalW) / 2f, h - pad - goalH), Size(goalW, goalH), style = lineStroke)
        }
        SportType.BASKETBALL -> {
            drawRect(HardwoodTan)
            drawRect(lineColor, Offset(pad, pad), Size(w - pad * 2, h - pad * 2), style = lineStroke)
            drawLine(lineColor, Offset(pad, h / 2f), Offset(w - pad, h / 2f), strokeWidth = 3.5f)
            drawCircle(lineColor, radius = w * 0.14f, center = Offset(w / 2f, h / 2f), style = lineStroke)

            val keyW = w * 0.28f
            val keyH = h * 0.18f
            drawRect(lineColor, Offset((w - keyW) / 2f, pad), Size(keyW, keyH), style = lineStroke)
            drawRect(lineColor, Offset((w - keyW) / 2f, h - pad - keyH), Size(keyW, keyH), style = lineStroke)

            drawArc(
                color = lineColor,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(w * 0.12f, pad - h * 0.12f),
                size = Size(w * 0.76f, h * 0.36f),
                style = lineStroke
            )
            drawArc(
                color = lineColor,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(w * 0.12f, h - pad - h * 0.24f),
                size = Size(w * 0.76f, h * 0.36f),
                style = lineStroke
            )
        }
        SportType.CONDITIONING -> {
            drawRect(SlateBoard)
            val gridColor = Color.White.copy(alpha = 0.2f)
            val cols = 6
            val rows = 8
            for (i in 0..cols) {
                val x = pad + i * (w - pad * 2) / cols
                drawLine(gridColor, Offset(x, pad), Offset(x, h - pad), strokeWidth = 2f)
            }
            for (j in 0..rows) {
                val y = pad + j * (h - pad * 2) / rows
                drawLine(gridColor, Offset(pad, y), Offset(w - pad, y), strokeWidth = 2f)
            }
            drawRect(lineColor, Offset(pad, pad), Size(w - pad * 2, h - pad * 2), style = lineStroke)
        }
    }
}

private fun DrawScope.drawTacticalStroke(stroke: TacticalStroke) {
    if (stroke.points.size < 2) return
    val w = size.width
    val h = size.height
    val color = Color(stroke.colorHex)
    val path = Path().apply {
        val first = stroke.points.first()
        moveTo(first.x * w, first.y * h)
        for (i in 1 until stroke.points.size) {
            val pt = stroke.points[i]
            lineTo(pt.x * w, pt.y * h)
        }
    }
    val effect = if (stroke.tool == DrawingToolType.DASHED) {
        PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f)
    } else null

    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = stroke.strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
            pathEffect = effect
        )
    )

    if (stroke.tool == DrawingToolType.ARROW) {
        val start = stroke.points[stroke.points.size - 2]
        val end = stroke.points.last()
        val sx = start.x * w
        val sy = start.y * h
        val ex = end.x * w
        val ey = end.y * h
        val angle = atan2((ey - sy).toDouble(), (ex - sx).toDouble())
        val headLen = 24.0
        val spread = Math.toRadians(28.0)

        val p1 = Offset((ex - headLen * cos(angle - spread)).toFloat(), (ey - headLen * sin(angle - spread)).toFloat())
        val p2 = Offset((ex - headLen * cos(angle + spread)).toFloat(), (ey - headLen * sin(angle + spread)).toFloat())

        drawLine(color, Offset(ex, ey), p1, strokeWidth = stroke.strokeWidth, cap = StrokeCap.Round)
        drawLine(color, Offset(ex, ey), p2, strokeWidth = stroke.strokeWidth, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawBoardToken(token: BoardToken, isDragging: Boolean) {
    val cx = token.x * size.width
    val cy = token.y * size.height
    val scale = if (isDragging) 1.18f else 1f

    when (token.type) {
        TokenType.HOME_PLAYER, TokenType.AWAY_PLAYER -> {
            val r = 24f * scale
            val fill = if (token.type == TokenType.HOME_PLAYER) Color(0xFF0284C7) else Color(0xFFDC2626)
            drawCircle(fill, radius = r, center = Offset(cx, cy))
            drawCircle(Color.White, radius = r, center = Offset(cx, cy), style = Stroke(width = 3.5f))

            drawContext.canvas.nativeCanvas.apply {
                val paint = android.graphics.Paint().apply {
                    color = android.graphics.Color.WHITE
                    textSize = 24f * scale
                    textAlign = android.graphics.Paint.Align.CENTER
                    isFakeBoldText = true
                    isAntiAlias = true
                }
                drawText(token.label, cx, cy + 8f * scale, paint)
            }
        }
        TokenType.BALL -> {
            val r = 15f * scale
            drawCircle(Color.White, radius = r, center = Offset(cx, cy))
            drawCircle(Color.Black, radius = r, center = Offset(cx, cy), style = Stroke(width = 3.5f))
            drawCircle(Color.Black, radius = 5f * scale, center = Offset(cx, cy))
        }
        TokenType.CONE -> {
            val half = 16f * scale
            val path = Path().apply {
                moveTo(cx, cy - half)
                lineTo(cx - half, cy + half)
                lineTo(cx + half, cy + half)
                close()
            }
            drawPath(path, Color(0xFFF97316))
            drawPath(path, Color.White, style = Stroke(width = 2.5f))
        }
    }
}

@Composable
private fun PlaybookDialog(
    savedPlays: List<TacticalPlay>,
    activePlayId: String?,
    onDismiss: () -> Unit,
    onSelectPlay: (TacticalPlay) -> Unit,
    onDeletePlay: (String) -> Unit,
    onNewPlay: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tactical Playbook", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (savedPlays.isEmpty()) {
                    Text("No saved plays yet. Draw a play and tap Save!")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(savedPlays, key = { it.id }) { play ->
                            val isCurrent = play.id == activePlayId
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isCurrent) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectPlay(play) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            play.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "${play.sport.label} · ${play.tokens.size} markers · ${play.strokes.size} strokes",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (play.notes.isNotBlank()) {
                                            Text(
                                                play.notes,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onDeletePlay(play.id) }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete Play",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onNewPlay) {
                Text("New Blank Board")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun SavePlayDialog(
    initialName: String,
    initialNotes: String,
    hasExistingId: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, notes: String, asCopy: Boolean) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var notes by remember { mutableStateOf(initialNotes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save Tactical Play", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Play Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Coaching Keys & Movement Notes") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (hasExistingId) {
                    TextButton(onClick = { onSave(name, notes, true) }) {
                        Text("Save Copy")
                    }
                }
                Button(onClick = { onSave(name, notes, false) }) {
                    Text("Save")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
