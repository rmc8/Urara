import Foundation
import CoreGraphics
import ImageIO
import UniformTypeIdentifiers

let args = CommandLine.arguments
guard args.count == 3 else {
    fputs("Usage: swift render_phone_mockup.swift <input.png> <output.png>\n", stderr)
    exit(2)
}

let inputURL = URL(fileURLWithPath: args[1])
let outputURL = URL(fileURLWithPath: args[2])

guard let imageSource = CGImageSourceCreateWithURL(inputURL as CFURL, nil),
      let sourceImage = CGImageSourceCreateImageAtIndex(imageSource, 0, nil) else {
    fputs("Could not read image: \(inputURL.path)\n", stderr)
    exit(1)
}

let canvasWidth = 1200
let canvasHeight = 2460
let bytesPerRow = canvasWidth * 4

let colorSpace = CGColorSpaceCreateDeviceRGB()
let bitmapInfo = CGImageAlphaInfo.premultipliedLast.rawValue
guard let cg = CGContext(
    data: nil,
    width: canvasWidth,
    height: canvasHeight,
    bitsPerComponent: 8,
    bytesPerRow: bytesPerRow,
    space: colorSpace,
    bitmapInfo: bitmapInfo
) else {
    fputs("Could not create graphics context\n", stderr)
    exit(1)
}

cg.setAllowsAntialiasing(true)
cg.setShouldAntialias(true)
cg.interpolationQuality = .high
cg.clear(CGRect(x: 0, y: 0, width: canvasWidth, height: canvasHeight))

let screenWidth: CGFloat = 1000
let imageWidth = CGFloat(sourceImage.width)
let imageHeight = CGFloat(sourceImage.height)
let screenHeight = screenWidth * imageHeight / imageWidth
let bezel: CGFloat = 22
let bodyWidth = screenWidth + bezel * 2
let bodyHeight = screenHeight + bezel * 2
let bodyRect = CGRect(
    x: (CGFloat(canvasWidth) - bodyWidth) / 2,
    y: (CGFloat(canvasHeight) - bodyHeight) / 2,
    width: bodyWidth,
    height: bodyHeight
)
let bodyRadius: CGFloat = 118
let screenRect = bodyRect.insetBy(dx: bezel, dy: bezel)
let screenRadius: CGFloat = 92

func fillRounded(_ rect: CGRect, radius: CGFloat) {
    let path = CGPath(roundedRect: rect, cornerWidth: radius, cornerHeight: radius, transform: nil)
    cg.addPath(path)
    cg.fillPath()
}

func strokeRounded(_ rect: CGRect, radius: CGFloat, color: CGColor, width: CGFloat) {
    let path = CGPath(roundedRect: rect, cornerWidth: radius, cornerHeight: radius, transform: nil)
    cg.addPath(path)
    cg.setStrokeColor(color)
    cg.setLineWidth(width)
    cg.strokePath()
}

let bodyPath = CGPath(
    roundedRect: bodyRect,
    cornerWidth: bodyRadius,
    cornerHeight: bodyRadius,
    transform: nil
)

// Soft shadow behind the phone.
cg.saveGState()
cg.setShadow(
    offset: CGSize(width: 0, height: -22),
    blur: 55,
    color: CGColor(red: 0.02, green: 0.03, blue: 0.05, alpha: 0.30)
)
cg.addPath(bodyPath)
cg.setFillColor(CGColor(red: 0.10, green: 0.11, blue: 0.13, alpha: 1))
cg.fillPath()
cg.restoreGState()

// Side buttons (drawn behind the body so they merge into the frame).
let sideButtonColor = CGColor(red: 0.16, green: 0.18, blue: 0.21, alpha: 1)
cg.setFillColor(sideButtonColor)
fillRounded(
    CGRect(x: bodyRect.maxX - 8, y: bodyRect.minY + 705, width: 16, height: 120),
    radius: 8
)
fillRounded(
    CGRect(x: bodyRect.minX - 8, y: bodyRect.minY + 900, width: 16, height: 220),
    radius: 8
)

// Phone body with a dark metallic gradient.
let bodyColors = [
    CGColor(red: 0.24, green: 0.27, blue: 0.32, alpha: 1),
    CGColor(red: 0.13, green: 0.15, blue: 0.18, alpha: 1),
    CGColor(red: 0.07, green: 0.08, blue: 0.10, alpha: 1),
] as CFArray
if let bodyGradient = CGGradient(colorsSpace: colorSpace, colors: bodyColors, locations: [0, 0.42, 1]) {
    cg.saveGState()
    cg.addPath(bodyPath)
    cg.clip()
    cg.drawLinearGradient(
        bodyGradient,
        start: CGPoint(x: 0, y: bodyRect.maxY),
        end: CGPoint(x: 0, y: bodyRect.minY),
        options: []
    )
    cg.restoreGState()
}

// Thin highlight around the outer edge.
strokeRounded(
    bodyRect.insetBy(dx: 1, dy: 1),
    radius: bodyRadius - 1,
    color: CGColor(red: 1, green: 1, blue: 1, alpha: 0.10),
    width: 2
)

// Screen content.
cg.saveGState()
let screenPath = CGPath(
    roundedRect: screenRect,
    cornerWidth: screenRadius,
    cornerHeight: screenRadius,
    transform: nil
)
cg.addPath(screenPath)
cg.clip()
cg.draw(sourceImage, in: screenRect)
cg.restoreGState()

// Dark rim around the screen.
strokeRounded(
    screenRect,
    radius: screenRadius,
    color: CGColor(red: 0.03, green: 0.04, blue: 0.05, alpha: 0.85),
    width: 4
)

// In-screen camera cutout.
let cameraCenter = CGPoint(x: screenRect.midX, y: screenRect.maxY - 42)
let cameraRadius: CGFloat = 13
cg.setFillColor(CGColor(red: 0.02, green: 0.02, blue: 0.03, alpha: 1))
cg.fillEllipse(
    in: CGRect(
        x: cameraCenter.x - cameraRadius,
        y: cameraCenter.y - cameraRadius,
        width: cameraRadius * 2,
        height: cameraRadius * 2
    )
)
cg.setStrokeColor(CGColor(red: 1, green: 1, blue: 1, alpha: 0.10))
cg.setLineWidth(2)
cg.strokeEllipse(
    in: CGRect(
        x: cameraCenter.x - cameraRadius - 2,
        y: cameraCenter.y - cameraRadius - 2,
        width: (cameraRadius + 2) * 2,
        height: (cameraRadius + 2) * 2
    )
)

guard let outputImage = cg.makeImage(),
      let destination = CGImageDestinationCreateWithURL(
          outputURL as CFURL,
          UTType.png.identifier as CFString,
          1,
          nil
      ) else {
    fputs("Could not create output image\n", stderr)
    exit(1)
}
CGImageDestinationAddImage(destination, outputImage, nil)
guard CGImageDestinationFinalize(destination) else {
    fputs("Could not write PNG: \(outputURL.path)\n", stderr)
    exit(1)
}
