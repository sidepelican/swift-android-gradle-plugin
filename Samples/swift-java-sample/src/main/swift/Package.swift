// swift-tools-version: 6.4
import PackageDescription

let package = Package(
    name: "RockPaperScissors",
    platforms: [.macOS(.v15)],
    products: [.library(name: "RockPaperScissors", type: .dynamic, targets: ["RockPaperScissors"])],
    dependencies: [
        .package(path: "../../../swift-java")
    ],
    targets: [
        .target(
            name: "RockPaperScissors",
            dependencies: [.product(name: "SwiftJavaStatic", package: "swift-java")],
            exclude: ["swift-java.config"],
            plugins: [.plugin(name: "JExtractSwiftPlugin", package: "swift-java")]
        )
    ]
)
