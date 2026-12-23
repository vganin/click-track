import BackgroundTasks
import ClickTrackMultiplatform
import Foundation

final class ContinuedExportTasks: ExportBackgroundTasks {
    func begin(title: String, subtitle: String, onCancel: @escaping () -> Void) -> (any ExportBackgroundTask)? {
        guard #available(iOS 26.0, *) else { return nil }
        return ContinuedExportTask(title: title, subtitle: subtitle, onCancel: onCancel)
    }
}

@available(iOS 26.0, *)
private final class ContinuedExportTask: ExportBackgroundTask {
    private static let progressUnits: Int64 = 100

    private let identifier: String
    private let lock = NSLock()
    private var task: BGContinuedProcessingTask?
    private var completedUnits: Int64 = 0
    private var result: Bool?

    init?(title: String, subtitle: String, onCancel: @escaping () -> Void) {
        identifier = "\(Bundle.main.bundleIdentifier!).export.\(UUID().uuidString)"
        let isRegistered = BGTaskScheduler.shared.register(forTaskWithIdentifier: identifier, using: .main) { [weak self] task in
            guard let self, let task = task as? BGContinuedProcessingTask else {
                task.setTaskCompleted(success: false)
                return
            }
            self.run(task, onCancel: onCancel)
        }
        guard isRegistered else { return nil }

        let request = BGContinuedProcessingTaskRequest(identifier: identifier, title: title, subtitle: subtitle)
        request.strategy = .fail
        do {
            try BGTaskScheduler.shared.submit(request)
        } catch {
            NSLog("Failed to continue the export in the background: %@", "\(error)")
            return nil
        }
    }

    func update(progress: Float) {
        lock.withLock {
            completedUnits = Int64(progress * Float(Self.progressUnits))
            task?.progress.completedUnitCount = completedUnits
        }
    }

    func finish(title: String, subtitle: String, isSuccessful: Bool) -> Bool {
        lock.withLock {
            guard result == nil else { return false }
            result = isSuccessful
            guard let task else {
                BGTaskScheduler.shared.cancel(taskRequestWithIdentifier: identifier)
                return false
            }
            task.progress.completedUnitCount = isSuccessful ? Self.progressUnits : completedUnits
            task.updateTitle(title, subtitle: subtitle)
            task.setTaskCompleted(success: isSuccessful)
            self.task = nil
            return true
        }
    }

    func cancel() {
        lock.withLock {
            guard result == nil else { return }
            result = false
            guard let task else {
                BGTaskScheduler.shared.cancel(taskRequestWithIdentifier: identifier)
                return
            }
            task.setTaskCompleted(success: false)
            self.task = nil
        }
    }

    private func run(_ task: BGContinuedProcessingTask, onCancel: @escaping () -> Void) {
        lock.withLock {
            if let result {
                task.setTaskCompleted(success: result)
                return
            }
            task.progress.totalUnitCount = Self.progressUnits
            task.progress.completedUnitCount = completedUnits
            task.expirationHandler = onCancel
            self.task = task
        }
    }
}
