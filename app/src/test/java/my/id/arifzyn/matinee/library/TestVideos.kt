package my.id.arifzyn.matinee.library

import my.id.arifzyn.matinee.library.data.Video

fun video(
    id: Long,
    fileName: String = "Video $id.mp4",
    folder: String = "Kamera",
    size: Long = 1_000_000,
    duration: Long? = 60_000,
    date: Long = id,
) = Video(
    id = id,
    fileName = fileName,
    folderId = folder.lowercase(),
    folderName = folder,
    sizeBytes = size,
    durationMs = duration,
    width = 1920,
    height = 1080,
    dateAddedSeconds = date,
    mimeType = "video/mp4",
)
