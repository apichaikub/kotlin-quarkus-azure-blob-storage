package org.acme

import com.azure.storage.blob.BlobContainerClient
import com.azure.storage.blob.BlobServiceClientBuilder
import jakarta.enterprise.context.ApplicationScoped
import org.eclipse.microprofile.config.inject.ConfigProperty
import java.io.InputStream

@ApplicationScoped
class BlobStorageService {

    @ConfigProperty(name = "azure.storage.connection.string")
    lateinit var connectionString: String

    @ConfigProperty(name = "azure.storage.container.name")
    lateinit var containerName: String

    private fun getBlobContainerClient(): BlobContainerClient {
        val blobServiceClient = BlobServiceClientBuilder()
            .connectionString(connectionString)
            .buildClient()

        return blobServiceClient.getBlobContainerClient(containerName)
    }

    fun uploadFile(fileName: String, inputStream: InputStream, contentLength: Long): String {
        val containerClient = getBlobContainerClient()
        
        // Upload the file
        val blobClient = containerClient.getBlobClient(fileName)
        blobClient.upload(inputStream, contentLength, false)
        
        return "File '$fileName' uploaded successfully to Azure Blob Storage"
    }

    fun listFiles(): List<String> {
        val containerClient = getBlobContainerClient()
        return containerClient.listBlobs().map { it.name }.toList()
    }

    fun deleteFile(fileName: String): String {
        val containerClient = getBlobContainerClient()
        val blobClient = containerClient.getBlobClient(fileName)
        blobClient.delete()
        return "File '$fileName' deleted successfully"
    }

    fun downloadFile(fileName: String): ByteArray {
        val containerClient = getBlobContainerClient()
        val blobClient = containerClient.getBlobClient(fileName)
        val byteArrayOutputStream = java.io.ByteArrayOutputStream()
        blobClient.download(byteArrayOutputStream)
        return byteArrayOutputStream.toByteArray()
    }
}
