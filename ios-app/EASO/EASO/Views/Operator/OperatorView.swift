import SwiftUI

struct OperatorView: View {
    @State private var clients: [OperatorClient] = []
    @State private var searchText = ""
    @State private var isLoading = false
    @State private var confirmClient: OperatorClient?

    var filteredClients: [OperatorClient] {
        if searchText.isEmpty { return clients }
        let q = searchText.lowercased()
        return clients.filter {
            $0.name.lowercased().contains(q) || $0.email.lowercased().contains(q)
        }
    }

    var body: some View {
        VStack(spacing: 0) {
            // Search
            TextField("Search clients…", text: $searchText)
                .textFieldStyle(EasoTextFieldStyle())
                .padding(.horizontal, 20)
                .padding(.vertical, 12)

            if isLoading {
                Spacer()
                ProgressView()
                Spacer()
            } else {
                List(filteredClients) { client in
                    OperatorClientRow(client: client) {
                        confirmClient = client
                    }
                    .listRowBackground(Color("Surface"))
                    .listRowSeparator(.hidden)
                }
                .listStyle(.plain)
                .scrollContentBackground(.hidden)
            }
        }
        .background(Color("Background"))
        .navigationTitle("Operator Clients")
        .navigationBarTitleDisplayMode(.inline)
        .onAppear { Task { await loadClients() } }
        .alert("Start Session", isPresented: .constant(confirmClient != nil)) {
            Button("Start") {
                if let c = confirmClient { Task { await startSession(c) } }
                confirmClient = nil
            }
            Button("Cancel", role: .cancel) { confirmClient = nil }
        } message: {
            Text("Start session for \(confirmClient?.name ?? "")?")
        }
    }

    private func loadClients() async {
        isLoading = true
        let result = await ApiService.shared.operatorClients()
        await MainActor.run {
            isLoading = false
            if result.ok, let data = result.data,
               let arr = data["clients"] as? [[String: Any]] {
                clients = arr.map { OperatorClient.from($0) }
            }
        }
    }

    private func startSession(_ client: OperatorClient) async {
        guard !client.hasActiveSession else { return }
        let device = DeviceService.shared
        let _ = await ApiService.shared.startSession(
            serviceId: AppConfig.serviceId,
            deviceId: device.deviceId,
            deviceInfo: device.deviceInfo,
            dayPreferences: nil
        )
        await loadClients()
    }
}

struct OperatorClientRow: View {
    let client: OperatorClient
    let onStart: () -> Void

    var body: some View {
        HStack {
            VStack(alignment: .leading, spacing: 4) {
                Text(client.name)
                    .font(.headline)
                    .foregroundColor(.white)
                Text(client.email)
                    .font(.caption)
                    .foregroundColor(.gray)
                HStack(spacing: 12) {
                    Text("\(client.balanceSeconds / 3600)h \((client.balanceSeconds % 3600) / 60)m left")
                        .font(.caption2)
                        .foregroundColor(.gray)
                    if client.hasActiveSession {
                        Text("● Running")
                            .font(.caption2)
                            .foregroundColor(Color("Accent"))
                    }
                }
            }
            Spacer()
            Button(action: onStart) {
                Image(systemName: "play.fill")
                    .foregroundColor(Color("Accent"))
                    .frame(width: 44, height: 44)
            }
            .opacity(client.hasActiveSession ? 0.3 : 1)
            .disabled(client.hasActiveSession)
        }
        .padding(.vertical, 4)
    }
}
