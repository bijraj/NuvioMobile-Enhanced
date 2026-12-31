package com.nuvio.app.core.storage

internal actual object RetiredDiscordLogin {
    actual fun clear() {
        DesktopStorage.store("nuvio_discord_rpc").remove("token")
    }
}
