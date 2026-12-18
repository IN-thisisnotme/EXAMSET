import React, { useEffect, useState } from 'react';
import { Plus } from 'lucide-react';
import { DEFAULT_BASIC_COLOR_PAGES, DEFAULT_RECENT_COLORS } from '../../types/studyDocs';
import type { PdfAnnotationUiTokens } from '../../theme/pdfReaderTheme';

function parseRgb(hex: string): [number, number, number] {
  const clean = (hex || '#FFC244').trim().replace(/^#/, '');
  if (clean.length === 6) {
    return [
      parseInt(clean.slice(0, 2), 16) || 0,
      parseInt(clean.slice(2, 4), 16) || 0,
      parseInt(clean.slice(4, 6), 16) || 0,
    ];
  }
  return [255, 194, 68];
}

function toHex(r: number, g: number, b: number): string {
  const c = (n: number) => Math.max(0, Math.min(255, Math.round(n))).toString(16).padStart(2, '0').toUpperCase();
  return `#${c(r)}${c(g)}${c(b)}`;
}

export const PdfBasicAndRecentColorSection: React.FC<{
  selectedHex: string;
  recentColors: string[];
  uiTokens: PdfAnnotationUiTokens;
  onSelectHex: (hex: string) => void;
}> = ({ selectedHex, recentColors, uiTokens, onSelectHex }) => {
  const [page, setPage] = useState<0 | 1 | 2>(0);
  const [rgb, setRgb] = useState<[number, number, number]>(() => parseRgb(selectedHex));

  useEffect(() => {
    setRgb(parseRgb(selectedHex));
  }, [selectedHex]);

  const touchStartX = React.useRef<number | null>(null);
  const displayRecents = recentColors.length > 0 ? recentColors : DEFAULT_RECENT_COLORS;

  return (
    <div className="space-y-2.5">
      <div className="text-xs font-medium" style={{ color: uiTokens.textPrimary }}>
        Basic colors
      </div>

      <div
        onPointerDown={(e) => {
          touchStartX.current = e.clientX;
        }}
        onPointerUp={(e) => {
          if (touchStartX.current === null) return;
          const dx = e.clientX - touchStartX.current;
          touchStartX.current = null;
          if (dx < -35 && page < 2) setPage((page + 1) as 0 | 1 | 2);
          else if (dx > 35 && page > 0) setPage((page - 1) as 0 | 1 | 2);
        }}
      >
        {page < 2 ? (
          <div className="flex w-full px-1">
            {DEFAULT_BASIC_COLOR_PAGES[page].map((rawHex, idx) => {
              const hex = page === 0 && idx === 0 ? '#DC2626' : rawHex;
              const isSel = selectedHex.toLowerCase() === hex.toLowerCase();
              return (
                <button
                  key={`${page}-${hex}-${idx}`}
                  type="button"
                  data-testid={
                    hex.toUpperCase() === '#DC2626'
                      ? 'pdf-color-crimson'
                      : `pdf-color-${hex.slice(1).toLowerCase()}`
                  }
                  onClick={() => onSelectHex(hex)}
                  aria-label={`Color ${hex}`}
                  className="flex-1 h-7 transition"
                  style={{
                    backgroundColor: hex,
                    outline: isSel ? `2px solid ${uiTokens.amberAccent}` : undefined,
                    outlineOffset: isSel ? '-2px' : undefined,
                    boxShadow: isSel ? 'inset 0 0 0 2px #FFFFFF' : undefined,
                  }}
                />
              );
            })}
          </div>
        ) : (
          <div
            className="flex items-center gap-3 p-2.5 rounded-xl border"
            style={{ backgroundColor: uiTokens.sheetSurface, borderColor: uiTokens.border }}
          >
            <div className="flex-1 space-y-1">
              {(
                [
                  { label: 'R', idx: 0, color: '#EF4444' },
                  { label: 'G', idx: 1, color: '#22C55E' },
                  { label: 'B', idx: 2, color: '#3B82F6' },
                ] as const
              ).map((ch) => (
                <div key={ch.label} className="flex items-center gap-2 text-[10px]">
                  <span className="w-3 font-bold" style={{ color: uiTokens.textSecondary }}>
                    {ch.label}
                  </span>
                  <input
                    type="range"
                    min={0}
                    max={255}
                    value={rgb[ch.idx]}
                    onChange={(e) => {
                      const next: [number, number, number] = [...rgb] as [number, number, number];
                      next[ch.idx] = Number(e.target.value) || 0;
                      setRgb(next);
                      onSelectHex(toHex(next[0], next[1], next[2]));
                    }}
                    className="flex-1 h-1.5"
                    style={{ accentColor: ch.color }}
                  />
                  <span className="w-7 text-right tabular-nums">{rgb[ch.idx]}</span>
                </div>
              ))}
            </div>
            <div className="flex flex-col items-center gap-1 shrink-0">
              <div
                className="w-9 h-9 rounded-lg border-2"
                style={{
                  backgroundColor: toHex(rgb[0], rgb[1], rgb[2]),
                  borderColor: uiTokens.amberAccent,
                }}
              />
              <span className="text-[10px] font-bold" style={{ color: uiTokens.textSecondary }}>
                {toHex(rgb[0], rgb[1], rgb[2])}
              </span>
            </div>
          </div>
        )}
      </div>

      {/* 3 Indicator dots */}
      <div className="flex items-center justify-center gap-2 pt-0.5">
        {([0, 1, 2] as const).map((idx) => (
          <button
            key={idx}
            type="button"
            onClick={() => setPage(idx)}
            aria-label={`Color palette page ${idx + 1}`}
            className="rounded-full transition"
            style={{
              width: page === idx ? '7px' : '6px',
              height: page === idx ? '7px' : '6px',
              backgroundColor: page === idx ? uiTokens.amberAccent : 'rgba(156, 163, 175, 0.45)',
            }}
          />
        ))}
      </div>

      <div className="text-xs font-medium pt-1" style={{ color: uiTokens.textPrimary }}>
        Recent colors
      </div>
      <div className="flex flex-wrap justify-center gap-y-0.5 px-2">
        {displayRecents.slice(0, 14).map((hex, i) => {
          const isSel = selectedHex.toLowerCase() === hex.toLowerCase();
          return (
            <button
              key={`${hex}-${i}`}
              type="button"
              onClick={() => onSelectHex(hex)}
              aria-label={`Recent color ${hex}`}
              className="w-[26px] h-[26px]"
              style={{
                backgroundColor: hex,
                outline: isSel ? `2px solid ${uiTokens.amberAccent}` : undefined,
                outlineOffset: isSel ? '-2px' : undefined,
                boxShadow: isSel ? 'inset 0 0 0 2px #FFFFFF' : undefined,
              }}
            />
          );
        })}
      </div>
    </div>
  );
};

export const PdfShapeColorRow: React.FC<{
  title: string;
  selectedHex: string;
  allowNoFill: boolean;
  uiTokens: PdfAnnotationUiTokens;
  onSelectHex: (hex: string) => void;
}> = ({ title, selectedHex, allowNoFill, uiTokens, onSelectHex }) => {
  const [showMixer, setShowMixer] = useState(false);
  const [rgb, setRgb] = useState<[number, number, number]>(() => parseRgb(selectedHex || '#000000'));
  const baseSwatches = [
    '#000000',
    '#DC2626',
    '#FF6B00',
    '#FFB800',
    '#3FE815',
    '#00E096',
    '#00D4FF',
    '#008CFF',
    '#7C3AED',
    '#D900FF',
    '#808080',
    '#FFFFFF',
  ];

  return (
    <div className="space-y-2">
      <div className="flex items-center justify-between">
        <span className="text-xs font-medium" style={{ color: uiTokens.textPrimary }}>
          {title}
        </span>
        <button
          type="button"
          onClick={() => setShowMixer((v) => !v)}
          aria-label={`Custom color for ${title}`}
          className="w-7 h-7 rounded-full flex items-center justify-center p-[2px]"
          style={{
            background:
              'conic-gradient(#FF1E1E, #FFB800, #3FE815, #00D4FF, #7C3AED, #D900FF, #FF1E1E)',
          }}
        >
          <span
            className="w-full h-full rounded-full flex items-center justify-center"
            style={{ backgroundColor: uiTokens.sheetSurface, color: uiTokens.textPrimary }}
          >
            <Plus className="w-3.5 h-3.5" />
          </span>
        </button>
      </div>

      <div className="flex w-full items-center">
        {allowNoFill && (
          <button
            type="button"
            onClick={() => onSelectHex('')}
            aria-label="No fill"
            className="flex-1 h-[26px] bg-white relative border"
            style={{
              borderColor: !selectedHex ? uiTokens.amberAccent : uiTokens.border,
              boxShadow: !selectedHex ? `inset 0 0 0 1px ${uiTokens.amberAccent}` : undefined,
            }}
          >
            <svg viewBox="0 0 24 24" className="w-full h-full">
              <line x1="3" y1="21" x2="21" y2="3" stroke="#EF4444" strokeWidth="2.4" strokeLinecap="round" />
            </svg>
          </button>
        )}
        {baseSwatches.map((hex) => {
          const isSel = selectedHex.toLowerCase() === hex.toLowerCase();
          return (
            <button
              key={hex}
              type="button"
              onClick={() => onSelectHex(hex)}
              aria-label={`${title} ${hex}`}
              className="flex-1 h-[26px]"
              style={{
                backgroundColor: hex,
                outline: isSel ? `2px solid ${uiTokens.amberAccent}` : undefined,
                outlineOffset: isSel ? '-2px' : undefined,
                boxShadow: isSel ? 'inset 0 0 0 2px #FFFFFF' : undefined,
              }}
            />
          );
        })}
      </div>

      {showMixer && (
        <div
          className="p-2 rounded-xl border space-y-1"
          style={{ backgroundColor: uiTokens.sheetSurface, borderColor: uiTokens.border }}
        >
          {(
            [
              { label: 'R', idx: 0, color: '#EF4444' },
              { label: 'G', idx: 1, color: '#22C55E' },
              { label: 'B', idx: 2, color: '#3B82F6' },
            ] as const
          ).map((ch) => (
            <div key={ch.label} className="flex items-center gap-2 text-[10px]">
              <span className="w-3 font-bold">{ch.label}</span>
              <input
                type="range"
                min={0}
                max={255}
                value={rgb[ch.idx]}
                onChange={(e) => {
                  const next: [number, number, number] = [...rgb] as [number, number, number];
                  next[ch.idx] = Number(e.target.value) || 0;
                  setRgb(next);
                  onSelectHex(toHex(next[0], next[1], next[2]));
                }}
                className="flex-1 h-1.5"
                style={{ accentColor: ch.color }}
              />
              <span className="w-7 text-right tabular-nums">{rgb[ch.idx]}</span>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
