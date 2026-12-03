// swift-tools-version: 5.9
import PackageDescription
let package = Package(
  name: "_multiplatform",
  platforms: [
    .iOS("15.0")
  ],
  products: [
    .library(
      name: "_multiplatform",
      type: .none,
      targets: ["_multiplatform"]
    )
  ],
  dependencies: [
    .package(
      url: "https://github.com/firebase/firebase-ios-sdk.git",
      exact: "13.2.0"
    )
  ],
  targets: [
    .target(
      name: "_multiplatform",
      dependencies: [
        .product(
          name: "FirebaseCrashlytics",
          package: "firebase-ios-sdk"
        )
      ]
    )
  ]
)
