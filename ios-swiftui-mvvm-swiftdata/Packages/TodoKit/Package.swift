// swift-tools-version: 6.0
import PackageDescription

// One module per layer, so the build can check the dependency rule:
// Domain depends on nothing; DataLayer and Presentation depend on Domain and not on each other.
// Build with `--explicit-target-dependency-import-check error` (CI does): without it, SwiftPM still lets a module
// import another one of this package that happens to be built, even if it does not depend on it.
// The app target links all three, and only its App/CompositionRoot.swift imports Domain and DataLayer.
let package = Package(
    name: "TodoKit",
    platforms: [.iOS(.v18), .macOS(.v15)],
    products: [
        .library(name: "Domain", targets: ["Domain"]),
        .library(name: "DataLayer", targets: ["DataLayer"]),
        .library(name: "Presentation", targets: ["Presentation"]),
    ],
    targets: [
        .target(name: "Domain"),
        .target(name: "DataLayer", dependencies: ["Domain"]),
        .target(name: "Presentation", dependencies: ["Domain"]),
        // Test doubles shared by the test targets. No product includes it, so the app never links it.
        .target(name: "Fakes", dependencies: ["Domain", "DataLayer"], path: "Tests/Fakes"),
        .testTarget(name: "DomainTests", dependencies: ["Domain", "Fakes"]),
        .testTarget(name: "DataLayerTests", dependencies: ["Domain", "DataLayer", "Fakes"]),
        .testTarget(name: "PresentationTests", dependencies: ["Domain", "Presentation", "Fakes"]),
    ],
    swiftLanguageModes: [.v6]
)
