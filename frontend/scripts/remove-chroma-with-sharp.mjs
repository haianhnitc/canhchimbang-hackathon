import sharp from "sharp";

const [input, output] = process.argv.slice(2);
if (!input || !output) throw new Error("Usage: node remove-chroma-with-sharp.mjs <input> <output>");

const image = sharp(input).removeAlpha();
const { data, info } = await image.raw().toBuffer({ resolveWithObject: true });
const result = Buffer.alloc(info.width * info.height * 4);

for (let source = 0, target = 0; source < data.length; source += 3, target += 4) {
  const red = data[source];
  const green = data[source + 1];
  const blue = data[source + 2];
  const distance = Math.sqrt((255 - red) ** 2 + green ** 2 + (255 - blue) ** 2);
  const alpha = Math.max(0, Math.min(1, (distance - 18) / 145));

  if (alpha > 0.04 && alpha < 1) {
    result[target] = Math.max(0, Math.min(255, (red - 255 * (1 - alpha)) / alpha));
    result[target + 1] = Math.max(0, Math.min(255, green / alpha));
    result[target + 2] = Math.max(0, Math.min(255, (blue - 255 * (1 - alpha)) / alpha));
  } else {
    result[target] = red;
    result[target + 1] = green;
    result[target + 2] = blue;
  }
  result[target + 3] = Math.round(alpha * 255);
}

await sharp(result, { raw: { width: info.width, height: info.height, channels: 4 } }).png().toFile(output);
