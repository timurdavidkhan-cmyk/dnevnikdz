package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.LiveStudyStatus
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.random.Random

private enum class ClassicGameKind(val title: String) {
    SNAKE("Змейка"),
    CHECKERS("Шашки"),
    CHESS("Шахматы")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GamesScreen(
    liveStatus: LiveStudyStatus,
    onBack: () -> Unit,
    onLessonActiveWarning: () -> Unit,
    onBoardWin: (gameKey: String) -> Unit,
    onSnakeHighScore: (score: Int) -> Unit
) {
    var selectedGame by remember { mutableStateOf(ClassicGameKind.SNAKE) }

    LaunchedEffect(liveStatus.isLessonActive) {
        if (liveStatus.isLessonActive) {
            onLessonActiveWarning()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Переменка: Игры") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box {
                        Image(
                            painter = painterResource(id = R.drawable.img_classic_games_1796614978492),
                            contentDescription = "Шахматы, шашки и змейка",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(126.dp)
                        )
                        Surface(
                            color = Color(0xFF132622).copy(alpha = 0.80f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "Честные правила: мат в шахматах, обязательные бои и дамки в шашках!",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                if (liveStatus.isLessonActive && liveStatus.currentLesson != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = "Идёт урок «${liveStatus.currentLesson.subject}»! Занимайся уроком, а не в телефоне сиди 😉",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ClassicGameKind.entries.forEach { kind ->
                        FilterChip(
                            selected = selectedGame == kind,
                            onClick = { selectedGame = kind },
                            label = { Text(kind.title) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("game_tab_${kind.name.lowercase()}")
                        )
                    }
                }

                when (selectedGame) {
                    ClassicGameKind.SNAKE -> SnakeMiniGame(onScoreUpdate = onSnakeHighScore)
                    ClassicGameKind.CHECKERS -> CheckersBoardGame(onHumanWon = { onBoardWin("checkers") })
                    ClassicGameKind.CHESS -> ChessGameBoard(onHumanWon = { onBoardWin("chess") })
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

private enum class SnakeDir { UP, DOWN, LEFT, RIGHT }
private data class GridPt(val x: Int, val y: Int)

private fun isOppositeDir(a: SnakeDir, b: SnakeDir): Boolean =
    (a == SnakeDir.UP && b == SnakeDir.DOWN) ||
        (a == SnakeDir.DOWN && b == SnakeDir.UP) ||
        (a == SnakeDir.LEFT && b == SnakeDir.RIGHT) ||
        (a == SnakeDir.RIGHT && b == SnakeDir.LEFT)

@Composable
private fun SnakeMiniGame(
    onScoreUpdate: (score: Int) -> Unit
) {
    val gridSize = 15
    var snake by remember { mutableStateOf(listOf(GridPt(7, 7), GridPt(6, 7), GridPt(5, 7))) }
    var currentDir by remember { mutableStateOf(SnakeDir.RIGHT) }
    val dirQueue = remember { mutableStateListOf<SnakeDir>() }
    var food by remember { mutableStateOf(GridPt(11, 7)) }
    var running by remember { mutableStateOf(false) }
    var gameOver by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }
    var bestScore by remember { mutableIntStateOf(0) }

    fun spawnFood(body: List<GridPt>): GridPt {
        val occupied = body.toSet()
        val candidates = mutableListOf<GridPt>()
        for (x in 0 until gridSize) {
            for (y in 0 until gridSize) {
                val p = GridPt(x, y)
                if (p !in occupied) candidates.add(p)
            }
        }
        return if (candidates.isEmpty()) GridPt(0, 0) else candidates[Random.nextInt(candidates.size)]
    }

    fun queueDirection(next: SnakeDir) {
        val lastPlanned = dirQueue.lastOrNull() ?: currentDir
        if (next != lastPlanned && !isOppositeDir(next, lastPlanned) && dirQueue.size < 2) {
            dirQueue.add(next)
        }
        if (!running && !gameOver) {
            running = true
        }
    }

    fun reset() {
        val initSnake = listOf(GridPt(7, 7), GridPt(6, 7), GridPt(5, 7))
        snake = initSnake
        currentDir = SnakeDir.RIGHT
        dirQueue.clear()
        food = spawnFood(initSnake)
        score = 0
        gameOver = false
        running = true
    }

    LaunchedEffect(running, gameOver) {
        while (running && !gameOver) {
            delay(165L)
            if (dirQueue.isNotEmpty()) {
                val nextDir = dirQueue.removeAt(0)
                if (!isOppositeDir(nextDir, currentDir)) {
                    currentDir = nextDir
                }
            }
            val head = snake.first()
            val next = when (currentDir) {
                SnakeDir.UP -> GridPt(head.x, head.y - 1)
                SnakeDir.DOWN -> GridPt(head.x, head.y + 1)
                SnakeDir.LEFT -> GridPt(head.x - 1, head.y)
                SnakeDir.RIGHT -> GridPt(head.x + 1, head.y)
            }
            val ate = next == food
            val collisionBody = if (ate) snake else snake.dropLast(1)
            if (next.x !in 0 until gridSize || next.y !in 0 until gridSize || next in collisionBody) {
                gameOver = true
                running = false
                if (score > bestScore) bestScore = score
                onScoreUpdate(score)
            } else {
                val newBody = if (ate) listOf(next) + snake else listOf(next) + snake.dropLast(1)
                snake = newBody
                if (ate) {
                    score += 10
                    if (score > bestScore) bestScore = score
                    if (score >= 50) onScoreUpdate(score)
                    food = spawnFood(newBody)
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Счёт: $score  •  Рекорд: $bestScore", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { if (gameOver) reset() else running = !running },
                    modifier = Modifier.testTag("snake_toggle_btn")
                ) {
                    Icon(
                        if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (gameOver) "Заново" else if (running) "Пауза" else "Старт")
                }
                IconButton(onClick = { reset() }, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Сбросить змейку")
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF132622))
                .border(2.dp, Color(0xFF2E6B5E), RoundedCornerShape(18.dp))
                .pointerInput(Unit) {
                    var dragX = 0f
                    var dragY = 0f
                    detectDragGestures(
                        onDragStart = { dragX = 0f; dragY = 0f },
                        onDrag = { _, dragAmount ->
                            dragX += dragAmount.x
                            dragY += dragAmount.y
                            if (abs(dragX) > 28f || abs(dragY) > 28f) {
                                if (abs(dragX) > abs(dragY)) {
                                    queueDirection(if (dragX > 0) SnakeDir.RIGHT else SnakeDir.LEFT)
                                } else {
                                    queueDirection(if (dragY > 0) SnakeDir.DOWN else SnakeDir.UP)
                                }
                                dragX = 0f
                                dragY = 0f
                            }
                        }
                    )
                }
                .padding(8.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cellW = size.width / gridSize
                val cellH = size.height / gridSize
                // Food
                drawCircle(
                    color = Color(0xFFF59E0B),
                    radius = (minOf(cellW, cellH) * 0.42f),
                    center = Offset(food.x * cellW + cellW / 2f, food.y * cellH + cellH / 2f)
                )
                snake.forEachIndexed { idx, p ->
                    drawRoundRect(
                        color = if (idx == 0) Color(0xFF34D399) else Color(0xFF10B981),
                        topLeft = Offset(p.x * cellW + 2f, p.y * cellH + 2f),
                        size = Size(cellW - 4f, cellH - 4f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                }
            }
            if (gameOver) {
                Surface(
                    color = Color.Black.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Text(
                        text = "Игра окончена • $score очков",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FilledTonalIconButton(
                onClick = { queueDirection(SnakeDir.UP) },
                modifier = Modifier.size(52.dp)
            ) {
                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Вверх")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                FilledTonalIconButton(
                    onClick = { queueDirection(SnakeDir.LEFT) },
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Влево")
                }
                FilledTonalIconButton(
                    onClick = { queueDirection(SnakeDir.DOWN) },
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Вниз")
                }
                FilledTonalIconButton(
                    onClick = { queueDirection(SnakeDir.RIGHT) },
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Вправо")
                }
            }
        }
    }
}

// --- Russian Checkers (Русские шашки) ---

private enum class CheckerSide { WHITE, BLACK }
private data class CheckerPiece(val side: CheckerSide, val king: Boolean = false)
private data class CheckerMove(
    val fr: Int,
    val fc: Int,
    val tr: Int,
    val tc: Int,
    val capR: Int? = null,
    val capC: Int? = null
)

private fun initialCheckersBoard(): List<List<CheckerPiece?>> = List(8) { r ->
    List(8) { c ->
        val isDark = (r + c) % 2 == 1
        when {
            isDark && r in 0..2 -> CheckerPiece(CheckerSide.BLACK)
            isDark && r in 5..7 -> CheckerPiece(CheckerSide.WHITE)
            else -> null
        }
    }
}

private fun checkerCapturesForPiece(board: List<List<CheckerPiece?>>, r: Int, c: Int): List<CheckerMove> {
    val piece = board[r][c] ?: return emptyList()
    val captures = mutableListOf<CheckerMove>()
    val diags = listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)

    if (!piece.king) {
        // Russian checkers: regular pieces capture both forward and backward
        diags.forEach { (dr, dc) ->
            val mr = r + dr
            val mc = c + dc
            val lr = r + 2 * dr
            val lc = c + 2 * dc
            if (lr in 0..7 && lc in 0..7) {
                val mid = board[mr][mc]
                if (mid != null && mid.side != piece.side && board[lr][lc] == null) {
                    captures.add(CheckerMove(r, c, lr, lc, mr, mc))
                }
            }
        }
    } else {
        // Flying King: slides along diagonal until opponent piece, can land on any free cell beyond it
        diags.forEach { (dr, dc) ->
            var nr = r + dr
            var nc = c + dc
            var foundEnemy: Pair<Int, Int>? = null
            while (nr in 0..7 && nc in 0..7) {
                val cell = board[nr][nc]
                if (foundEnemy == null) {
                    if (cell != null) {
                        if (cell.side == piece.side) break
                        foundEnemy = nr to nc
                    }
                } else {
                    if (cell != null) break
                    captures.add(CheckerMove(r, c, nr, nc, foundEnemy.first, foundEnemy.second))
                }
                nr += dr
                nc += dc
            }
        }
    }
    return captures
}

private fun checkerQuietMovesForPiece(board: List<List<CheckerPiece?>>, r: Int, c: Int): List<CheckerMove> {
    val piece = board[r][c] ?: return emptyList()
    val moves = mutableListOf<CheckerMove>()
    if (!piece.king) {
        val dirs = if (piece.side == CheckerSide.WHITE) listOf(-1 to -1, -1 to 1) else listOf(1 to -1, 1 to 1)
        dirs.forEach { (dr, dc) ->
            val nr = r + dr
            val nc = c + dc
            if (nr in 0..7 && nc in 0..7 && board[nr][nc] == null) {
                moves.add(CheckerMove(r, c, nr, nc))
            }
        }
    } else {
        listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1).forEach { (dr, dc) ->
            var nr = r + dr
            var nc = c + dc
            while (nr in 0..7 && nc in 0..7 && board[nr][nc] == null) {
                moves.add(CheckerMove(r, c, nr, nc))
                nr += dr
                nc += dc
            }
        }
    }
    return moves
}

private fun allCheckerMoves(
    board: List<List<CheckerPiece?>>,
    side: CheckerSide,
    forcedPiece: Pair<Int, Int>? = null
): List<CheckerMove> {
    if (forcedPiece != null) {
        return checkerCapturesForPiece(board, forcedPiece.first, forcedPiece.second)
    }
    val allCaptures = mutableListOf<CheckerMove>()
    val allQuiets = mutableListOf<CheckerMove>()
    for (r in 0..7) {
        for (c in 0..7) {
            if (board[r][c]?.side == side) {
                allCaptures.addAll(checkerCapturesForPiece(board, r, c))
                allQuiets.addAll(checkerQuietMovesForPiece(board, r, c))
            }
        }
    }
    // Mandatory capture rule!
    return allCaptures.ifEmpty { allQuiets }
}

private fun applyCheckerMove(board: List<List<CheckerPiece?>>, move: CheckerMove): List<List<CheckerPiece?>> {
    val piece = board[move.fr][move.fc] ?: return board
    val becomesKing = piece.king ||
        (piece.side == CheckerSide.WHITE && move.tr == 0) ||
        (piece.side == CheckerSide.BLACK && move.tr == 7)
    val moved = piece.copy(king = becomesKing)
    return board.mapIndexed { r, row ->
        row.mapIndexed { c, cell ->
            when {
                r == move.fr && c == move.fc -> null
                move.capR == r && move.capC == c -> null
                r == move.tr && c == move.tc -> moved
                else -> cell
            }
        }
    }
}

@Composable
private fun CheckersBoardGame(
    onHumanWon: () -> Unit
) {
    var board by remember { mutableStateOf(initialCheckersBoard()) }
    var turn by remember { mutableStateOf(CheckerSide.WHITE) }
    var forcedPiece by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var selected by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var vsBot by remember { mutableStateOf(true) }
    var winner by remember { mutableStateOf<CheckerSide?>(null) }

    val availableMoves = remember(board, turn, forcedPiece, winner) {
        if (winner != null) emptyList() else allCheckerMoves(board, turn, forcedPiece)
    }

    val legalMovesForSelected = remember(availableMoves, selected) {
        selected?.let { (sr, sc) ->
            availableMoves.filter { it.fr == sr && it.fc == sc }
        } ?: emptyList()
    }

    val mustCapture = remember(availableMoves) {
        availableMoves.any { it.capR != null }
    }

    fun executeMove(move: CheckerMove) {
        val next = applyCheckerMove(board, move)
        board = next
        val moreCaptures = if (move.capR != null) {
            checkerCapturesForPiece(next, move.tr, move.tc)
        } else {
            emptyList()
        }
        if (moreCaptures.isNotEmpty()) {
            forcedPiece = move.tr to move.tc
            selected = move.tr to move.tc
        } else {
            forcedPiece = null
            selected = null
            val nextTurn = if (turn == CheckerSide.WHITE) CheckerSide.BLACK else CheckerSide.WHITE
            val nextMoves = allCheckerMoves(next, nextTurn, null)
            if (nextMoves.isEmpty()) {
                winner = turn
                if (turn == CheckerSide.WHITE) onHumanWon()
            } else {
                turn = nextTurn
            }
        }
    }

    LaunchedEffect(turn, vsBot, winner, board, forcedPiece) {
        if (vsBot && turn == CheckerSide.BLACK && winner == null) {
            delay(360L)
            val botMoves = allCheckerMoves(board, CheckerSide.BLACK, forcedPiece)
            if (botMoves.isEmpty()) {
                winner = CheckerSide.WHITE
                onHumanWon()
            } else {
                val chosen = botMoves.maxByOrNull { m ->
                    val after = applyCheckerMove(board, m)
                    val chainBonus = if (m.capR != null && checkerCapturesForPiece(after, m.tr, m.tc).isNotEmpty()) 50 else 0
                    val capBonus = if (m.capR != null) 100 else 0
                    val promoBonus = if (m.tr == 7 && board[m.fr][m.fc]?.king == false) 40 else 0
                    capBonus + chainBonus + promoBonus + (4 - abs(m.tc - 3))
                } ?: botMoves.first()
                executeMove(chosen)
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(selected = vsBot, onClick = { vsBot = true }, label = { Text("Против бота") })
            FilterChip(selected = !vsBot, onClick = { vsBot = false }, label = { Text("2 игрока") })
            Spacer(modifier = Modifier.weight(1f))
            OutlinedButton(
                onClick = {
                    board = initialCheckersBoard()
                    turn = CheckerSide.WHITE
                    forcedPiece = null
                    selected = null
                    winner = null
                }
            ) { Text("Заново") }
        }

        Surface(
            color = if (winner != null || mustCapture) MaterialTheme.colorScheme.tertiaryContainer
            else MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            val text = when (winner) {
                CheckerSide.WHITE -> "Победа белых шашек! 🏆"
                CheckerSide.BLACK -> "Победа чёрных шашек!"
                null -> when {
                    vsBot && turn == CheckerSide.BLACK -> "Ход бота…"
                    forcedPiece != null -> "Серия боёв — продолжайте бить этой шашкой!"
                    mustCapture -> "Обязательный бой! Выберите шашку со взятием."
                    turn == CheckerSide.WHITE -> "Ход белых шашек"
                    else -> "Ход чёрных шашек"
                }
            }
            Text(text = text, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(10.dp))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .border(2.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
        ) {
            for (r in 0..7) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0..7) {
                        val isDark = (r + c) % 2 == 1
                        val piece = board[r][c]
                        val isSel = selected == (r to c)
                        val matchingMove = legalMovesForSelected.firstOrNull { it.tr == r && it.tc == c }
                        val canPickThisPiece = piece != null && piece.side == turn &&
                            availableMoves.any { it.fr == r && it.fc == c }
                        val bg = when {
                            isSel -> Color(0xFFFBBF24)
                            matchingMove != null -> Color(0xFFA7F3D0)
                            isDark -> Color(0xFF52796F)
                            else -> Color(0xFFF6EFE2)
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .background(bg)
                                .clickable(enabled = winner == null && (!vsBot || turn == CheckerSide.WHITE)) {
                                    if (matchingMove != null) {
                                        executeMove(matchingMove)
                                    } else if (canPickThisPiece) {
                                        if (forcedPiece == null) {
                                            selected = if (selected == (r to c)) null else (r to c)
                                        }
                                    } else if (forcedPiece == null) {
                                        selected = null
                                    }
                                }
                        ) {
                            if (piece != null) {
                                Surface(
                                    color = if (piece.side == CheckerSide.WHITE) Color(0xFFFFFBEB) else Color(0xFF1F2937),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .fillMaxSize(0.72f)
                                        .border(
                                            width = if (canPickThisPiece && mustCapture) 3.dp else 2.dp,
                                            color = when {
                                                piece.king -> Color(0xFFF59E0B)
                                                canPickThisPiece && mustCapture -> Color(0xFFEF4444)
                                                else -> Color(0xFF9CA3AF)
                                            },
                                            shape = CircleShape
                                        )
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (piece.king) {
                                            Text("♛", fontSize = 15.sp, color = Color(0xFFF59E0B))
                                        }
                                    }
                                }
                            } else if (matchingMove != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize(0.28f)
                                        .clip(CircleShape)
                                        .background(Color(0xFF1E3A34).copy(alpha = 0.55f))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
