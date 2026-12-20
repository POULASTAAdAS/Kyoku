//
//  ImportPlaylistView.swift
//  iosApp
//
//  Created by Poulastaa Das on 22/11/26.
//

import ComposeApp
import SwiftUI

struct ImportPlaylistView: View {
    @Environment(Router<SetupRoute>.self) private var router

    @StateObject private var viewmodel = ImportPlaylistViewModel()
    private var state: ImportPlaylistUiState { viewmodel.state }

    private enum Field: Hashable {
        case link
    }
    @FocusState private var focusField: Field?

    var body: some View {
        VStack(spacing: AppDimens.Spacing.medium) {
            (Text("Import your spotify playlist to ")
                + Text("Kyoku").foregroundColor(AppColors.primary))
                .appTextStyle(.headlineMedium)

            HStack(spacing: AppDimens.Spacing.small) {
                CommonTextField(
                    label: "Playlist link",
                    systemImage: "link",
                    value: state.link.value,
                    onChange: viewmodel.onLinkChange,
                    isError: state.link.isError
                )
                .focused($focusField, equals: .link)
                .textContentType(.URL)
                .keyboardType(.URL)
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()
                .submitLabel(.done)
                .onSubmit(send)

                AuthActionButton(
                    isLoading: state.isMakingApiCall,
                    isEnabled: !state.isMakingApiCall,
                    action: send,
                    label: {
                        Text("Import")
                            .appTextStyle(.titleMedium)
                    }
                )
                .fixedSize()
            }

            HStack(spacing: AppDimens.Spacing.small) {
                Rectangle()
                    .fill(
                        LinearGradient(
                            colors: [
                                AppColors.secondary.opacity(0.05),
                                AppColors.secondary,
                            ],
                            startPoint: .leading,
                            endPoint: .trailing
                        )
                    )
                    .frame(height: 1)

                Text("YOUR PLAYLISTS")
                    .appTextStyle(.labelSmall)
                    .foregroundStyle(AppColors.secondary)
                    .tracking(2)
                    .fixedSize()

                Rectangle()
                    .fill(
                        LinearGradient(
                            colors: [
                                AppColors.secondary,
                                AppColors.secondary.opacity(0.05),
                            ],
                            startPoint: .leading,
                            endPoint: .trailing
                        )
                    )
                    .frame(height: 1)
            }
            .frame(maxWidth: .infinity)
            .padding(.horizontal, AppDimens.Layout.contentPadding)

            RoundedRectangle(cornerRadius: 16)
                .frame(height: 120)
                .frame(maxWidth: .infinity)
                .shimmerEffect()
        }.padding(.horizontal, AppDimens.Layout.contentPadding)
            .padding(.top, AppDimens.Spacing.medium)
            .padding(.bottom, AppDimens.Spacing.small)
            .frame(maxWidth: 480)  // readable width on iPad
            .frame(
                maxWidth: .infinity,
                maxHeight: .infinity,
                alignment: .top
            )
            .tint(AppColors.primary)
            .background(AppColors.background)
    }

    // MARK: - Wiring
    private func send() {
        focusField = nil
        viewmodel.onSubmitClick()
    }
}

#Preview {
    ImportPlaylistView()
        .environment(Router<SetupRoute>())
}
