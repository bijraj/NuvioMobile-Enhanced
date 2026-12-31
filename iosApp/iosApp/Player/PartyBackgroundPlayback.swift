/// The fallback used only when automatic PiP is unavailable or fails to start.
/// MPV continues the current movie's audio. Never start playback to keep a room alive.
enum PartyBackgroundPlayback: Equatable {
    case inlineOrPiP
    case gracePeriod
    case hostAudio
    case pausedByApp
    case pausedByUser

    static func withoutPiP(
        hosting: Bool,
        playing: Bool,
        pausedOrEnded: Bool,
        hasAudibleOutput: Bool
    ) -> Self {
        if pausedOrEnded { return .pausedByUser }
        if hosting && playing && hasAudibleOutput { return .hostAudio }
        return .gracePeriod
    }

    /// Enhanced lets normal playback continue briefly. Only auto-resume if the
    /// grace timer actually paused the stream, never after a user pause.
    mutating func finishGracePeriod(playing: Bool) -> Bool {
        guard self == .gracePeriod else { return false }
        self = playing ? .pausedByApp : .pausedByUser
        return playing
    }

    /// Restore the picture without overriding a pause from PiP, Now Playing or a guest.
    mutating func restoreVideo() -> Bool {
        let resume = self == .pausedByApp
        self = .inlineOrPiP
        return resume
    }
}
