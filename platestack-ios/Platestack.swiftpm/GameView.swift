import SwiftUI
import WebKit
import CoreMotion
import AVFoundation
import UIKit

/// The game itself is Resources/index.html, shown full screen in a web view.
/// This shell supplies the phone's gravity reading, haptics, sound that plays
/// with the silent switch on, and a screen that stays awake.
struct GameView: UIViewRepresentable {

    func makeCoordinator() -> Coordinator { Coordinator() }

    func makeUIView(context: Context) -> WKWebView {
        let config = WKWebViewConfiguration()
        config.allowsInlineMediaPlayback = true
        config.mediaTypesRequiringUserActionForPlayback = []
        config.userContentController.add(context.coordinator, name: "platestack")

        let web = WKWebView(frame: .zero, configuration: config)
        web.isOpaque = false
        web.backgroundColor = UIColor(red: 0.04, green: 0.03, blue: 0.02, alpha: 1)
        web.scrollView.backgroundColor = web.backgroundColor
        web.scrollView.isScrollEnabled = false
        web.scrollView.bounces = false
        web.scrollView.contentInsetAdjustmentBehavior = .never

        #if SWIFT_PACKAGE
        let page = Bundle.module.url(forResource: "index", withExtension: "html")
            ?? Bundle.main.url(forResource: "index", withExtension: "html")
        #else
        let page = Bundle.main.url(forResource: "index", withExtension: "html")
        #endif
        if let page {
            web.loadFileURL(page, allowingReadAccessTo: page.deletingLastPathComponent())
        }

        try? AVAudioSession.sharedInstance().setCategory(.playback, options: [.mixWithOthers])
        try? AVAudioSession.sharedInstance().setActive(true)
        UIApplication.shared.isIdleTimerDisabled = true

        context.coordinator.start(web)
        return web
    }

    func updateUIView(_ uiView: WKWebView, context: Context) {}

    static func dismantleUIView(_ uiView: WKWebView, coordinator: Coordinator) {
        coordinator.stop()
    }

    final class Coordinator: NSObject, WKScriptMessageHandler {
        private let motion = CMMotionManager()
        private weak var web: WKWebView?
        private let light = UIImpactFeedbackGenerator(style: .medium)
        private let heavy = UIImpactFeedbackGenerator(style: .heavy)
        private var observers: [NSObjectProtocol] = []

        func start(_ web: WKWebView) {
            self.web = web
            startMotion()
            let nc = NotificationCenter.default
            observers.append(nc.addObserver(forName: UIApplication.didBecomeActiveNotification, object: nil, queue: .main) { [weak self] _ in
                self?.startMotion()
                self?.web?.evaluateJavaScript("window.__appPause&&window.__appPause(false)", completionHandler: nil)
            })
            observers.append(nc.addObserver(forName: UIApplication.willResignActiveNotification, object: nil, queue: .main) { [weak self] _ in
                self?.motion.stopDeviceMotionUpdates()
                self?.web?.evaluateJavaScript("window.__appPause&&window.__appPause(true)", completionHandler: nil)
            })
        }

        func stop() {
            motion.stopDeviceMotionUpdates()
            observers.forEach { NotificationCenter.default.removeObserver($0) }
            observers.removeAll()
        }

        private func startMotion() {
            guard motion.isDeviceMotionAvailable, !motion.isDeviceMotionActive else { return }
            motion.deviceMotionUpdateInterval = 1.0 / 60.0
            motion.startDeviceMotionUpdates(to: .main) { [weak self] data, _ in
                guard let g = data?.gravity, let web = self?.web else { return }
                // Screen up and flat = (0,0). Right edge lowered = +x. Bottom edge lowered = +y.
                let x = g.x
                let y = -g.y
                web.evaluateJavaScript(
                    String(format: "window.__nativeTilt&&window.__nativeTilt(%.4f,%.4f)", x, y),
                    completionHandler: nil)
            }
        }

        /// Messages from the game: { vibrate: [milliseconds, ...] }
        func userContentController(_ userContentController: WKUserContentController, didReceive message: WKScriptMessage) {
            guard let body = message.body as? [String: Any],
                  let pattern = body["vibrate"] as? [Any] else { return }
            let total = pattern.compactMap { ($0 as? NSNumber)?.doubleValue }.reduce(0, +)
            if total > 100 {
                heavy.impactOccurred()
                DispatchQueue.main.asyncAfter(deadline: .now() + 0.12) { [weak self] in self?.heavy.impactOccurred() }
                DispatchQueue.main.asyncAfter(deadline: .now() + 0.3) { [weak self] in self?.heavy.impactOccurred() }
            } else {
                light.impactOccurred()
            }
        }
    }
}
