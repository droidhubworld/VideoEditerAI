import Vision
import AppKit
for path in CommandLine.arguments.dropFirst() {
  guard let i = NSImage(contentsOfFile: path), let c = i.cgImage(forProposedRect: nil, context: nil, hints: nil) else { continue }
  let r = VNRecognizeTextRequest(); r.recognitionLevel = .accurate; r.usesLanguageCorrection = false
  try? VNImageRequestHandler(cgImage: c).perform([r])
  for o in r.results ?? [] { if let t = o.topCandidates(1).first { let b = o.boundingBox; print((path as NSString).lastPathComponent, String(format: "%.3f %.3f %.3f %.3f", b.minX, 1 - b.maxY, b.width, b.height), t.string, separator: "\t") } }
}
