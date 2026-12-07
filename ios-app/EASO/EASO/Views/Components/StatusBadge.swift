import SwiftUI

struct StatusBadge: View {
    let status: String

    private var color: Color {
        switch status.lowercased() {
        case "running", "accepted", "processing":
            return Color("Accent")
        case "pending", "created":
            return Color("Yellow")
        case "stopped":
            return Color("Red")
        case "disabled":
            return Color("Red").opacity(0.7)
        default:
            return .gray
        }
    }

    var body: some View {
        Text(status.uppercased())
            .font(.system(size: 11, weight: .bold))
            .foregroundColor(.white)
            .padding(.horizontal, 10)
            .padding(.vertical, 4)
            .background(color)
            .clipShape(Capsule())
    }
}
