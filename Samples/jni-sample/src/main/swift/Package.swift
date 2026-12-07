// swift-tools-version: 6.4
import PackageDescription

let package = Package(
    name: "AndroidSwiftApp",
    products: [
        .library(name: "AndroidSwiftJNI", type: .dynamic, targets: ["AndroidSwiftJNI"])
    ],
    targets: [
        .target(name: "AndroidSwiftJNI")
    ]
)
