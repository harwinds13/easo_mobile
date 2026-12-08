import Foundation

struct ClientProfile {
    let uid: String
    let name: String
    let email: String
    let status: String
    let isOperator: Bool
    let balanceSeconds: Int
    let activeSession: Session?
    let dayPreferences: DayPreferences

    var isLowBalance: Bool {
        balanceSeconds < AppConfig.lowBalanceSeconds
    }

    var firstName: String {
        name.components(separatedBy: " ").first ?? name
    }

    static func from(_ dict: [String: Any]) -> ClientProfile {
        let sessionDict = dict["activeSession"] as? [String: Any]
        let dayPrefsDict = dict["dayPreferences"] as? [String: Any]
        return ClientProfile(
            uid: dict["uid"] as? String ?? "",
            name: dict["name"] as? String ?? "",
            email: dict["email"] as? String ?? "",
            status: dict["status"] as? String ?? "offline",
            isOperator: dict["isOperator"] as? Bool ?? false,
            balanceSeconds: dict["balanceSeconds"] as? Int ?? 0,
            activeSession: sessionDict != nil ? Session.from(sessionDict!) : nil,
            dayPreferences: DayPreferences.from(dayPrefsDict)
        )
    }
}

struct Session {
    let id: String
    let clientId: String
    let serviceId: String
    let status: String
    let startedAtMs: Int64
    let stoppedAtMs: Int64?
    let lastHeartbeatMs: Int64?
    let stopReason: String?

    var isActive: Bool {
        ["created", "pending", "running", "accepted", "processing"].contains(status)
    }

    static func from(_ dict: [String: Any]) -> Session {
        Session(
            id: dict["sessionId"] as? String ?? dict["id"] as? String ?? "",
            clientId: dict["clientId"] as? String ?? "",
            serviceId: dict["serviceId"] as? String ?? "",
            status: dict["status"] as? String ?? "",
            startedAtMs: dict["startedAtMs"] as? Int64 ?? 0,
            stoppedAtMs: dict["stoppedAtMs"] as? Int64,
            lastHeartbeatMs: dict["lastHeartbeatMs"] as? Int64,
            stopReason: dict["stopReason"] as? String
        )
    }
}

struct DayPreferences {
    var preferred: [String]
    var nonPreferred: [String]

    static let dayIds = ["mon", "tue", "wed", "thu", "fri", "sat", "sun"]
    static let dayLabels: [String: String] = [
        "mon": "Mon", "tue": "Tue", "wed": "Wed",
        "thu": "Thu", "fri": "Fri", "sat": "Sat", "sun": "Sun"
    ]

    mutating func toggle(_ dayId: String) {
        if preferred.contains(dayId) {
            preferred.removeAll { $0 == dayId }
            nonPreferred.append(dayId)
        } else if nonPreferred.contains(dayId) {
            nonPreferred.removeAll { $0 == dayId }
        } else {
            preferred.append(dayId)
        }
    }

    func toDict() -> [String: Any] {
        ["preferred": preferred, "nonPreferred": nonPreferred]
    }

    static func from(_ dict: [String: Any]?) -> DayPreferences {
        guard let dict = dict else { return DayPreferences(preferred: [], nonPreferred: []) }
        return DayPreferences(
            preferred: dict["preferred"] as? [String] ?? [],
            nonPreferred: dict["nonPreferred"] as? [String] ?? []
        )
    }
}

struct OperatorClient: Identifiable {
    let uid: String
    let name: String
    let email: String
    let status: String
    let balanceSeconds: Int
    let hasActiveSession: Bool

    var id: String { uid }

    static func from(_ dict: [String: Any]) -> OperatorClient {
        OperatorClient(
            uid: dict["uid"] as? String ?? "",
            name: dict["name"] as? String ?? "",
            email: dict["email"] as? String ?? "",
            status: dict["status"] as? String ?? "offline",
            balanceSeconds: dict["balanceSeconds"] as? Int ?? 0,
            hasActiveSession: dict["hasActiveSession"] as? Bool ?? false
        )
    }
}
