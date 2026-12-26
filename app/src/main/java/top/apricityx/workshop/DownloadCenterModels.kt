package top.apricityx.workshop

import java.text.DecimalFormat
import kotlinx.serialization.Serializable
import top.apricityx.workshop.workshop.DownloadState

@Serializable
enum class DownloadCenterTaskStatus {
    Queued,
    Running,
    Paused,
    Success,
    Failed,
}

@Serializable
data class DownloadCenterProgressSnapshot(
    val writtenBytes: Long = 0L,
    val totalBytes: Long? = null,
    val completedChunks: Int = 0,
    val totalChunks: Int? = null,
    val completedFiles: Int = 0,
    val totalFiles: Int? = null,
    val speedBytesPerSecond: Long? = null,
)

@Serializable
data class DownloadCenterTaskUiState(
    val id: String,
    val appId: UInt,
    val publishedFileId: ULong,
    val gameTitle: String,
    val itemTitle: String,
    val boundAccountId: String? = null,
    val boundAccountName: String = "Anonymous",
    val status: DownloadCenterTaskStatus = DownloadCenterTaskStatus.Queued,
    val phase: DownloadState = DownloadState.Idle,
    val logs: List<String> = emptyList(),
    val files: List<ExportedDownloadFile> = emptyList(),
    val progress: DownloadCenterProgressSnapshot = DownloadCenterProgressSnapshot(),
    val errorMessage: String? = null,
    val enqueuedAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = enqueuedAtMillis,
) {
    val title: String
        get() = "$gameTitle / $itemTitle"
}

data class DownloadCenterUiState(
    val tasks: List<DownloadCenterTaskUiState> = emptyList(),
) {
    val displayTasks: List<DownloadCenterTaskUiState>
        get() = tasks.sortedWith(
            compareBy<DownloadCenterTaskUiState> { it.status.sortOrder() }
                .thenByDescending(DownloadCenterTaskUiState::displayOrderTimestamp)
                .thenByDescending(DownloadCenterTaskUiState::enqueuedAtMillis)
                .thenByDescending(DownloadCenterTaskUiState::updatedAtMillis),
        )

    val queuedCount: Int
        get() = tasks.count { it.status == DownloadCenterTaskStatus.Queued }

    val runningCount: Int
        get() = tasks.count { it.status == DownloadCenterTaskStatus.Running }

    val pausedCount: Int
        get() = tasks.count { it.status == DownloadCenterTaskStatus.Paused }

    val finishedCount: Int
        get() = tasks.count { it.status == DownloadCenterTaskStatus.Success || it.status == DownloadCenterTaskStatus.Failed }

    val activeCount: Int
        get() = queuedCount + runningCount

    val activeTasks: List<DownloadCenterTaskUiState>
        get() = displayTasks.filter {
            it.status == DownloadCenterTaskStatus.Running ||
                it.status == DownloadCenterTaskStatus.Queued ||
                it.status == DownloadCenterTaskStatus.Paused
        }

    val historyTasks: List<DownloadCenterTaskUiState>
        get() = displayTasks.filter {
            it.status == DownloadCenterTaskStatus.Success ||
                it.status == DownloadCenterTaskStatus.Failed
        }
}

fun DownloadCenterTaskUiState.canPause(): Boolean =
    status == DownloadCenterTaskStatus.Queued || status == DownloadCenterTaskStatus.Running

fun DownloadCenterTaskUiState.canResume(): Boolean =
    status == DownloadCenterTaskStatus.Paused || status == DownloadCenterTaskStatus.Failed

fun DownloadCenterTaskUiState.resumeActionLabel(): String =
    when (status) {
        DownloadCenterTaskStatus.Failed -> "Retry Download"
        DownloadCenterTaskStatus.Paused -> "Resume Download"
        else -> "Resume Download"
    }

fun DownloadCenterTaskUiState.removeActionLabel(): String =
    when (status) {
        DownloadCenterTaskStatus.Queued,
        DownloadCenterTaskStatus.Running,
        DownloadCenterTaskStatus.Paused,
        -> "Cancel Task"

        DownloadCenterTaskStatus.Success,
        DownloadCenterTaskStatus.Failed,
        -> "Delete Task"
    }

fun DownloadCenterTaskUiState.hasDeterminateProgress(): Boolean =
    status == DownloadCenterTaskStatus.Success ||
        progress.totalBytes != null ||
        progress.totalChunks != null ||
        progress.totalFiles != null

fun DownloadCenterTaskUiState.shouldAnimateProgress(): Boolean =
    status == DownloadCenterTaskStatus.Running && !hasDeterminateProgress()

fun DownloadCenterTaskUiState.progressFraction(): Float =
    when (status) {
        DownloadCenterTaskStatus.Queued -> 0f
        DownloadCenterTaskStatus.Success -> 1f
        DownloadCenterTaskStatus.Running,
        DownloadCenterTaskStatus.Paused,
        DownloadCenterTaskStatus.Failed,
        -> progress.fraction ?: 0f
    }

