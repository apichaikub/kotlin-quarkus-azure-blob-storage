package org.acme

import com.microsoft.azure.storage.CloudStorageAccount
import com.microsoft.azure.storage.blob.CloudBlobContainer
import com.microsoft.azure.storage.blob.CloudBlockBlob
import jakarta.enterprise.context.ApplicationScoped
import org.eclipse.microprofile.config.inject.ConfigProperty
import java.io.InputStream

@ApplicationScoped
class BlobStorageService {

    @ConfigProperty(name = "azure.storage.connection.string")
    lateinit var connectionString: String

    @ConfigProperty(name = "azure.storage.container.name")
    lateinit var containerName: String

    private fun getBlobContainerClient(): CloudBlobContainer {
        val storageAccount = CloudStorageAccount.parse(connectionString)
        val blobClient = storageAccount.createCloudBlobClient()
        return blobClient.getContainerReference(containerName)
    }

    fun uploadFile(fileName: String, inputStream: InputStream, contentLength: Long): String {
        val container = getBlobContainerClient()
        
        // Upload the file
        val blob = container.getBlockBlobReference(fileName)
        blob.upload(inputStream, contentLength)
        
        return "File '$fileName' uploaded successfully to Azure Blob Storage"
    }

    fun listFiles(): List<String> {
        val container = getBlobContainerClient()
        val blobList = mutableListOf<String>()
        for (item in container.listBlobs()) {
            blobList.add(item.uri.path.substringAfterLast("/"))
        }
        return blobList
    }

    fun deleteFile(fileName: String): String {
        val container = getBlobContainerClient()
        val blob = container.getBlockBlobReference(fileName)
        blob.delete()
        return "File '$fileName' deleted successfully"
    }

    fun downloadFile(fileName: String): ByteArray {
        val container = getBlobContainerClient()
        val blob = container.getBlockBlobReference(fileName)
        val byteArrayOutputStream = java.io.ByteArrayOutputStream()
        blob.download(byteArrayOutputStream)
        return byteArrayOutputStream.toByteArray()
    }
}
