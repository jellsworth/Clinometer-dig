import XCTest
@testable import Clinometer

/// Checks the Swift math against shared/test-vectors/grade-math.csv — the same
/// vectors the Android unit tests use — so both platforms are proven to compute
/// identical readings.
///
/// Setup (one time, in Xcode): File → New → Target → Unit Testing Bundle,
/// name it "ClinometerTests", target to be tested "Clinometer". Then delete
/// the sample test file Xcode creates; this folder's files are picked up.
final class GradeMathTests: XCTestCase {

    private func loadVectors() throws -> [[String]] {
        let repoRoot = URL(fileURLWithPath: #filePath)
            .deletingLastPathComponent()   // ClinometerTests
            .deletingLastPathComponent()   // ios
            .deletingLastPathComponent()   // repo root
        let url = repoRoot.appendingPathComponent("shared/test-vectors/grade-math.csv")
        let text = try String(contentsOf: url, encoding: .utf8)
        return text.split(separator: "\n")
            .map(String.init)
            .filter { !$0.isEmpty && !$0.hasPrefix("#") }
            .dropFirst()   // header
            .map { $0.split(separator: ",").map(String.init) }
    }

    func testSharedVectorsMatch() throws {
        let rows = try loadVectors()
        XCTAssertGreaterThanOrEqual(rows.count, 10)
        for f in rows {
            let name = f[0]
            let gx = Double(f[1])!, gy = Double(f[2])!, gz = Double(f[3])!
            let elevation = GradeMath.elevationDegrees(gx: gx, gy: gy, gz: gz)
            XCTAssertEqual(elevation, Double(f[4])!, accuracy: 1e-4, "\(name) elevation")
            XCTAssertEqual(GradeMath.rollDegrees(gx: gx, gy: gy), Double(f[5])!, accuracy: 1e-4, "\(name) roll")
            let grade = Double(f[6])!
            XCTAssertEqual(GradeMath.percentGrade(fromDegrees: elevation), grade,
                           accuracy: max(1e-4, abs(grade) * 1e-5), "\(name) grade")
        }
    }

    func testFormatIsSignedAndFixedWidth() {
        XCTAssertEqual(Format.signed(8.4), "+08.4")
        XCTAssertEqual(Format.signed(-12.0), "-12.0")
        XCTAssertEqual(Format.signed(-0.01), "+00.0")
    }
}
