import Foundation
import CoreGraphics
import ImageIO
import UniformTypeIdentifiers

let args = CommandLine.arguments
guard args.count == 3 else {
    fputs("Usage: swift render_store_screenshot.swift <input.png> <output.png>\n", stderr)
    exit(2)
}

let inputURL = URL(fileURLWithPath: args[1])
let outputURL = URL(fileURLWithPath: args[2])

guard let imageSource = CGImageSourceCreateWithURL(inputURL as CFURL, nil),
      let sourceImage = CGImageSourceCreateImageAtIndex(imageSource, 0, nil) else {
    fputs("Could not read image: \(inputURL.path)\n", stderr)
    exit(1)
}

let width = 1080
let height = 1920
let bytesPerRow = width * 4
var pixels = [UInt8](repeating: 0, count: bytesPerRow * height)

let colorSpace = CGColorSpaceCreateDeviceRGB()
let bitmapInfo = CGImageAlphaInfo.noneSkipLast.rawValue
guard let cg = CGContext(
    data: &pixels,
    width: width,
    height: height,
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

let backgroundColors = [
    CGColor(red: 0.973, green: 0.980, blue: 0.992, alpha: 1),
    CGColor(red: 0.933, green: 0.949, blue: 0.973, alpha: 1),
] as CFArray
if let gradient = CGGradient(colorsSpace: colorSpace, colors: backgroundColors, locations: [0, 1]) {
    cg.drawLinearGradient(
        gradient,
        start: CGPoint(x: 0, y: height),
        end: CGPoint(x: 0, y: 0),
        options: []
    )
}

let cardRect = CGRect(x: 50, y: 24, width: 980, height: 1872)
let cardPath = CGPath(roundedRect: cardRect, cornerWidth: 48, cornerHeight: 48, transform: nil)
cg.saveGState()
cg.setShadow(
    offset: CGSize(width: 0, height: -12),
    blur: 40,
    color: CGColor(red: 0.06, green: 0.09, blue: 0.16, alpha: 0.16)
)
cg.addPath(cardPath)
cg.setFillColor(CGColor(red: 1, green: 1, blue: 1, alpha: 1))
cg.fillPath()
cg.restoreGState()

let inset: CGFloat = 12
let availableWidth = cardRect.width - inset * 2
let availableHeight = cardRect.height - inset * 2
let imageWidth = CGFloat(sourceImage.width)
let imageHeight = CGFloat(sourceImage.height)
let scale = min(availableWidth / imageWidth, availableHeight / imageHeight)
let drawWidth = imageWidth * scale
let drawHeight = imageHeight * scale
let drawRect = CGRect(
    x: cardRect.midX - drawWidth / 2,
    y: cardRect.midY - drawHeight / 2,
    width: drawWidth,
    height: drawHeight
)
let screenshotClip = CGPath(roundedRect: drawRect, cornerWidth: 34, cornerHeight: 34, transform: nil)

cg.saveGState()
cg.addPath(screenshotClip)
cg.clip()
cg.draw(sourceImage, in: drawRect)
cg.restoreGState()

cg.saveGState()
cg.addPath(screenshotClip)
cg.setStrokeColor(CGColor(red: 0.06, green: 0.09, blue: 0.16, alpha: 0.08))
cg.setLineWidth(2)
cg.strokePath()
cg.restoreGState()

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
