package org.acme

import io.quarkus.logging.Log
import jakarta.inject.Inject
import jakarta.ws.rs.*
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import org.jboss.logging.Logger
import org.jboss.resteasy.reactive.RestForm
import java.io.InputStream

@Path("/api/files")
@Produces(MediaType.APPLICATION_JSON)
class FileUploadResource {

    companion object {
        private val log = Logger.getLogger(FileUploadResource::class.java)
    }

    @Inject
    lateinit var blobStorageService: BlobStorageService

    @POST
    @Path("/upload")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    fun uploadFile(
        @RestForm("fileBinary") fileBinary: InputStream,
        @RestForm("fileName") fileName: String
    ): Response {
        return try {
            if (fileName.isEmpty()) {
                log.error("Filename parameter is required")
                return Response.status(Response.Status.BAD_REQUEST)
                    .entity(mapOf("error" to "fileName parameter is required"))
                    .build()
            }

            log.infov("Starting file upload: fileName={0}", fileName)

            // Read input stream
            val byteArray = fileBinary.readAllBytes()
            val fileSizeBytes = byteArray.size.toLong()
            val fileSizeMB = String.format("%.2f", fileSizeBytes / (1024.0 * 1024.0))

            log.infov(
                "File received: fileName={0}, fileSize={1} bytes ({2} MB)",
                fileName, fileSizeBytes, fileSizeMB
            )

            val message = blobStorageService.uploadFile(
                fileName,
                byteArray.inputStream(),
                fileSizeBytes
            )

            log.infov("File upload completed successfully: fileName={0}, message={1}", fileName, message)

            Response.ok(
                mapOf(
                    "message" to message,
                    "fileName" to fileName,
                    "fileSize" to fileSizeBytes
                )
            ).build()
        } catch (e: Exception) {
            log.errorv(e, "Error uploading file: fileName={0}, error={1}", fileName, e.message)
            Response.status(Response.Status.BAD_REQUEST)
                .entity(mapOf("error" to (e.message ?: "Unknown error occurred")))
                .build()
        }
    }

    @GET
    @Path("/list")
    fun listFiles(): Response {
        return try {
            val files = blobStorageService.listFiles()
            Response.ok(mapOf("files" to files)).build()
        } catch (e: Exception) {
            Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                .entity(mapOf("error" to (e.message ?: "Unknown error occurred")))
                .build()
        }
    }

    @DELETE
    @Path("/delete/{fileName}")
    fun deleteFile(@PathParam("fileName") fileName: String): Response {
        return try {
            val message = blobStorageService.deleteFile(fileName)
            Response.ok(mapOf("message" to message)).build()
        } catch (e: Exception) {
            Response.status(Response.Status.BAD_REQUEST)
                .entity(mapOf("error" to (e.message ?: "Unknown error occurred")))
                .build()
        }
    }

    @GET
    @Path("/download/{fileName}")
    @Produces(MediaType.APPLICATION_OCTET_STREAM)
    fun downloadFile(@PathParam("fileName") fileName: String): Response {
        return try {
            val fileData = blobStorageService.downloadFile(fileName)
            Response.ok(fileData)
                .header("Content-Disposition", "attachment; filename=\"$fileName\"")
                .build()
        } catch (e: Exception) {
            Response.status(Response.Status.NOT_FOUND)
                .entity(mapOf("error" to (e.message ?: "File not found")))
                .build()
        }
    }

    @GET
    @Path("/view/{fileName}")
    fun viewFile(@PathParam("fileName") fileName: String): Response {
        return try {
            val fileData = blobStorageService.downloadFile(fileName)
            val mimeType = getMimeType(fileName)

            // List of MIME types that can be rendered in browser
            val renderableMimeTypes = setOf(
                "image/jpeg",
                "image/jpg",
                "image/png",
                "image/gif",
                "image/webp",
                "image/svg+xml",
                "application/pdf",
                "text/plain",
                "text/html",
                "text/css",
                "application/json",
                "application/xml",
                "text/xml"
            )

            val response = Response.ok(fileData)
                .type(mimeType)

            // Only set Content-Disposition as inline if it's a renderable type
            // Otherwise, force download
            if (renderableMimeTypes.contains(mimeType)) {
                response.header("Content-Disposition", "inline; filename=\"$fileName\"")
            } else {
                response.header("Content-Disposition", "attachment; filename=\"$fileName\"")
            }

            response.build()
        } catch (e: Exception) {
            Response.status(Response.Status.NOT_FOUND)
                .entity(mapOf("error" to (e.message ?: "File not found")))
                .build()
        }
    }

    private fun getMimeType(fileName: String): String {
        return when {
            fileName.endsWith(".pdf") -> "application/pdf"
            fileName.endsWith(".jpg") || fileName.endsWith(".jpeg") -> "image/jpeg"
            fileName.endsWith(".png") -> "image/png"
            fileName.endsWith(".gif") -> "image/gif"
            fileName.endsWith(".webp") -> "image/webp"
            fileName.endsWith(".svg") -> "image/svg+xml"
            fileName.endsWith(".txt") -> "text/plain"
            fileName.endsWith(".html") || fileName.endsWith(".htm") -> "text/html"
            fileName.endsWith(".css") -> "text/css"
            fileName.endsWith(".json") -> "application/json"
            fileName.endsWith(".xml") -> "application/xml"
            fileName.endsWith(".zip") -> "application/zip"
            fileName.endsWith(".doc") || fileName.endsWith(".docx") -> "application/msword"
            fileName.endsWith(".xls") || fileName.endsWith(".xlsx") -> "application/vnd.ms-excel"
            fileName.endsWith(".ppt") || fileName.endsWith(".pptx") -> "application/vnd.ms-powerpoint"
            fileName.endsWith(".mp4") -> "video/mp4"
            fileName.endsWith(".mp3") -> "audio/mpeg"
            fileName.endsWith(".wav") -> "audio/wav"
            fileName.endsWith(".webm") -> "video/webm"
            else -> MediaType.APPLICATION_OCTET_STREAM
        }
    }
}
