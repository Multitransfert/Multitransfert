package it.dario.multitransfert.services

import io.github.jan_tennert.supabase.createSupabaseClient
import io.github.jan_tennert.supabase.postgrest.Postgrest
import io.github.jan_tennert.supabase.postgrest.from
import io.github.jan_tennert.supabase.realtime.Realtime
import it.dario.multitransfert.Constants
import it.dario.multitransfert.models.FileMetadata

class SupabaseService {
    private val client = createSupabaseClient(
        supabaseUrl = Constants.SUPABASE_URL,
        supabaseKey = Constants.SUPABASE_KEY
    ) {
        install(Postgrest)
        install(Realtime)
    }

    suspend fun saveFileMetadata(metadata: FileMetadata) {
        client.from("files").insert(metadata)
    }

    suspend fun getFiles(): List<FileMetadata> {
        return client.from("files").select().decodeList<FileMetadata>()
    }
}