fun DownloadCenterTaskUiState.summaryText(): String =
    when (status) {
        DownloadCenterTaskStatus.Queued -> "Queued, waiting to start · Account $boundAccountName"
        DownloadCenterTaskStatus.Running -> listOfNotNull(
            phase.displayName(),
            progress.percentText(),
            progress.bytesText(),
            "Account $boundAccountName",
        ).joinToString(" · ").ifBlank { "Downloading" }

        DownloadCenterTaskStatus.Paused -> listOfNotNull(
            "Paused",
            progress.percentText(),
            progress.bytesText(),
            "Account $boundAccountName",
        ).joinToString(" · ").ifBlank { "Paused, ready to resume" }

        DownloadCenterTaskStatus.Success -> "Completed, view files in Mod Library · Account $boundAccountName"
        DownloadCenterTaskStatus.Failed -> listOfNotNull(errorMessage ?: "Download failed, tap to retry", "Account $boundAccountName").joinToString(" · ")
    }

fun DownloadCenterTaskUiState.statusLabel(): String =
    status.displayName()

fun DownloadCenterTaskUiState.phaseLabel(): String =
    phase.displayName()

fun DownloadCenterTaskUiState.progressDetails(): List<String> =
    buildList {
        progress.percentText()?.let { add("Progress $it") }
        progress.bytesText()?.let { add("Data $it") }
        progress.chunkText()?.let { add("Chunks $it") }
        progress.fileText()?.let { add("Files $it") }
        progress.speedText()?.let { add("Speed $it") }
    }

private val DownloadCenterProgressSnapshot.fraction: Float?
    get() = when {
        totalBytes != null && totalBytes > 0L -> (writtenBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
        totalChunks != null && totalChunks > 0 -> (completedChunks.toFloat() / totalChunks.toFloat()).coerceIn(0f, 1f)
        totalFiles != null && totalFiles > 0 -> (completedFiles.toFloat() / totalFiles.toFloat()).coerceIn(0f, 1f)
        else -> null
    }

private fun DownloadCenterProgressSnapshot.percentText(): String? =
    fraction?.let { value ->
        "${DecimalFormat("0.0").format(value * 100f)}%"
    }

private fun DownloadCenterProgressSnapshot.bytesText(): String? =
    when {
        writtenBytes > 0L && totalBytes != null && totalBytes > 0L ->
            "${formatBinaryFileSize(writtenBytes)} / ${formatBinaryFileSize(totalBytes)}"

        writtenBytes > 0L -> formatBinaryFileSize(writtenBytes)
        totalBytes != null && totalBytes > 0L -> "0 B / ${formatBinaryFileSize(totalBytes)}"
        else -> null
    }

private fun DownloadCenterProgressSnapshot.chunkText(): String? =
    totalChunks?.let { total -> "${completedChunks.coerceAtMost(total)} / $total" }

private fun DownloadCenterProgressSnapshot.fileText(): String? =
    totalFiles?.let { total -> "${completedFiles.coerceAtMost(total)} / $total" }

private fun DownloadCenterProgressSnapshot.speedText(): String? =
    speedBytesPerSecond?.takeIf { it > 0L }?.let { speed ->
        "${formatBinaryFileSize(speed)}/s"
    }

private fun DownloadState.displayName(): String =
    when (this) {
        DownloadState.Idle -> "Waiting"
        DownloadState.Resolving -> "Resolving metadata"
        DownloadState.Connecting -> "Connecting to content server"
        DownloadState.Downloading -> "Downloading"
        DownloadState.Paused -> "Paused"
        DownloadState.Success -> "Completed"
        DownloadState.Failed -> "Failed"
    }

fun DownloadCenterTaskStatus.displayName(): String =
    when (this) {
        DownloadCenterTaskStatus.Queued -> "Queued"
        DownloadCenterTaskStatus.Running -> "Downloading"
        DownloadCenterTaskStatus.Paused -> "Paused"
        DownloadCenterTaskStatus.Success -> "Completed"
        DownloadCenterTaskStatus.Failed -> "Failed"
    }

private fun DownloadCenterTaskStatus.sortOrder(): Int =
    when (this) {
        DownloadCenterTaskStatus.Running -> 0
        DownloadCenterTaskStatus.Queued -> 1
        DownloadCenterTaskStatus.Paused -> 2
        DownloadCenterTaskStatus.Failed -> 3
        DownloadCenterTaskStatus.Success -> 4
    }

private fun DownloadCenterTaskUiState.displayOrderTimestamp(): Long =
    when (status) {
        DownloadCenterTaskStatus.Running,
        DownloadCenterTaskStatus.Queued,
        DownloadCenterTaskStatus.Paused,
        -> enqueuedAtMillis

        DownloadCenterTaskStatus.Success,
        DownloadCenterTaskStatus.Failed,
        -> updatedAtMillis
    }
