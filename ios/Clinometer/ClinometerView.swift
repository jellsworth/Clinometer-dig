// PARITY: twin of android/app/src/main/java/dev/trailtools/clinometer/ClinometerScreen.kt
// (volume keys and start/stop lifecycle live in MainActivity.kt on Android)
import AVKit
import SwiftUI

struct ClinometerView: View {
    @State private var motion = InclinometerModel()
    @State private var camera = CameraController()
    @State private var showingHelp = false
    @Environment(\.scenePhase) private var scenePhase

    private let zoomSteps: [CGFloat] = [1, 2, 4]

    var body: some View {
        GeometryReader { geo in
            let full = geo.size.height + geo.safeAreaInsets.top + geo.safeAreaInsets.bottom
            let tapeHeight = min(Theme.maxTapeHeight, full * 0.36)

            ZStack {
                // 1. Camera — the sighting scope.
                cameraLayer
                    .ignoresSafeArea()

                // 2. Scale drum, vertically centered on the line of sight.
                ScaleTapeView(elevation: motion.elevation)
                    .frame(width: Theme.tapeWidth, height: tapeHeight)
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .trailing)
                    .padding(.trailing, 12)
                    .ignoresSafeArea()

                // 3. Reticle on top, so the hairline crosses the scale.
                ReticleView(roll: motion.roll, isHeld: motion.isHeld)
                    .ignoresSafeArea()

                // 4. Status strip and instrument panel.
                VStack(spacing: 0) {
                    statusStrip
                    HStack {
                        infoButton
                        Spacer()
                    }
                    .padding(.leading, 16)
                    .padding(.top, 10)
                    Spacer()
                    instrumentPanel
                }

                // 5. How-to panel, above everything else.
                if showingHelp {
                    helpPanel
                }
            }
        }
        .background(Theme.housing)
        .preferredColorScheme(.dark)
        .statusBarHidden(true)
        .persistentSystemOverlays(.hidden)
        // Volume buttons (and the Camera Control button) toggle HOLD,
        // so pressing the screen doesn't knock the phone off target.
        .onCameraCaptureEvent { event in
            if event.phase == .ended { motion.toggleHold() }
        }
        .sensoryFeedback(.impact(weight: .medium), trigger: motion.isHeld)
        .sensoryFeedback(.impact(weight: .medium), trigger: motion.isZeroed)
        .onAppear(perform: start)
        .onDisappear(perform: stop)
        .onChange(of: scenePhase) { _, phase in
            if phase == .active { start() } else { stop() }
        }
    }

    // MARK: - Layers

    @ViewBuilder private var cameraLayer: some View {
        switch camera.status {
        case .running, .idle:
            CameraPreview(session: camera.session)
        case .denied:
            placeholder("CAMERA ACCESS OFF", "Enable camera access in Settings to use the sighting scope.")
        case .unavailable:
            placeholder("NO CAMERA", "The sighting scope needs a device with a rear camera.")
        }
    }

    private func placeholder(_ title: String, _ detail: String) -> some View {
        ZStack {
            Theme.housing
            VStack(spacing: 8) {
                Text(title).engravedLabel()
                Text(detail)
                    .font(.footnote)
                    .foregroundStyle(Theme.label)
                    .multilineTextAlignment(.center)
                    .frame(maxWidth: 200)
            }
            // Shift content left so it doesn't overlap the scale drum
            // (112pt wide + 12pt trailing padding = ~124pt from right edge).
            .padding(.trailing, 128)
            .offset(y: -140)
        }
    }

    // MARK: - Help

    private static let helpSteps: [(title: String, body: String)] = [
        ("Sight", "Hold the phone upright and look through the camera. Put the orange hairline on a target at your own eye height — a marked point on an assistant, or a ribbon on a stake. A dashed amber line warns that the phone is rolled sideways."),
        ("Hold", "Wait for the status to read STEADY, then tap HOLD (or press a volume button) to freeze the reading. Tap RELEASE to go live again."),
        ("Read", "GRADE % is rise ÷ run × 100 — the same slope you would read on the percent scale of a mechanical clinometer. ANGLE shows it in degrees."),
        ("Zero", "To calibrate, stand on level ground, aim at a mark at your lens height and tap ZERO. The offset is saved; tap CLEAR to remove it."),
    ]

    private var infoButton: some View {
        Button { showingHelp = true } label: {
            Text("i")
                .font(Theme.mono(16, weight: .bold))
                .foregroundStyle(Theme.readout)
                .frame(width: 30, height: 30)
                .background(Circle().fill(Theme.housing.opacity(0.82)))
                .overlay(Circle().strokeBorder(Theme.bezel, lineWidth: 1))
        }
        .accessibilityLabel("How to use")
    }

    private var helpPanel: some View {
        ZStack {
            Color.black.opacity(0.6)
                .ignoresSafeArea()
                .onTapGesture { showingHelp = false }

            VStack(alignment: .leading, spacing: 14) {
                HStack {
                    Text("How to use").engravedLabel(Theme.readout)
                    Spacer()
                    Button { showingHelp = false } label: {
                        Image(systemName: "checkmark")
                            .font(.system(size: 15, weight: .bold))
                            .foregroundStyle(Theme.ink)
                            .frame(width: 34, height: 34)
                            .background(Circle().fill(Theme.accent))
                    }
                    .accessibilityLabel("Close")
                }
                Text("Use the phone as a sighting clinometer: it replaces the handheld mechanical one for measuring trail grade.")
                    .font(.footnote)
                    .foregroundStyle(Theme.label)
                ScrollView {
                    VStack(alignment: .leading, spacing: 12) {
                        ForEach(Array(Self.helpSteps.enumerated()), id: \.offset) { index, step in
                            VStack(alignment: .leading, spacing: 3) {
                                Text("\(index + 1). \(step.title)").engravedLabel(Theme.accent)
                                Text(step.body)
                                    .font(.footnote)
                                    .foregroundStyle(Theme.readout)
                            }
                        }
                    }
                }
            }
            .padding(18)
            .frame(maxWidth: 340, maxHeight: 520)
            .background(RoundedRectangle(cornerRadius: 10, style: .continuous).fill(Theme.panel))
            .overlay(RoundedRectangle(cornerRadius: 10, style: .continuous).strokeBorder(Theme.bezel, lineWidth: 1))
            .padding(24)
        }
    }

    // MARK: - Status strip

    private var statusStrip: some View {
        HStack(spacing: 14) {
            indicator(
                label: motion.isHeld ? "HOLD" : (motion.isSteady ? "STEADY" : "SETTLING"),
                color: motion.isHeld ? Theme.accent : (motion.isSteady ? Theme.ok : Theme.warn)
            )
            Spacer()
            field("ROLL", String(format: "%4.1f°", abs(motion.roll)))
            field("ZERO", Format.signed(GradeMath.percentGrade(fromDegrees: motion.zeroOffset)) + "% / " + Format.signed(motion.zeroOffset, decimals: 2) + "°")
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 10)
        .background(Theme.housing.opacity(0.82))
        .overlay(alignment: .bottom) { Rectangle().fill(Theme.bezelDark).frame(height: 1) }
    }

    private func indicator(label: String, color: Color) -> some View {
        HStack(spacing: 6) {
            Circle().fill(color).frame(width: 7, height: 7)
                .shadow(color: color.opacity(0.8), radius: 3)
            Text(label).engravedLabel(Theme.readout)
        }
    }

    private func field(_ label: String, _ value: String) -> some View {
        HStack(spacing: 5) {
            Text(label).engravedLabel()
            Text(value).font(Theme.mono(12, weight: .medium)).foregroundStyle(Theme.readout)
        }
    }

    // MARK: - Instrument panel

    private var instrumentPanel: some View {
        VStack(spacing: 14) {
            readouts
            controls
        }
        .padding(.horizontal, 16)
        .padding(.top, 14)
        .padding(.bottom, 8)
        .background(
            Theme.panel
                .overlay(alignment: .top) { Rectangle().fill(Theme.bezel).frame(height: 1) }
                .ignoresSafeArea(edges: .bottom)
        )
    }

    private var readouts: some View {
        let valueColor = motion.isHeld ? Theme.accent : Theme.readout
        let available = motion.isAvailable

        return HStack(alignment: .lastTextBaseline) {
            VStack(alignment: .leading, spacing: 2) {
                Text("Grade").engravedLabel()
                HStack(alignment: .lastTextBaseline, spacing: 4) {
                    Text(available ? Format.signed(motion.grade) : "--.-")
                        .font(Theme.mono(52, weight: .medium))
                        .monospacedDigit()
                        .foregroundStyle(valueColor)
                    Text("%").font(Theme.mono(22)).foregroundStyle(Theme.label)
                }
            }
            Spacer()
            VStack(alignment: .trailing, spacing: 2) {
                Text("Angle").engravedLabel()
                HStack(alignment: .lastTextBaseline, spacing: 2) {
                    Text(available ? Format.signed(motion.elevation) : "--.-")
                        .font(Theme.mono(28, weight: .medium))
                        .foregroundStyle(valueColor)
                    Text("°").font(Theme.mono(20)).foregroundStyle(Theme.label)
                }
            }
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("Grade")
        .accessibilityValue(String(format: "%.1f percent, %.1f degrees", motion.grade, motion.elevation))
    }

    private var controls: some View {
        HStack(spacing: 10) {
            Button { motion.toggleZero() } label: {
                Text(motion.isZeroed ? "Clear" : "Zero").frame(width: 64, height: 48)
            }
            .buttonStyle(InstrumentButtonStyle(prominent: true, active: motion.isZeroed, tint: Theme.zero))

            HStack(spacing: 0) {
                ForEach(zoomSteps, id: \.self) { step in
                    let selected = abs(camera.zoom - step) < 0.01
                    Button { camera.setZoom(step) } label: {
                        Text("\(Int(step))×")
                            .frame(maxWidth: .infinity, minHeight: 48)
                            .foregroundStyle(selected ? Theme.ink : Theme.readout)
                            .background(selected ? Theme.scale : Color.clear)
                    }
                }
            }
            .font(Theme.mono(14, weight: .semibold))
            .background(Theme.housing)
            .clipShape(RoundedRectangle(cornerRadius: 6, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 6, style: .continuous).strokeBorder(Theme.bezel, lineWidth: 1))

            Button { motion.toggleHold() } label: {
                Text(motion.isHeld ? "Release" : "Hold")
                    .frame(width: 96, height: 48)
            }
            .buttonStyle(InstrumentButtonStyle(prominent: true, active: motion.isHeld))
        }
    }

    // MARK: - Lifecycle

    private func start() {
        UIApplication.shared.isIdleTimerDisabled = true
        motion.start()
        camera.start()
    }

    private func stop() {
        UIApplication.shared.isIdleTimerDisabled = false
        motion.stop()
        camera.stop()
    }
}

/// Machined-looking button: dark face, light bezel, engraved caps label.
struct InstrumentButtonStyle: ButtonStyle {
    var prominent = false
    var active = false
    var tint: Color = Theme.accent

    func makeBody(configuration: Configuration) -> some View {
        let fill: Color = active ? tint : (prominent ? Theme.bezelDark : Theme.housing)
        let text: Color = active ? Theme.ink : (prominent ? tint : Theme.readout)
        return configuration.label
            .font(Theme.mono(14, weight: .bold))
            .tracking(1.4)
            .textCase(.uppercase)
            .foregroundStyle(text)
            .background(
                RoundedRectangle(cornerRadius: 6, style: .continuous)
                    .fill(fill)
                    .brightness(configuration.isPressed ? 0.08 : 0)
            )
            .overlay(
                RoundedRectangle(cornerRadius: 6, style: .continuous)
                    .strokeBorder(active ? tint : Theme.bezel, lineWidth: 1)
            )
    }
}

#Preview {
    ClinometerView()
}
