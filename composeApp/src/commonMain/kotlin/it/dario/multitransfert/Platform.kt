package it.dario.multitransfert

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform