package com.nuvio.app.features.profiles

// No portable desktop biometric credential store. Let the existing PIN flow handle protected profiles.
actual object ProfileBiometricAuth {
    actual fun initialize(host: Any) = Unit
    actual fun isAvailable(): Boolean = false
    actual suspend fun isConfigured(profileIndex: Int, userId: String): Boolean = false
    actual suspend fun enable(profileIndex: Int, userId: String): ProfileBiometricResult = ProfileBiometricResult.Unavailable
    actual suspend fun authenticate(profileIndex: Int, userId: String): ProfileBiometricResult = ProfileBiometricResult.Unavailable
    // No desktop biometric enrollment exists to remove when deleting or resetting a PIN.
    actual fun disable(profileIndex: Int, userId: String): Boolean = true
}
