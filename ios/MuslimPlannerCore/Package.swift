// swift-tools-version: 6.0
import PackageDescription

let package = Package(
    name: "MuslimPlannerCore",
    platforms: [
        .iOS(.v16),
        .macOS(.v13),
    ],
    products: [
        .library(
            name: "MuslimPlannerCore",
            targets: ["MuslimPlannerCore"]
        ),
    ],
    targets: [
        .target(
            name: "MuslimPlannerCore",
            dependencies: []
        ),
        .testTarget(
            name: "MuslimPlannerCoreTests",
            dependencies: ["MuslimPlannerCore"]
        ),
    ]
)
