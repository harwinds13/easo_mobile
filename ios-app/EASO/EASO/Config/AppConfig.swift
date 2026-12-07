import Foundation

enum Environment {
    case test
    case live
}

struct AppConfig {
    // --- Switch environment here ---
    static let env: Environment = .test

    static var apiBaseUrl: String {
        switch env {
        case .test: return "https://api-wjykzx6iea-nn.a.run.app"
        case .live: return "https://api-gikhrisvya-nn.a.run.app"
        }
    }

    static let serviceId = "atoz"
    static let lowBalanceSeconds = 40 * 3600  // 40 hours
    static let heartbeatIntervalSeconds: TimeInterval = 49
}
