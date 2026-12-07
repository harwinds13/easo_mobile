import Foundation
import UIKit

class DeviceService {
    static let shared = DeviceService()
    private let key = "easo_device_id"

    var deviceId: String {
        if let id = UserDefaults.standard.string(forKey: key) {
            return id
        }
        let id = UUID().uuidString
        UserDefaults.standard.set(id, forKey: key)
        return id
    }

    var deviceInfo: String {
        let device = UIDevice.current
        let name = device.name
        let system = device.systemName
        let version = device.systemVersion
        return "EASO App on \(name) (\(system) \(version))"
    }
}
