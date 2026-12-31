package com.chessanalyzer.pro.engine

import android.content.Context
import com.chessanalyzer.pro.chess.ChessPosition
import com.chessanalyzer.pro.chess.SanNotation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.concurrent.atomic.AtomicLong

/**
 * Manages the embedded offline Stockfish 19 native process using UCI over stdin/stdout.
 * Launched strictly from applicationInfo.nativeLibraryDir/libstockfish.so (W^X compliant).
 */
class StockfishEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val commandMutex = Mutex()
    private val generationCounter = AtomicLong(0L)

    @Volatile
    private var process: Process? = null
    @Volatile
    private var writer: BufferedWriter? = null
    @Volatile
    private var readerJob: Job? = null
    @Volatile
    private var currentPosition: ChessPosition? = null
    @Volatile
    private var activeGeneration: Long = 0L
    @Volatile
    private var isSearching: Boolean = false
    @Volatile
    private var engineName: String = "Stockfish 19"
    @Volatile
    private var configuredThreads: Int = defaultThreadCount()
    @Volatile
    private var configuredHashMb: Int = DEFAULT_HASH_MB

    private val uciOkChannel = Channel<Unit>(Channel.CONFLATED)
    private val readyOkChannel = Channel<Unit>(Channel.CONFLATED)
    private val bestMoveStoppedChannel = Channel<Unit>(Channel.CONFLATED)

    private val _status = MutableStateFlow<EngineStatus>(EngineStatus.Idle)
    val status: StateFlow<EngineStatus> = _status.asStateFlow()

    private val _analysis = MutableStateFlow(EngineAnalysis())
    val analysis: StateFlow<EngineAnalysis> = _analysis.asStateFlow()

    private fun resolveBinary(): File {
        return File(context.applicationInfo.nativeLibraryDir, BINARY_NAME)
    }

    fun isBinaryAvailable(): Boolean {
        val file = resolveBinary()
        return file.exists() && file.isFile
    }

    suspend fun ensureStarted(): Boolean = commandMutex.withLock {
        if (process?.isAlive == true && writer != null) {
            return true
        }

        val binary = resolveBinary()
        if (!binary.exists()) {
            _status.value = EngineStatus.Unavailable
            return false
        }

        if (!binary.canExecute()) {
            runCatching { binary.setExecutable(true, false) }
        }

        _status.value = EngineStatus.Starting
        try {
            stopProcessInternal()
            val proc = ProcessBuilder(binary.absolutePath)
                .redirectErrorStream(false)
                .start()

            process = proc
            writer = BufferedWriter(OutputStreamWriter(proc.outputStream, Charsets.UTF_8))
            drainChannels()

            startReaderLoop(proc)

            // Drain stderr silently so Stockfish never blocks on a full stderr pipe
            scope.launch {
                runCatching {
                    BufferedReader(InputStreamReader(proc.errorStream, Charsets.UTF_8)).use { err ->
                        while (isActive && err.readLine() != null) {
                            // discard stderr
                        }
                    }
                }
            }

            writeCommand("uci")
            val uciOk = withTimeoutOrNull(ENGINE_INIT_TIMEOUT_MS) {
                uciOkChannel.receive()
            }
            if (uciOk == null) {
                stopProcessInternal()
                _status.value = EngineStatus.Error("Stockfish UCI handshake timed out")
                return false
            }

            writeCommand("setoption name Threads value $configuredThreads")
            writeCommand("setoption name Hash value $configuredHashMb")
            writeCommand("setoption name MultiPV value 1")
            writeCommand("isready")

            val readyOk = withTimeoutOrNull(ENGINE_INIT_TIMEOUT_MS) {
                readyOkChannel.receive()
            }
            if (readyOk == null) {
                stopProcessInternal()
                _status.value = EngineStatus.Error("Stockfish did not become ready")
                return false
            }

            _status.value = EngineStatus.Ready
            return true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            stopProcessInternal()
            _status.value = EngineStatus.Error(e.message ?: "Failed to start Stockfish")
            return false
        }
    }

    fun analyzePosition(position: ChessPosition, targetDepth: Int, infinite: Boolean = false) {
        val gen = generationCounter.incrementAndGet()
        activeGeneration = gen
        currentPosition = position

        // Immediately clear stale best move / PV while keeping engine name
        _analysis.value = EngineAnalysis(
            fen = position.toFen(),
            engineName = engineName,
            isComplete = false
        )

        scope.launch {
            if (!ensureStarted()) return@launch
            if (activeGeneration != gen) return@launch

            commandMutex.withLock {
                if (activeGeneration != gen) return@withLock
                if (process?.isAlive != true) return@withLock

                try {
                    stopSearchLocked()
                    if (activeGeneration != gen) return@withLock

                    val fen = position.toFen()
                    writeCommand("position fen $fen")
                    val goCmd = if (infinite) {
                        "go infinite"
                    } else {
                        "go depth ${targetDepth.coerceIn(1, 40)}"
                    }
                    isSearching = true
                    _status.value = EngineStatus.Analyzing
                    writeCommand(goCmd)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    _status.value = EngineStatus.Error(e.message ?: "Engine command failed")
                }
            }
        }
    }

    fun stopAnalysis() {
        generationCounter.incrementAndGet()
        activeGeneration = generationCounter.get()
        scope.launch {
            commandMutex.withLock {
                if (process?.isAlive == true) {
                    stopSearchLocked()
                    if (_status.value == EngineStatus.Analyzing) {
                        _status.value = EngineStatus.Ready
                    }
                }
            }
        }
    }

    fun updateThreads(threads: Int) {
        val clamped = threads.coerceIn(1, MAX_THREADS)
        configuredThreads = clamped
        scope.launch {
            commandMutex.withLock {
                if (process?.isAlive == true) {
                    runCatching {
                        stopSearchLocked()
                        writeCommand("setoption name Threads value $clamped")
                        writeCommand("isready")
                        withTimeoutOrNull(3_000L) { readyOkChannel.receive() }
                    }
                }
            }
        }
    }

    private suspend fun stopSearchLocked() {
        drainChannels()
        if (isSearching) {
            runCatching { writeCommand("stop") }
            withTimeoutOrNull(1_500L) { bestMoveStoppedChannel.receive() }
            isSearching = false
        }
        runCatching { writeCommand("isready") }
        withTimeoutOrNull(2_000L) { readyOkChannel.receive() }
    }

    private fun startReaderLoop(proc: Process) {
        readerJob?.cancel()
        readerJob = scope.launch {
            try {
                BufferedReader(InputStreamReader(proc.inputStream, Charsets.UTF_8)).use { reader ->
                    while (isActive) {
                        val line = reader.readLine() ?: break
                        handleEngineLine(line)
                    }
                }
            } catch (_: Throwable) {
                // Process closed or terminated
            } finally {
                if (process === proc) {
                    isSearching = false
                    if (_status.value == EngineStatus.Analyzing || _status.value == EngineStatus.Ready) {
                        _status.value = EngineStatus.Idle
                    }
                }
            }
        }
    }

    private fun handleEngineLine(line: String) {
        val pos = currentPosition
        val sideToMove = pos?.sideToMove ?: com.chessanalyzer.pro.chess.PieceColor.WHITE
        val event = UciParser.parseLine(line, sideToMove) ?: return
        val gen = activeGeneration

        when (event) {
            is UciEvent.EngineIdName -> {
                engineName = event.name
                _analysis.value = _analysis.value.copy(engineName = event.name)
            }
            UciEvent.UciOk -> {
                uciOkChannel.trySend(Unit)
            }
            UciEvent.ReadyOk -> {
                readyOkChannel.trySend(Unit)
            }
            is UciEvent.Info -> {
                if (event.multiPv != 1) return
                if (pos == null || activeGeneration != gen) return
                if (_analysis.value.fen != pos.toFen()) return

                val pvFirstUci = event.pvMoves.firstOrNull()
                val pvSan = if (event.pvMoves.isNotEmpty()) {
                    SanNotation.uciLineToSan(pos, event.pvMoves, maxMoves = 8)
                } else {
                    _analysis.value.pvSan
                }
                val bestSan = pvFirstUci?.let { uci ->
                    pos.parseUci(uci)?.let { SanNotation.toSan(pos, it) }
                } ?: _analysis.value.bestMoveSan

                _analysis.value = _analysis.value.copy(
                    depth = event.depth,
                    selectiveDepth = event.selDepth,
                    score = event.score ?: _analysis.value.score,
                    bestMoveUci = pvFirstUci ?: _analysis.value.bestMoveUci,
                    bestMoveSan = bestSan,
                    pvUci = if (event.pvMoves.isNotEmpty()) event.pvMoves else _analysis.value.pvUci,
                    pvSan = pvSan,
                    nodes = event.nodes,
                    nps = event.nps,
                    engineName = engineName,
                    isComplete = false
                )
            }
            is UciEvent.BestMove -> {
                isSearching = false
                bestMoveStoppedChannel.trySend(Unit)
                if (pos == null || activeGeneration != gen) return
                if (_analysis.value.fen != pos.toFen()) return

                val bestUci = event.bestMoveUci ?: _analysis.value.bestMoveUci
                val bestSan = bestUci?.let { uci ->
                    pos.parseUci(uci)?.let { SanNotation.toSan(pos, it) }
                } ?: _analysis.value.bestMoveSan

                _analysis.value = _analysis.value.copy(
                    bestMoveUci = bestUci,
                    bestMoveSan = bestSan,
                    isComplete = true
                )
                if (_status.value == EngineStatus.Analyzing) {
                    _status.value = EngineStatus.Ready
                }
            }
        }
    }

    private suspend fun writeCommand(command: String) = withContext(Dispatchers.IO) {
        val w = writer ?: error("Stockfish writer is null")
        w.write(command)
        w.newLine()
        w.flush()
    }

    private fun drainChannels() {
        while (uciOkChannel.tryReceive().isSuccess) Unit
        while (readyOkChannel.tryReceive().isSuccess) Unit
        while (bestMoveStoppedChannel.tryReceive().isSuccess) Unit
    }

    private fun stopProcessInternal() {
        isSearching = false
        readerJob?.cancel()
        readerJob = null
        runCatching {
            writer?.apply {
                write("quit\n")
                flush()
                close()
            }
        }
        writer = null
        runCatching { process?.destroy() }
        process = null
    }

    fun shutdown() {
        stopProcessInternal()
        scope.cancel()
    }

    companion object {
        const val BINARY_NAME = "libstockfish.so"
        const val DEFAULT_HASH_MB = 64
        const val MAX_THREADS = 4
        private const val ENGINE_INIT_TIMEOUT_MS = 15_000L

        fun defaultThreadCount(): Int {
            val cores = Runtime.getRuntime().availableProcessors()
            return (cores / 2).coerceIn(1, 2)
        }
    }
}
