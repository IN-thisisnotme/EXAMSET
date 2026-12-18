export interface PdfStickerCatalogOption {
  id: string;
  label: string;
  glyph: string;
  bgHex: string;
}

export const PDF_STICKER_CATALOG: PdfStickerCatalogOption[] = [
  { id: 'STAR', label: 'High Yield', glyph: '★', bgHex: '#FACC15' },
  { id: 'REVISE', label: 'Revise', glyph: '↻', bgHex: '#38BDF8' },
  { id: 'FORMULA', label: 'Formula', glyph: '∑', bgHex: '#C084FC' },
  { id: 'CHECK', label: 'Mastered', glyph: '✓', bgHex: '#34D399' },
  { id: 'DOUBT', label: 'Doubt', glyph: '?', bgHex: '#FB7185' },
  { id: 'KEY_POINT', label: 'Key Point', glyph: '!', bgHex: '#F59E0B' },
  { id: 'PYQ', label: 'PYQ', glyph: 'Q', bgHex: '#60A5FA' },
  { id: 'TRAP', label: 'Trap', glyph: '⚠', bgHex: '#EF4444' },
  { id: 'MNEMONIC', label: 'Mnemonic', glyph: 'M', bgHex: '#A78BFA' },
  { id: 'PIN', label: 'Pin', glyph: 'P', bgHex: '#2DD4BF' },
];
