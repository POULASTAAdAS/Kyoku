import SwiftUI

/// Standalone text field matching the look of `AuthTextField` inside an inset-grouped `Form`:
/// `secondarySystemGroupedBackground` surface, `AppDimens.Component.control` minimum height,
/// leading SF Symbol, text or secure input, optional visibility toggle, and optional error footer.
struct CommonTextField: View {
    let label: String
    var systemImage: String? = nil
    let value: String
    let onChange: (String) -> Void
    var isError = false
    var errorMessage: String? = nil
    var isSecure = false
    var isSecureTextVisible = false
    var onToggleSecureTextVisibility: (() -> Void)? = nil

    var body: some View {
        VStack(alignment: .leading, spacing: AppDimens.Spacing.small) {
            HStack(spacing: AppDimens.Spacing.medium) {
                if let systemImage {
                    Image(systemName: systemImage)
                        .symbolRenderingMode(.hierarchical)
                        .foregroundStyle(
                            isError ? AppColors.error : AppColors.primary
                        )
                        .frame(width: AppDimens.Icon.medium)
                        .accessibilityHidden(true)
                }

                input

                if isSecure, let onToggleSecureTextVisibility {
                    Button(action: onToggleSecureTextVisibility) {
                        Image(
                            systemName: isSecureTextVisible
                                ? "eye.slash" : "eye"
                        )
                        .symbolRenderingMode(.hierarchical)
                        .contentTransition(.symbolEffect(.replace))
                    }
                    .buttonStyle(.borderless)
                    .foregroundStyle(.secondary)
                    .accessibilityLabel(
                        isSecureTextVisible ? "Hide password" : "Show password"
                    )
                }
            }
            .padding(.horizontal, AppDimens.Layout.contentPadding)
            .frame(minHeight: AppDimens.Component.control)
            .background(
                Color(uiColor: .secondarySystemGroupedBackground),
                in: AppShapes.extraLarge
            )

            if isError, let errorMessage, !errorMessage.isEmpty {
                Label(errorMessage, systemImage: "exclamationmark.circle.fill")
                    .appTextStyle(.bodySmall)
                    .foregroundStyle(AppColors.error)
                    .padding(.horizontal, AppDimens.Spacing.extraSmall)
                    .transition(.opacity.combined(with: .move(edge: .top)))
            }
        }
        .animation(.snappy, value: isError)
        .animation(.snappy, value: errorMessage)
    }

    @ViewBuilder
    private var input: some View {
        // UIKit re-sends the unchanged text when the field loses focus; forwarding it would make the
        // viewmodel treat it as an edit and clear a validation error set by the same tap.
        let text = Binding(
            get: { value },
            set: { if $0 != value { onChange($0) } }
        )

        if isSecure && !isSecureTextVisible {
            SecureField(label, text: text)
        } else {
            TextField(label, text: text)
        }
    }
}

#Preview("Default & Error States") {
    @Previewable @State var url = ""
    @Previewable @State var password = "abc"
    @Previewable @State var isPasswordVisible = false

    VStack(spacing: AppDimens.Spacing.large) {
        CommonTextField(
            label: "Playlist URL",
            systemImage: "link",
            value: url,
            onChange: { url = $0 }
        )

        CommonTextField(
            label: "Password",
            systemImage: "lock",
            value: password,
            onChange: { password = $0 },
            isError: true,
            errorMessage: "Use 8+ characters",
            isSecure: true,
            isSecureTextVisible: isPasswordVisible,
            onToggleSecureTextVisibility: { isPasswordVisible.toggle() }
        )
    }
    .padding(AppDimens.Layout.contentPadding)
    .frame(maxWidth: .infinity, maxHeight: .infinity)
    .background(AppColors.background)
    .tint(AppColors.primary)
}
