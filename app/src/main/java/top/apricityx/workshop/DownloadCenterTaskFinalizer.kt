package top.apricityx.workshop

import android.app.Application
import java.io.File
import top.apricityx.workshop.workshop.DownloadedFileInfo

class DownloadCenterTaskFinalizer(
    application: Application,
    private val publicExportManager: WorkshopPublicExportManager = WorkshopPublicExportManager(application),
    private val modLibraryRepository: ModLibraryRepository = ModLibraryRepository(application),
    private val previewImageCache: WorkshopPreviewImageCache = WorkshopPreviewImageCache(application),
) {
    suspend fun finalizeSuccessfulDownload(
        task: DownloadCenterTaskUiState,
        stagingDir: File,
        downloadedFiles: List<DownloadedFileInfo>,
        log: suspend (String) -> Unit,
    ): FinalizedDownloadArtifacts {
        log("Finalizing downloaded files. stagingDir=${stagingDir.absolutePath} files=${downloadedFiles.size}")
        val metadata = readWorkshopDownloadMetadata(stagingDir)
        val resolvedItemTitle = metadata?.title?.takeIf(String::isNotBlank) ?: task.itemTitle
        val version = resolveWorkshopModVersion(metadata)
        log("Metadata resolved. resolvedItemTitle=$resolvedItemTitle")
        val exportedFiles = publicExportManager.exportDownloadedFiles(
            gameTitle = task.gameTitle,
            itemTitle = resolvedItemTitle,
            versionId = version.versionId,
            stagingDir = stagingDir,
            files = downloadedFiles,
            log = log,
        )
        log("Public export completed. exportedFiles=${exportedFiles.size}")
        val previewImagePath = cachePreviewImage(
            task = task,
            previewImageUrl = metadata?.previewImageUrl,
            log = log,
        )
        log("Cover cache stage finished. previewImagePath=${previewImagePath ?: "<none>"}")
        syncModLibrary(
            task = task,
            itemTitle = resolvedItemTitle,
            description = metadata?.description.orEmpty(),
            version = version,
            previewImagePath = previewImagePath,
            previewImageUrl = metadata?.previewImageUrl.orEmpty(),
            exportedFiles = exportedFiles,
            log = log,
        )
        log("Mod library sync stage finished.")
        return FinalizedDownloadArtifacts(
            itemTitle = resolvedItemTitle,
            exportedFiles = exportedFiles,
        )
    }

    private suspend fun cachePreviewImage(
        task: DownloadCenterTaskUiState,
        previewImageUrl: String?,
        log: suspend (String) -> Unit,
    ): String? {
        log("Caching mod cover image. previewImageUrl=${previewImageUrl ?: "<none>"}")
        return runCatching {
            previewImageCache.cachePreviewImage(
                appId = task.appId,
                publishedFileId = task.publishedFileId,
                imageUrl = previewImageUrl,
            )
        }.fold(
            onSuccess = { path ->
                log("Mod cover cached. path=${path ?: "<none>"}")
                path
            },
            onFailure = { error ->
            log("Failed to cache mod cover: ${error.summary()}")
            null
            },
        )
    }

    private suspend fun syncModLibrary(
        task: DownloadCenterTaskUiState,
        itemTitle: String,
        description: String,
        version: WorkshopModVersion,
        previewImagePath: String?,
        previewImageUrl: String,
        exportedFiles: List<ExportedDownloadFile>,
        log: suspend (String) -> Unit,
    ) {
        log("Syncing mod library index. exportedFiles=${exportedFiles.size}")
        val result = runCatching {
            modLibraryRepository.upsertDownloadedMod(
                appId = task.appId,
                publishedFileId = task.publishedFileId,
                gameTitle = task.gameTitle,
                itemTitle = itemTitle,
                description = description,
                previewImagePath = previewImagePath,
                previewImageUrl = previewImageUrl,
                versionId = version.versionId,
                versionUpdatedAtMillis = version.updatedAtMillis,
                files = exportedFiles,
            )
        }
        if (result.isSuccess) {
            log("Mod library index updated.")
        } else {
            log("Failed to update mod library index: ${result.exceptionOrNull()?.summary() ?: "Unknown error"}")
        }
    }
}

data class FinalizedDownloadArtifacts(
    val itemTitle: String,
    val exportedFiles: List<ExportedDownloadFile>,
)

private fun Throwable.summary(): String =
    message ?: this::class.simpleName ?: "Unknown error"
