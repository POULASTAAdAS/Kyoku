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

            ScrollView {
                if state.isLoading {
                    PlaylistLoadingView()
                } else {
                    LazyVStack(spacing: AppDimens.Spacing.small) {
                        ForEach(state.playlists, id: \.id) { playlist in
                            
                        }
                    }
                }
            }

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

    fileprivate func PlaylistLoadingView() -> ForEach<
        Range<Int>, Int, some View
    > {
        return ForEach(0..<4, id: \.self) { _ in
            HStack(spacing: AppDimens.Spacing.medium) {
                // Playlist thumbnail
                AppShapes.medium
                    .fill(AppColors.surfaceContainerHighest)
                    .frame(
                        width: AppDimens.Component.extraLarge,
                        height: AppDimens.Component.extraLarge
                    )
                    .shimmerEffect()

                // Playlist title and subtitle
                VStack(
                    alignment: .leading,
                    spacing: AppDimens.Spacing.small
                ) {
                    AppShapes.small
                        .fill(AppColors.surfaceContainerHighest)
                        .frame(width: 160, height: 14)
                        .shimmerEffect()

                    AppShapes.small
                        .fill(AppColors.surfaceContainerHighest)
                        .frame(width: 80, height: 10)
                        .shimmerEffect()
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .frame(height: AppDimens.Component.extraLarge)
            .padding(AppDimens.Spacing.small)
            .background(AppColors.secondaryContainer)
            .clipShape(AppShapes.large)
            .padding(.vertical, AppDimens.Spacing.extraSmall)
        }
    }
}

#Preview {
    ImportPlaylistView()
        .environment(Router<SetupRoute>())
}
