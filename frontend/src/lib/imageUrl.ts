/**
 * Inserts Cloudinary automatic format, quality, and width transformations
 * when the image URL points to a raw `/image/upload/` asset without existing transforms.
 */
export function optimizeCloudinaryImageUrl(
  url: string | null | undefined,
  maxWidth = 480,
): string | null | undefined {
  if (!url) {
    return url
  }
  const marker = '/image/upload/'
  const markerIndex = url.indexOf(marker)
  if (!url.includes('res.cloudinary.com/') || markerIndex < 0) {
    return url
  }
  const afterMarker = url.slice(markerIndex + marker.length)
  // Skip if URL already carries transformation flags before the version segment.
  if (!/^v\d+\//.test(afterMarker)) {
    return url
  }
  return `${url.slice(0, markerIndex + marker.length)}f_auto,q_auto,w_${maxWidth},c_limit/${afterMarker}`
}
