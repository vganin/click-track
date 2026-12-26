import Foundation

final class StrictTimer {
    private let source: DispatchSourceTimer

    init(at time: TimeInterval, on queue: DispatchQueue, action: @escaping () -> Void) {
        source = DispatchSource.makeTimerSource(flags: .strict, queue: queue)
        let delay = max(0, time - ProcessInfo.processInfo.systemUptime)
        source.schedule(deadline: .now() + delay, leeway: .nanoseconds(0))
        source.setEventHandler(handler: action)
        source.resume()
    }

    deinit {
        source.cancel()
    }
}
