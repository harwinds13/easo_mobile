import Foundation

class StorageService {
    static let shared = StorageService()
    private let defaults = UserDefaults.standard

    func saveDayPreferences(_ prefs: DayPreferences) {
        defaults.set(prefs.toDict(), forKey: "day_preferences")
    }

    func loadDayPreferences() -> DayPreferences {
        guard let dict = defaults.dictionary(forKey: "day_preferences") else {
            return DayPreferences(preferred: [], nonPreferred: [])
        }
        return DayPreferences.from(dict)
    }

    func saveProfile(_ dict: [String: Any]) {
        defaults.set(dict, forKey: "last_profile")
    }

    func loadProfile() -> [String: Any]? {
        defaults.dictionary(forKey: "last_profile")
    }

    func clear() {
        let domain = Bundle.main.bundleIdentifier!
        defaults.removePersistentDomain(forName: domain)
    }
}
