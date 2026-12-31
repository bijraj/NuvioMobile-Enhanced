// Standalone checks run before the IPA build. No simulator or account is required.
@main
struct PartyBackgroundPlaybackChecks {
    static func main() {
        var host = PartyBackgroundPlayback.withoutPiP(
            hosting: true, playing: true, pausedOrEnded: false, hasAudibleOutput: true
        )
        precondition(host == .hostAudio)
        precondition(!host.finishGracePeriod(playing: true))
        // Returning to the app or a late PiP handoff must not force a paused stream to play.
        precondition(!host.restoreVideo())
        precondition(host == .inlineOrPiP)

        var paused = PartyBackgroundPlayback.withoutPiP(
            hosting: true, playing: false, pausedOrEnded: true, hasAudibleOutput: true
        )
        precondition(paused == .pausedByUser)
        precondition(!paused.restoreVideo())
        var closed = PartyBackgroundPlayback.pausedByUser
        precondition(!closed.restoreVideo())
        var earlyReturn = PartyBackgroundPlayback.gracePeriod
        precondition(!earlyReturn.restoreVideo())
        precondition(!earlyReturn.finishGracePeriod(playing: true))
        var pausedDuringGrace = PartyBackgroundPlayback.gracePeriod
        precondition(!pausedDuringGrace.finishGracePeriod(playing: false))
        precondition(!pausedDuringGrace.restoreVideo())

        for (hosting, playing, audible) in [(false, true, true), (true, false, true), (true, true, false)] {
            var fallback = PartyBackgroundPlayback.withoutPiP(
                hosting: hosting, playing: playing, pausedOrEnded: false, hasAudibleOutput: audible
            )
            precondition(fallback == .gracePeriod)
            precondition(fallback.finishGracePeriod(playing: true))
            precondition(fallback == .pausedByApp)
            precondition(fallback.restoreVideo())
            precondition(fallback == .inlineOrPiP)
        }
        print("Watch Party background playback checks passed")
    }
}
