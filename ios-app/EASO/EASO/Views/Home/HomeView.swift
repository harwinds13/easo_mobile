import SwiftUI
import FirebaseAuth

struct HomeView: View {
    let onSignOut: () -> Void

    @State private var profile: ClientProfile?
    @State private var dayPrefs: DayPreferences
    @State private var includeToday = true
    @State private var includeTomorrow = true
    @State private var isLoading = false
    @State private var showSettings = false
    @State private var elapsedText = "0:00:00"
    @State private var elapsedTimer: Timer?

    init(onSignOut: @escaping () -> Void) {
        self.onSignOut = onSignOut
        _dayPrefs = State(initialValue: StorageService.shared.loadDayPreferences())
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    headerSection
                    hoursLeftCard
                    sessionCard
                    if profile?.activeSession?.isActive != true {
                        dayPreferencesSection
                    }
                    actionButton
                    blockReasonText
                }
                .padding(20)
            }
            .background(Color("Background"))
            .refreshable { await loadProfile() }
            .navigationBarHidden(true)
            .onAppear { Task { await loadProfile() } }
            .sheet(isPresented: $showSettings) {
                SettingsView(profile: profile, onSignOut: signOut)
            }
            .navigationDestination(for: String.self) { route in
                if route == "operator" {
                    OperatorView()
                }
            }
        }
    }

    // MARK: - Header

    private var headerSection: some View {
        HStack {
            VStack(alignment: .leading, spacing: 4) {
                Text("Hello, \(profile?.firstName ?? "")")
                    .font(.title2.bold())
                    .foregroundColor(.white)

                StatusBadge(status: profile?.status ?? "offline")
            }
            Spacer()

            if profile?.isOperator == true {
                NavigationLink(value: "operator") {
                    Image(systemName: "person.2.fill")
                        .foregroundColor(Color("Accent"))
                        .frame(width: 40, height: 40)
                }
            }

            Button { showSettings = true } label: {
                Image(systemName: "gearshape.fill")
                    .foregroundColor(.gray)
                    .frame(width: 40, height: 40)
            }
        }
    }

    // MARK: - Hours Left

    private var hoursLeftCard: some View {
        HStack {
            VStack(alignment: .leading, spacing: 4) {
                Text("Hours Left")
                    .font(.subheadline)
                    .foregroundColor(.gray)
                Text(formatHours(profile?.balanceSeconds ?? 0))
                    .font(.system(size: 28, weight: .bold))
                    .foregroundColor(profile?.isLowBalance == true ? .yellow : .white)
            }
            Spacer()
            Image(systemName: "clock.fill")
                .font(.title2)
                .foregroundColor(Color("Accent"))
        }
        .padding(16)
        .background(Color("Surface"))
        .cornerRadius(16)
    }

    // MARK: - Session Card

    private var sessionCard: some View {
        VStack(alignment: .leading, spacing: 8) {
            if let session = profile?.activeSession, session.isActive {
                Text("Active Session")
                    .font(.headline)
                    .foregroundColor(.white)
                Text("Status: \(session.status.uppercased())")
                    .font(.subheadline)
                    .foregroundColor(.gray)
                Text(elapsedText)
                    .font(.system(size: 24, weight: .bold, design: .monospaced))
                    .foregroundColor(Color("Accent"))
                Text("ID: \(String(session.id.prefix(8)))…")
                    .font(.caption)
                    .foregroundColor(.gray)
            } else {
                Text("No Active Session")
                    .font(.headline)
                    .foregroundColor(.white)
                Text("Start a service to begin tracking")
                    .font(.subheadline)
                    .foregroundColor(.gray)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(16)
        .background(Color("Surface"))
        .cornerRadius(16)
    }

    // MARK: - Day Preferences

    private var dayPreferencesSection: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text("Day Preferences")
                .font(.headline)
                .foregroundColor(.white)

            LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 7), spacing: 8) {
                ForEach(DayPreferences.dayIds, id: \.self) { dayId in
                    DayChip(
                        label: DayPreferences.dayLabels[dayId] ?? dayId,
                        state: chipState(dayId),
                        onTap: {
                            dayPrefs.toggle(dayId)
                            StorageService.shared.saveDayPreferences(dayPrefs)
                        }
                    )
                }
            }

            HStack(spacing: 16) {
                Toggle("Today", isOn: $includeToday)
                    .font(.subheadline)
                    .foregroundColor(.gray)
                    .toggleStyle(.switch)
                Toggle("Tomorrow", isOn: $includeTomorrow)
                    .font(.subheadline)
                    .foregroundColor(.gray)
                    .toggleStyle(.switch)
            }
            .tint(Color("Accent"))
        }
    }

    // MARK: - Action Button

    private var actionButton: some View {
        let hasActive = profile?.activeSession?.isActive == true
        return Button(action: { Task { await onAction() } }) {
            if isLoading {
                ProgressView().tint(.white)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 14)
            } else {
                Text(hasActive ? "Stop Service" : "Start Service")
                    .fontWeight(.semibold)
                    .foregroundColor(.white)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 14)
            }
        }
        .background(hasActive ? Color.red : Color("Accent"))
        .cornerRadius(12)
        .disabled(isLoading || (!hasActive && blockReason != nil))
        .opacity((!hasActive && blockReason != nil) ? 0.5 : 1)
    }

    private var blockReasonText: some View {
        Group {
            if let reason = blockReason, profile?.activeSession?.isActive != true {
                Text(reason)
                    .font(.footnote)
                    .foregroundColor(.yellow)
                    .frame(maxWidth: .infinity)
            }
        }
    }

    private var blockReason: String? {
        guard let p = profile else { return nil }
        if p.balanceSeconds <= 0 { return "No hours remaining" }
        if p.status == "disabled" { return "Account is disabled" }
        if p.activeSession?.isActive == true { return "Session already active" }
        return nil
    }

    // MARK: - Actions

    private func loadProfile() async {
        isLoading = true
        let result = await ApiService.shared.me()
        await MainActor.run {
            isLoading = false
            if result.ok, let data = result.data {
                profile = ClientProfile.from(data)
                StorageService.shared.saveProfile(data)
                updateTimer()
            } else if let cached = StorageService.shared.loadProfile() {
                profile = ClientProfile.from(cached)
                updateTimer()
            }
            if result.errorCode == "no_token" {
                signOut()
            }
        }
    }

    private func onAction() async {
        if let session = profile?.activeSession, session.isActive {
            isLoading = true
            let result = await ApiService.shared.stopSession(sessionId: session.id)
            if result.ok {
                SessionManager.shared.stopHeartbeat()
                await loadProfile()
            } else {
                await MainActor.run { isLoading = false }
            }
        } else {
            isLoading = true
            StorageService.shared.saveDayPreferences(dayPrefs)
            let device = DeviceService.shared
            let result = await ApiService.shared.startSession(
                serviceId: AppConfig.serviceId,
                deviceId: device.deviceId,
                deviceInfo: device.deviceInfo,
                dayPreferences: dayPrefs.toDict()
            )
            if result.ok {
                await loadProfile()
            } else {
                await MainActor.run { isLoading = false }
            }
        }
    }

    private func updateTimer() {
        elapsedTimer?.invalidate()
        guard let session = profile?.activeSession, session.isActive else {
            elapsedText = "0:00:00"
            return
        }
        SessionManager.shared.startHeartbeat(sessionId: session.id)
        elapsedTimer = Timer.scheduledTimer(withTimeInterval: 1, repeats: true) { _ in
            let elapsed = Int((Date().timeIntervalSince1970 * 1000 - Double(session.startedAtMs)) / 1000)
            let h = elapsed / 3600
            let m = (elapsed % 3600) / 60
            let s = elapsed % 60
            DispatchQueue.main.async {
                elapsedText = String(format: "%d:%02d:%02d", h, m, s)
            }
        }
    }

    private func signOut() {
        SessionManager.shared.dispose()
        StorageService.shared.clear()
        try? Auth.auth().signOut()
        onSignOut()
    }

    private func chipState(_ dayId: String) -> DayChipState {
        if dayPrefs.preferred.contains(dayId) { return .preferred }
        if dayPrefs.nonPreferred.contains(dayId) { return .nonPreferred }
        return .neutral
    }

    private func formatHours(_ seconds: Int) -> String {
        "\(seconds / 3600)h \((seconds % 3600) / 60)m"
    }
}
