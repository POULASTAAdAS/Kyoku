import SwiftUI

private enum ShimmerConstants {
    static let duration: TimeInterval = 1.6
    static let bandWidthFraction: CGFloat = 0.6
}

struct ShimmerEffect: ViewModifier {
    let baseColor = AppColors.surfaceContainer
    let highlightColor = AppColors.surface

    func body(content: Content) -> some View {
        GeometryReader { geo in
            let frame = geo.frame(in: .global)
            let windowWidth = geo.size.width

            content
                .overlay {
                    TimelineView(.animation) { timeline in
                        let elapsed = timeline.date
                            .timeIntervalSinceReferenceDate

                        let progress = CGFloat(
                            elapsed.truncatingRemainder(
                                dividingBy: ShimmerConstants.duration
                            ) / ShimmerConstants.duration
                        )

                        let bandWidth =
                            windowWidth * ShimmerConstants.bandWidthFraction

                        let bandStart =
                            -bandWidth
                            + progress * (windowWidth + bandWidth)

                        Canvas { context, size in
                            let gradient = Gradient(colors: [
                                baseColor,
                                highlightColor,
                                baseColor,
                            ])

                            let shading = GraphicsContext.Shading
                                .linearGradient(
                                    gradient,
                                    startPoint: CGPoint(
                                        x: bandStart - frame.minX,
                                        y: 0
                                    ),
                                    endPoint: CGPoint(
                                        x: bandStart + bandWidth - frame.minX,
                                        y: size.height
                                    )
                                )

                            context.fill(
                                Path(
                                    CGRect(origin: .zero, size: size)
                                ),
                                with: shading
                            )
                        }
                    }
                }
                .clipShape(RoundedRectangle(cornerRadius: 16))
        }
    }
}

extension View {
    func shimmerEffect() -> some View {
        modifier(ShimmerEffect())
    }
}
