package it.dario.multitransfert.services

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import it.dario.multitransfert.Constants
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long

@Serializable
data class GithubAssetResponse(
    val id: Long,
    val browser_download_url: String
)

class GithubService {
    private val client = HttpClient {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
            })
        }
    }

    suspend fun uploadAsset(fileName: String, fileBytes: ByteArray): GithubAssetResponse? {
        // Usiamo l'endpoint per trovare la release tramite TAG
        val getReleaseUrl = "https://api.github.com/repos/${Constants.GITHUB_REPO_OWNER}/${Constants.GITHUB_REPO_NAME}/releases/tags/${Constants.GITHUB_RELEASE_TAG}"
        
        return try {
            // 1. Troviamo l'ID della release dal tag
            val releaseResponse: HttpResponse = client.get(getReleaseUrl) {
                header(HttpHeaders.Authorization, "token ${Constants.GITHUB_TOKEN}")
            }
            val releaseJson = Json.decodeFromString<JsonObject>(releaseResponse.bodyAsText())
            val releaseId = releaseJson["id"]?.jsonPrimitive?.long ?: return null

            // 2. Carichiamo l'asset usando l'ID trovato
            val uploadUrl = "https://uploads.github.com/repos/${Constants.GITHUB_REPO_OWNER}/${Constants.GITHUB_REPO_NAME}/releases/$releaseId/assets?name=$fileName"
            
            val response: HttpResponse = client.post(uploadUrl) {
                header(HttpHeaders.Authorization, "token ${Constants.GITHUB_TOKEN}")
                header(HttpHeaders.ContentType, "application/octet-stream")
                setBody(fileBytes)
            }
            if (response.status == HttpStatusCode.Created) {
                response.body<GithubAssetResponse>()
            } else {
                println("Upload failed: ${response.status} - ${response.bodyAsText()}")
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun deleteAsset(assetId: Long) {
        val url = "https://api.github.com/repos/${Constants.GITHUB_REPO_OWNER}/${Constants.GITHUB_REPO_NAME}/releases/assets/$assetId"
        try {
            client.delete(url) {
                header(HttpHeaders.Authorization, "token ${Constants.GITHUB_TOKEN}")
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
