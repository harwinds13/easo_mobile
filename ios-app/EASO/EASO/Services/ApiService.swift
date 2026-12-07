import Foundation
import FirebaseAuth

struct ApiResult {
    let statusCode: Int
    let ok: Bool
    let data: [String: Any]?
    let errorCode: String?
    let errorMessage: String?
}

class ApiService {
    static let shared = ApiService()
    var deviceId: String?

    init(deviceId: String? = nil) {
        self.deviceId = deviceId
    }

    private func getToken(forceRefresh: Bool = false) async -> String? {
        guard let user = Auth.auth().currentUser else { return nil }
        return try? await user.getIDTokenResult(forcingRefresh: forceRefresh).token
    }

    private func request(
        method: String,
        path: String,
        body: [String: Any]? = nil,
        retry401: Bool = true
    ) async -> ApiResult {
        guard let token = await getToken() else {
            return ApiResult(statusCode: 401, ok: false, data: nil, errorCode: "no_token", errorMessage: "Not authenticated")
        }

        guard let url = URL(string: "\(AppConfig.apiBaseUrl)\(path)") else {
            return ApiResult(statusCode: 0, ok: false, data: nil, errorCode: "bad_url", errorMessage: "Invalid URL")
        }

        var request = URLRequest(url: url)
        request.httpMethod = method
        request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        if let deviceId = deviceId {
            request.setValue(deviceId, forHTTPHeaderField: "x-device-id")
        }
        request.timeoutInterval = 30

        if let body = body {
            request.httpBody = try? JSONSerialization.data(withJSONObject: body)
        }

        do {
            let (data, response) = try await URLSession.shared.data(for: request)
            let httpResponse = response as? HTTPURLResponse
            let statusCode = httpResponse?.statusCode ?? 0
            let json = try? JSONSerialization.jsonObject(with: data) as? [String: Any] ?? [:]

            if statusCode == 401 && retry401 {
                guard let newToken = await getToken(forceRefresh: true) else {
                    return ApiResult(statusCode: 401, ok: false, data: nil, errorCode: "no_token", errorMessage: "Not authenticated")
                }
                var retryRequest = request
                retryRequest.setValue("Bearer \(newToken)", forHTTPHeaderField: "Authorization")
                let (retryData, retryResponse) = try await URLSession.shared.data(for: retryRequest)
                let retryCode = (retryResponse as? HTTPURLResponse)?.statusCode ?? 0
                let retryJson = try? JSONSerialization.jsonObject(with: retryData) as? [String: Any] ?? [:]
                let retryOk = (200...299).contains(retryCode)
                let retryErrObj = retryJson?["error"] as? [String: Any]
                return ApiResult(
                    statusCode: retryCode,
                    ok: retryOk,
                    data: retryOk ? retryJson : nil,
                    errorCode: retryOk ? nil : (retryErrObj?["code"] as? String ?? retryJson?["code"] as? String),
                    errorMessage: retryOk ? nil : (retryErrObj?["message"] as? String ?? retryJson?["message"] as? String)
                )
            }

            let ok = (200...299).contains(statusCode)
            let errObj = json?["error"] as? [String: Any]
            return ApiResult(
                statusCode: statusCode,
                ok: ok,
                data: ok ? json : nil,
                errorCode: ok ? nil : (errObj?["code"] as? String ?? json?["code"] as? String),
                errorMessage: ok ? nil : (errObj?["message"] as? String ?? json?["message"] as? String)
            )
        } catch {
            return ApiResult(statusCode: 0, ok: false, data: nil, errorCode: "network_error", errorMessage: error.localizedDescription)
        }
    }

    // --- Client endpoints ---

    func login(deviceId: String, deviceInfo: String) async -> ApiResult {
        await request(method: "POST", path: "/client/login", body: [
            "deviceId": deviceId,
            "deviceInfo": deviceInfo
        ])
    }

    func me() async -> ApiResult {
        await request(method: "GET", path: "/client/me")
    }

    func startSession(serviceId: String, deviceId: String, deviceInfo: String, dayPreferences: [String: Any]?) async -> ApiResult {
        var body: [String: Any] = [
            "serviceId": serviceId,
            "deviceId": deviceId,
            "deviceInfo": deviceInfo
        ]
        if let prefs = dayPreferences {
            body["dayPreferences"] = prefs
        }
        return await request(method: "POST", path: "/client/start", body: body)
    }

    func checkIn(sessionId: String) async -> ApiResult {
        await request(method: "POST", path: "/client/check", body: [
            "sessionId": sessionId
        ])
    }

    func stopSession(sessionId: String, reason: String = "manual") async -> ApiResult {
        await request(method: "POST", path: "/client/stop", body: [
            "sessionId": sessionId,
            "reason": reason
        ])
    }

    func operatorClients() async -> ApiResult {
        await request(method: "GET", path: "/client/operator-clients")
    }

    // --- NO saveCookie — mobile does not capture browser cookies ---

    static func friendlyError(_ code: String?) -> String {
        switch code {
        case "not_found": return "Account not found"
        case "disabled": return "Account is disabled"
        case "device_mismatch": return "This account is locked to another device"
        case "INVALID_DEVICE": return "Invalid device — this account is locked to another device"
        case "already_running": return "A session is already active"
        case "no_balance": return "No hours remaining"
        case "session_not_found": return "Session not found"
        case "not_running": return "No active session to stop"
        case "network_error": return "No internet connection"
        default: return "Something went wrong"
        }
    }
}
