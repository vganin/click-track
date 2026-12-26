import WatchKit

final class RuntimeSession: NSObject, WKExtendedRuntimeSessionDelegate {
    var onEnded: (() -> Void)?

    private var session: WKExtendedRuntimeSession?
    private var endingSessions: [WKExtendedRuntimeSession] = []

    var isRunning: Bool {
        session?.state == .running
    }

    func renew() {
        end()
        let session = WKExtendedRuntimeSession()
        session.delegate = self
        session.start()
        self.session = session
    }

    func end() {
        guard let endingSession = session else { return }
        session = nil
        endingSessions.append(endingSession)
        endingSession.invalidate()
    }

    func extendedRuntimeSessionDidStart(_ extendedRuntimeSession: WKExtendedRuntimeSession) {}

    func extendedRuntimeSessionWillExpire(_ extendedRuntimeSession: WKExtendedRuntimeSession) {}

    func extendedRuntimeSession(
        _ extendedRuntimeSession: WKExtendedRuntimeSession,
        didInvalidateWith reason: WKExtendedRuntimeSessionInvalidationReason,
        error: Error?
    ) {
        DispatchQueue.main.async { [self] in
            endingSessions.removeAll { $0 === extendedRuntimeSession }
            guard extendedRuntimeSession === session else { return }
            session = nil
            onEnded?()
        }
    }
}
