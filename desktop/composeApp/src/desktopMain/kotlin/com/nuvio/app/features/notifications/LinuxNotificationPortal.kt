package com.nuvio.app.features.notifications

import org.freedesktop.dbus.annotations.DBusInterfaceName
import org.freedesktop.dbus.annotations.DBusMemberName
import org.freedesktop.dbus.connections.impl.DBusConnection
import org.freedesktop.dbus.connections.impl.DBusConnectionBuilder
import org.freedesktop.dbus.interfaces.DBusInterface
import org.freedesktop.dbus.interfaces.Properties
import org.freedesktop.dbus.types.UInt32
import org.freedesktop.dbus.types.Variant

private const val Service = "org.freedesktop.portal.Desktop"
private const val Path = "/org/freedesktop/portal/desktop"
private const val Notification = "org.freedesktop.portal.Notification"

@DBusInterfaceName(Notification)
internal interface DesktopNotificationPortal : DBusInterface {
    @DBusMemberName("AddNotification")
    fun addNotification(id: String, notification: Map<String, Variant<*>>)
}

internal object LinuxNotificationPortal {
    private inline fun <T> withConnection(block: (DBusConnection) -> T): T {
        val address = System.getenv("DBUS_SESSION_BUS_ADDRESS")?.takeIf { it.isNotBlank() }
            ?: "unix:path=${checkNotNull(System.getenv("XDG_RUNTIME_DIR"))}/bus"
        val connection = DBusConnectionBuilder.forAddress(address).withShared(false).build()
        try {
            return block(connection)
        } finally {
            connection.disconnect()
        }
    }

    fun available(): Boolean = runCatching {
        withConnection { connection ->
            val properties = connection.getRemoteObject(Service, Path, Properties::class.java)
            properties.Get<UInt32>(Notification, "version").toLong() >= 1L
        }
    }.getOrDefault(false)

    fun show(id: String, title: String, body: String) = withConnection { connection ->
        val portal = connection.getRemoteObject(Service, Path, DesktopNotificationPortal::class.java)
        portal.addNotification(id, mapOf("title" to Variant(title), "body" to Variant(body)))
    }
}
