import SwiftUI
import UIKit

private enum ShimmerConstants {
    static let duration: TimeInterval = 1.6
    static let bandWidthFraction: CGFloat = 0.6
}

/// Draws an animated shimmer over the view's bounds for loading placeholders.
///
/// Matches Compose's `Modifier.shimmerEffect`: every shimmering view shares a single band
/// sweeping across the window width, driven by the wall clock and placed in global coordinates
/// so separate placeholders stay in sync.
///
/// `GeometryReader` is intentionally placed inside `.overlay` (not wrapping `content`) so it
/// does not become greedy and expand the view's layout size. `.mask(content)` preserves the
/// caller's shape and corner radius instead of forcing a fixed clip shape.
struct ShimmerEffect: ViewModifier {
    private let baseColor = AppColors.surfaceContainerHighest
    private let highlightColor = AppColors.surfaceBright

    func body(content: Content) -> some View {
        // Draw the shimmer on top of `content` using `.overlay`.
        // Putting `GeometryReader` *inside* `.overlay` is a key SwiftUI pattern:
        // `.overlay` is strictly constrained to `content`'s size, so the greedy
        // `GeometryReader` only fills `content` instead of expanding the whole layout.
        content
            .overlay {
                GeometryReader { geo in
                    // Position of this view on the screen (global coordinates),
                    // used to align the shimmer band across multiple separate views.
                    let frame = geo.frame(in: .global)
                    let windowWidth = Self.windowWidth

                    // `TimelineView(.animation)` redraws on every display frame,
                    // driving the shimmer from the current clock time so all views stay in sync.
                    TimelineView(.animation) { timeline in
                        let elapsed = timeline.date
                            .timeIntervalSinceReferenceDate

                        // Normalized loop progress in 0..<1 over `ShimmerConstants.duration`.
                        let progress = CGFloat(
                            elapsed.truncatingRemainder(
                                dividingBy: ShimmerConstants.duration
                            ) / ShimmerConstants.duration
                        )

                        let bandWidth =
                            windowWidth * ShimmerConstants.bandWidthFraction

                        // Band start in global coordinates, shifted into this view's local space.
                        let bandStart =
                            -bandWidth
                            + progress * (windowWidth + bandWidth)
                            - frame.minX

                        // `Canvas` gives lightweight 2D drawing for the moving gradient.
                        Canvas { context, size in
                            let gradient = Gradient(colors: [
                                baseColor,
                                highlightColor,
                                baseColor,
                            ])

                            // Horizontal gradient (y = 0 at both ends) matching Compose.
                            let shading = GraphicsContext.Shading
                                .linearGradient(
                                    gradient,
                                    startPoint: CGPoint(x: bandStart, y: 0),
                                    endPoint: CGPoint(
                                        x: bandStart + bandWidth,
                                        y: 0
                                    )
                                )

                            context.fill(
                                Path(CGRect(origin: .zero, size: size)),
                                with: shading
                            )
                        }
                    }
                }
            }
            // Clip the rectangular shimmer overlay to the exact shape of `content`
            // (e.g. `AppShapes.medium`, `AppShapes.small`, `Circle`, etc.).
            .mask(content)
    }

    // Active window width from UIKit's window scene (fallback 400pt for previews/headless).
    private static var windowWidth: CGFloat {
        (UIApplication.shared.connectedScenes.first as? UIWindowScene)?
            .screen.bounds.width ?? 400
    }
}

extension View {
    func shimmerEffect() -> some View {
        modifier(ShimmerEffect())
    }
}
