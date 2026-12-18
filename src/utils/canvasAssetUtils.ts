export function sanitizeCanvasAssetFileName(raw: string | null | undefined): string | null {
  if (!raw || typeof raw !== 'string') return null;
  const trimmed = raw.trim();
  if (!trimmed || trimmed.includes('/') || trimmed.includes('\\') || trimmed.includes('..')) {
    return null;
  }
  const safe = /^[A-Za-z0-9_-]{8,96}\.(png|jpg|jpeg|webp)$/i;
  return safe.test(trimmed) ? trimmed : null;
}
