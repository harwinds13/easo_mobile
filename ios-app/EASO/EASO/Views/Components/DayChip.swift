import SwiftUI

enum DayChipState {
    case neutral
    case preferred
    case nonPreferred

    var backgroundColor: Color {
        switch self {
        case .neutral:     return Color("Surface")
        case .preferred:   return Color("Accent")
        case .nonPreferred: return Color("Red")
        }
    }

    var textColor: Color {
        switch self {
        case .neutral:     return .gray
        case .preferred:   return .white
        case .nonPreferred: return .white
        }
    }
}

struct DayChip: View {
    let label: String
    let state: DayChipState
    let onTap: () -> Void

    var body: some View {
        Button(action: onTap) {
            Text(label)
                .font(.system(size: 13, weight: .medium))
                .foregroundColor(state.textColor)
                .padding(.horizontal, 14)
                .padding(.vertical, 8)
                .background(state.backgroundColor)
                .clipShape(Capsule())
                .overlay(
                    Capsule()
                        .stroke(Color("Border"), lineWidth: state == .neutral ? 1 : 0)
                )
        }
        .buttonStyle(.plain)
    }
}
