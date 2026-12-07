import Foundation

class SessionManager: ObservableObject {
    static let shared = SessionManager()
    private var timer: Timer?
    private var sessionId: String?

    func startHeartbeat(sessionId: String) {
        stopHeartbeat()
        self.sessionId = sessionId

        timer = Timer.scheduledTimer(withTimeInterval: AppConfig.heartbeatIntervalSeconds, repeats: true) { [weak self] _ in
            guard let id = self?.sessionId else { return }
            Task {
                let result = await ApiService.shared.checkIn(sessionId: id)
                if !result.ok {
                    print("Heartbeat failed: \(result.errorCode ?? "unknown")")
                }
            }
        }
    }

    func stopHeartbeat() {
        timer?.invalidate()
        timer = nil
        sessionId = nil
    }

    func dispose() {
        stopHeartbeat()
    }
}
