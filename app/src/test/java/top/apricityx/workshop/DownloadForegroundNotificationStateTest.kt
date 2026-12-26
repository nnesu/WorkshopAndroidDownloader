package top.apricityx.workshop

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import top.apricityx.workshop.workshop.DownloadState

class DownloadForegroundNotificationStateTest {
    @Test
    fun snapshot_isInactive_whenNoQueuedOrRunningTasksRemain() {
        val state = DownloadCenterUiState(
            tasks = listOf(
                buildTask(id = "paused", status = DownloadCenterTaskStatus.Paused),
                buildTask(id = "success", status = DownloadCenterTaskStatus.Success),
            ),
        )

        val snapshot = state.toForegroundNotificationSnapshot()

        assertThat(snapshot.isActive).isFalse()
    }

    @Test
    fun snapshot_usesRunningTaskProgress_forForegroundNotification() {
        val state = DownloadCenterUiState(
            tasks = listOf(
                buildTask(
                    id = "running",
                    itemTitle = "Main Mod",
                    status = DownloadCenterTaskStatus.Running,
                    phase = DownloadState.Downloading,
                    progress = DownloadCenterProgressSnapshot(
                        writtenBytes = 512L,
                        totalBytes = 1024L,
                    ),
                ),
            ),
        )

        val snapshot = state.toForegroundNotificationSnapshot()

        assertThat(snapshot.isActive).isTrue()
        assertThat(snapshot.title).isEqualTo("Downloading in background")
        assertThat(snapshot.text).isEqualTo("Game / Main Mod")
        assertThat(snapshot.subText).isEqualTo("1 running")
        assertThat(snapshot.progressIndeterminate).isFalse()
        assertThat(snapshot.progress).isEqualTo(50)
        assertThat(snapshot.lines).containsExactly("Main Mod · Downloading · 50.0% · 512 B / 1.0 KB · Account Anonymous")
    }

    @Test
    fun snapshot_summarizesMultipleForegroundTasks_andIgnoresPausedOnes() {
        val state = DownloadCenterUiState(
            tasks = listOf(
                buildTask(
                    id = "queued",
                    itemTitle = "Queued Mod",
                    status = DownloadCenterTaskStatus.Queued,
                ),
                buildTask(
                    id = "running",
                    itemTitle = "Running Mod",
                    status = DownloadCenterTaskStatus.Running,
                    phase = DownloadState.Connecting,
                ),
                buildTask(
                    id = "paused",
                    itemTitle = "Paused Mod",
                    status = DownloadCenterTaskStatus.Paused,
                ),
            ),
        )

        val snapshot = state.toForegroundNotificationSnapshot()

        assertThat(snapshot.isActive).isTrue()
        assertThat(snapshot.title).isEqualTo("Downloading in background (2 tasks)")
        assertThat(snapshot.text).isEqualTo("Game / Running Mod")
        assertThat(snapshot.subText).isEqualTo("1 running · 1 queued")
        assertThat(snapshot.progressIndeterminate).isTrue()
        assertThat(snapshot.lines).containsExactly(
            "Running Mod · Connecting to content server · Account Anonymous",
            "Queued Mod · Queued, waiting to start · Account Anonymous",
        ).inOrder()
    }

    private fun buildTask(
        id: String,
        itemTitle: String = id,
        status: DownloadCenterTaskStatus,
        phase: DownloadState = DownloadState.Idle,
        progress: DownloadCenterProgressSnapshot = DownloadCenterProgressSnapshot(),
    ): DownloadCenterTaskUiState =
        DownloadCenterTaskUiState(
            id = id,
            appId = 646570u,
            publishedFileId = id.length.toULong(),
            gameTitle = "Game",
            itemTitle = itemTitle,
            status = status,
            phase = phase,
            progress = progress,
        )
}
