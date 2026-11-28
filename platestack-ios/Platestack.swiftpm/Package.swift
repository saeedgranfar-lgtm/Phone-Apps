// swift-tools-version: 5.9

// Platestack for iPhone and iPad.
// Open this folder in Xcode (Mac) or Swift Playgrounds (Mac or iPad) and press Run.

import PackageDescription
import AppleProductTypes

let package = Package(
    name: "Platestack",
    platforms: [
        .iOS("16.0")
    ],
    products: [
        .iOSApplication(
            name: "Platestack",
            targets: ["AppModule"],
            bundleIdentifier: "com.platestack.game",
            teamIdentifier: "",
            displayVersion: "1.23",
            bundleVersion: "28",
            appIcon: .asset("AppIcon"),
            accentColor: .presetColor(.orange),
            supportedDeviceFamilies: [
                .phone,
                .pad
            ],
            supportedInterfaceOrientations: [
                .portrait
            ]
        )
    ],
    targets: [
        .executableTarget(
            name: "AppModule",
            path: ".",
            resources: [
                .process("Resources")
            ]
        )
    ]
)
