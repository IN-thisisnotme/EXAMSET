import React from 'react';
import type { PenFamily, ShapeKind } from '../../types/studyDocs';

export function formatPenThicknessBadge(family: PenFamily, strokeWidthNorm: number): string {
  const pxVal =
    family === 'BALLPOINT' || family === 'FOUNTAIN'
      ? Math.min(10, Math.max(0.1, strokeWidthNorm * 400))
      : family === 'MASK_TAPE'
        ? Math.min(40, Math.max(1, strokeWidthNorm * 1200))
        : Math.min(40, Math.max(1, strokeWidthNorm * 1000));
  if (pxVal >= 10 || Math.abs(pxVal - Math.round(pxVal)) < 0.05) {
    return String(Math.round(pxVal));
  }
  return pxVal.toFixed(1);
}

export const PenNibSvg: React.FC<{
  family: PenFamily;
  colorHex: string;
  thicknessText?: string;
  strokeWidthNorm?: number;
  verticalCapsule?: boolean;
  selected?: boolean;
  straightLineEnabled?: boolean;
  isLightSurface?: boolean;
  surfaceColor?: string;
  badgeFontPx?: number;
  svgClassName?: string;
  className?: string;
}> = ({
  family,
  colorHex,
  thicknessText,
  strokeWidthNorm,
  verticalCapsule = true,
  selected = false,
  straightLineEnabled = false,
  isLightSurface = false,
  surfaceColor,
  badgeFontPx = 10,
  svgClassName = 'w-[28px] h-[28px] max-w-full max-h-full',
  className = 'w-[44px] h-[44px]',
}) => {
  const uid = React.useId().replace(/:/g, '');
  const tipColor = colorHex || '#FACC15';
  const barrelBase = isLightSurface ? '#64748B' : '#E2E8F0';
  const barrelHighlight = isLightSurface ? '#CBD5E1' : '#FFFFFF';
  const barrelShadow = isLightSurface ? '#334155' : '#94A3B8';
  const collarLight = isLightSurface ? '#CBD5E1' : '#F1F5F9';
  const collarDark = isLightSurface ? '#64748B' : '#94A3B8';
  const outlineColor = isLightSurface ? 'rgba(15,23,42,0.82)' : 'rgba(2,6,23,0.80)';
  const rimLight = isLightSurface ? 'rgba(255,255,255,0.62)' : 'rgba(255,255,255,0.42)';
  const ambientShadow = isLightSurface ? 'rgba(0,0,0,0.16)' : 'rgba(0,0,0,0.38)';
  const crispInkEdge = isLightSurface ? '#0F172A' : '#1E293B';
  const resolvedSurface = surfaceColor ?? (isLightSurface ? '#F8FAFC' : '#171717');
  const hlBase = tipColor.toUpperCase() === '#FACC15' ? '#FDE047' : tipColor;
  const markerColor = tipColor.toUpperCase() === '#2563EB' ? '#38BDF8' : tipColor;
  const tapeOutline = isLightSurface ? 'rgba(62,47,27,0.85)' : 'rgba(26,20,11,0.88)';

  // [DEPRECATED 2026-12-15] Reason: Part A replaced non-uniform reach scaleX/scaleY with uniform 1.0->1.06 scaling + ~6px slide over 170ms. Restore if: non-uniform nib reach scaling is requested.
  // const scaleX = selected ? 1.0 : 0.8;
  // const scaleY = selected ? 1.0 : 0.9;
  const widthFactor =
    typeof strokeWidthNorm === 'number' && Number.isFinite(strokeWidthNorm)
      ? Math.min(1, Math.max(0.15, strokeWidthNorm * (family === 'BALLPOINT' || family === 'FOUNTAIN' ? 65 : 34)))
      : 0.55;

  const slideOffsetPx = selected ? 3 : -3; // Total travel = 6px along pointing axis
  const uniformScale = selected ? 1.06 : 1.0;
  const rotTransform = verticalCapsule ? undefined : 'rotate(-90 14 14)';
  const animStyle: React.CSSProperties = {
    transform: verticalCapsule
      ? `translateX(${slideOffsetPx}px) scale(${uniformScale})`
      : `translateY(${-slideOffsetPx}px) scale(${uniformScale})`,
    transition: 'transform 170ms cubic-bezier(0.4, 0, 0.2, 1)',
    transformOrigin: 'center center',
  };

  const rulerLeft = family === 'MASK_TAPE' ? 11.8 : 4.0;
  const rulerTop = family === 'MASK_TAPE' ? 18.4 : 16.8;
  const rulerW = 13.4;
  const rulerH = 6.2;

  return (
    <span className={`group relative inline-flex items-center justify-center overflow-hidden ${className}`}>
      <svg
        viewBox="0 0 28 28"
        className={`${svgClassName} shrink-0`}
        style={animStyle}
      >
        <defs>
          <linearGradient id={`barrel-${uid}`} x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor={barrelShadow} />
            <stop offset="22%" stopColor={barrelHighlight} />
            <stop offset="54%" stopColor={barrelBase} />
            <stop offset="88%" stopColor={barrelShadow} />
            <stop offset="100%" stopColor={barrelHighlight} stopOpacity="0.65" />
          </linearGradient>
          <linearGradient id={`colored-barrel-${uid}`} x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor="#000000" stopOpacity="0.28" />
            <stop offset="22%" stopColor="#FFFFFF" stopOpacity="0.52" />
            <stop offset="48%" stopColor={tipColor} stopOpacity="1" />
            <stop offset="86%" stopColor="#000000" stopOpacity="0.40" />
            <stop offset="100%" stopColor="#FFFFFF" stopOpacity="0.16" />
          </linearGradient>
          <linearGradient id={`steel-${uid}`} x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor={collarDark} />
            <stop offset="28%" stopColor={collarLight} />
            <stop offset="56%" stopColor="#CBD5E1" />
            <stop offset="100%" stopColor={collarDark} />
          </linearGradient>
          <linearGradient id={`goldnib-${uid}`} x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor="#B45309" />
            <stop offset="28%" stopColor="#FEF08A" />
            <stop offset="56%" stopColor="#F59E0B" />
            <stop offset="100%" stopColor="#92400E" />
          </linearGradient>
          <radialGradient id={`dome-${uid}`} cx="38%" cy="32%" r="65%">
            <stop offset="0%" stopColor="#FFFFFF" stopOpacity="0.72" />
            <stop offset="48%" stopColor={markerColor} stopOpacity="1" />
            <stop offset="100%" stopColor="#000000" stopOpacity="0.34" />
          </radialGradient>
          <radialGradient id={`ball-${uid}`} cx="35%" cy="35%" r="65%">
            <stop offset="0%" stopColor="#FFFFFF" />
            <stop offset="55%" stopColor={collarLight} />
            <stop offset="100%" stopColor="#475569" />
          </radialGradient>
          <linearGradient id={`crepe-face-${uid}`} x1="0" y1="0" x2="1" y2="1">
            <stop offset="0%" stopColor="#E6D3A3" />
            <stop offset="52%" stopColor="#DDC58F" />
            <stop offset="100%" stopColor="#D2B882" />
          </linearGradient>
          <linearGradient id={`crepe-wall-${uid}`} x1="0" y1="0" x2="1" y2="0">
            <stop offset="0%" stopColor="#B5975E" />
            <stop offset="28%" stopColor="#E6D3A3" />
            <stop offset="62%" stopColor="#D2B882" />
            <stop offset="100%" stopColor="#B5975E" />
          </linearGradient>
          <linearGradient id={`crepe-strip-${uid}`} x1="0" y1="0" x2="1" y2="0.4">
            <stop offset="0%" stopColor="#E6D3A3" />
            <stop offset="52%" stopColor="#EDE0B8" />
            <stop offset="100%" stopColor="#D2B882" />
          </linearGradient>
          <clipPath id={`ball-barrel-clip-${uid}`}>
            <path d="M 3.36,7.0 L 13.44,7.0 L 13.44,21.0 L 3.36,21.0 C 1.12,21.0 1.12,7.0 3.36,7.0 Z" />
          </clipPath>
        </defs>

        <g transform={rotTransform}>
          {family === 'BALLPOINT' && (
            <>
              <rect x="1.7" y="8.4" width="23.5" height="13.4" rx="6.7" fill={ambientShadow} />
              <path
                d="M 2.5,7.3 C 3.1,4.5 4.5,4.2 6.2,4.35 L 10.1,4.6 C 11.2,4.7 11.5,5.9 10.6,6.85 L 3.4,7.3 Z"
                fill={`url(#steel-${uid})`}
                stroke={outlineColor}
                strokeWidth="1"
                strokeLinejoin="round"
              />
              <path
                d="M 3.36,7.0 L 13.44,7.0 L 13.44,21.0 L 3.36,21.0 C 1.12,21.0 1.12,7.0 3.36,7.0 Z"
                fill={`url(#barrel-${uid})`}
              />
              <g clipPath={`url(#ball-barrel-clip-${uid})`}>
                <rect x="8.1" y="7.0" width="2.4" height="14.0" fill={tipColor} />
                <rect x="8.1" y="7.0" width="2.4" height="14.0" fill={`url(#colored-barrel-${uid})`} fillOpacity="0.65" />
              </g>
              <line x1="3.4" y1="9.8" x2="12.3" y2="9.8" stroke="rgba(255,255,255,0.58)" strokeWidth="0.9" strokeLinecap="round" />
              <line x1="3.6" y1="7.7" x2="12.9" y2="7.7" stroke={rimLight} strokeWidth="0.7" strokeLinecap="round" />
              <path
                d="M 3.36,7.0 L 13.44,7.0 L 13.44,21.0 L 3.36,21.0 C 1.12,21.0 1.12,7.0 3.36,7.0 Z"
                fill="none"
                stroke={outlineColor}
                strokeWidth="1.05"
                strokeLinejoin="round"
              />
              <rect
                x="13.16"
                y="6.72"
                width="2.1"
                height="14.56"
                rx="0.6"
                fill={`url(#steel-${uid})`}
                stroke={outlineColor}
                strokeWidth="1.05"
              />
              <path
                d="M 15.26,7.56 C 18.48,8.4 21.0,10.36 23.24,12.04 L 23.24,15.96 C 21.0,17.64 18.48,19.6 15.26,20.44 Z"
                fill={`url(#steel-${uid})`}
                stroke={outlineColor}
                strokeWidth="1.05"
                strokeLinejoin="round"
              />
              <line x1="16.2" y1="9.9" x2="22.1" y2="12.7" stroke="rgba(255,255,255,0.55)" strokeWidth="0.85" strokeLinecap="round" />
              <polygon
                points="23.24,12.04 25.2,13.02 25.2,14.98 23.24,15.96"
                fill={tipColor}
                stroke={outlineColor}
                strokeWidth="1"
                strokeLinejoin="round"
              />
              <circle
                cx="25.76"
                cy="14.0"
                r={1.15 + widthFactor * 0.25}
                fill={`url(#ball-${uid})`}
                stroke={outlineColor}
                strokeWidth="1"
              />
            </>
          )}

          {family === 'FOUNTAIN' && (
            <>
              <rect x="1.7" y="8.1" width="24.1" height="14.0" rx="7.0" fill={ambientShadow} />
              <path
                d="M 3.36,6.72 L 11.48,6.72 L 11.48,21.28 L 3.36,21.28 C 1.12,21.28 1.12,6.72 3.36,6.72 Z"
                fill={tipColor}
              />
              <path
                d="M 3.36,6.72 L 11.48,6.72 L 11.48,21.28 L 3.36,21.28 C 1.12,21.28 1.12,6.72 3.36,6.72 Z"
                fill={`url(#colored-barrel-${uid})`}
              />
              <line x1="3.1" y1="9.66" x2="10.64" y2="9.66" stroke="rgba(255,255,255,0.54)" strokeWidth="0.9" strokeLinecap="round" />
              <line x1="3.36" y1="7.42" x2="10.92" y2="7.42" stroke={rimLight} strokeWidth="0.7" strokeLinecap="round" />
              <path
                d="M 3.36,6.72 L 11.48,6.72 L 11.48,21.28 L 3.36,21.28 C 1.12,21.28 1.12,6.72 3.36,6.72 Z"
                fill="none"
                stroke={outlineColor}
                strokeWidth="1.05"
                strokeLinejoin="round"
              />
              <rect
                x="11.2"
                y="6.44"
                width="2.38"
                height="15.12"
                rx="0.6"
                fill={`url(#steel-${uid})`}
                stroke={outlineColor}
                strokeWidth="1.05"
              />
              <path
                d="M 13.58,8.82 C 15.96,7.0 17.92,6.16 19.6,6.72 C 22.4,8.68 24.64,11.76 26.6,14.0 C 24.64,16.24 22.4,19.32 19.6,21.28 C 17.92,21.84 15.96,21.0 13.58,19.18 Z"
                fill={`url(#goldnib-${uid})`}
              />
              <polygon
                points="13.86,10.64 18.76,9.8 24.08,14.0 18.76,18.2 13.86,17.36"
                fill={`url(#steel-${uid})`}
              />
              <path
                d="M 13.58,8.82 C 15.96,7.0 17.92,6.16 19.6,6.72 C 22.4,8.68 24.64,11.76 26.6,14.0 C 24.64,16.24 22.4,19.32 19.6,21.28 C 17.92,21.84 15.96,21.0 13.58,19.18 Z"
                fill="none"
                stroke={outlineColor}
                strokeWidth="1.05"
                strokeLinejoin="round"
              />
              <line
                x1="18.2"
                y1="14.0"
                x2="26.18"
                y2="14.0"
                stroke={crispInkEdge}
                strokeWidth={1.0 + widthFactor * 0.3}
                strokeLinecap="round"
              />
              <circle cx="17.78" cy="14.0" r="1.54" fill={crispInkEdge} />
              <circle cx="26.18" cy="13.72" r="0.7" fill="rgba(255,255,255,0.72)" />
            </>
          )}

          {family === 'HIGHLIGHTER_STRAIGHT' && (
            <>
              <rect x="1.7" y="7.0" width="23.5" height="16.2" rx="6.7" fill={ambientShadow} />
              <path
                d="M 3.08,5.32 L 14.28,5.32 L 14.28,22.68 L 3.08,22.68 C 1.12,22.68 1.12,5.32 3.08,5.32 Z"
                fill={`url(#barrel-${uid})`}
                stroke={outlineColor}
                strokeWidth="1.05"
                strokeLinejoin="round"
              />
              <rect
                x="4.34"
                y="8.54"
                width="7.98"
                height="10.92"
                rx="2.2"
                fill={isLightSurface ? 'rgba(30,41,59,0.22)' : 'rgba(15,23,42,0.62)'}
              />
              <rect
                x="4.76"
                y="9.24"
                width="7.14"
                height="9.52"
                rx="1.7"
                fill={hlBase}
                fillOpacity="0.86"
              />
              <line x1="5.1" y1="10.36" x2="11.48" y2="10.36" stroke="rgba(255,255,255,0.62)" strokeWidth="0.9" strokeLinecap="round" />
              <rect
                x="4.34"
                y="8.54"
                width="7.98"
                height="10.92"
                rx="2.2"
                fill="none"
                stroke={outlineColor}
                strokeWidth="1"
              />
              <rect
                x="14.28"
                y="6.72"
                width="2.38"
                height="14.56"
                rx="0.6"
                fill={`url(#steel-${uid})`}
                stroke={outlineColor}
                strokeWidth="1.05"
              />
              <polygon
                points="16.66,7.84 26.32,5.6 26.32,17.92 16.66,20.16"
                fill={hlBase}
                stroke={outlineColor}
                strokeWidth="1.05"
                strokeLinejoin="round"
              />
              <line x1="17.5" y1="8.54" x2="25.34" y2="6.72" stroke="rgba(255,255,255,0.8)" strokeWidth="1.15" strokeLinecap="round" />
            </>
          )}

          {family === 'HIGHLIGHTER_ROUND' && (
            <>
              <rect x="1.7" y="7.3" width="23.5" height="15.7" rx="6.7" fill={ambientShadow} />
              <path
                d="M 3.08,5.6 L 13.72,5.6 L 13.72,22.4 L 3.08,22.4 C 1.12,22.4 1.12,5.6 3.08,5.6 Z"
                fill={`url(#barrel-${uid})`}
                stroke={outlineColor}
                strokeWidth="1.05"
                strokeLinejoin="round"
              />
              <rect
                x="4.06"
                y="8.82"
                width="7.7"
                height="10.36"
                rx="2.2"
                fill={isLightSurface ? 'rgba(30,41,59,0.22)' : 'rgba(15,23,42,0.62)'}
              />
              <rect
                x="4.48"
                y="9.52"
                width="6.86"
                height="8.96"
                rx="1.7"
                fill={markerColor}
                fillOpacity="0.86"
              />
              <line x1="4.8" y1="10.64" x2="10.92" y2="10.64" stroke="rgba(255,255,255,0.62)" strokeWidth="0.9" strokeLinecap="round" />
              <rect
                x="4.06"
                y="8.82"
                width="7.7"
                height="10.36"
                rx="2.2"
                fill="none"
                stroke={outlineColor}
                strokeWidth="1"
              />
              <polygon
                points="13.72,7.0 17.78,8.68 17.78,19.32 13.72,21.0"
                fill={`url(#steel-${uid})`}
                stroke={outlineColor}
                strokeWidth="1.05"
                strokeLinejoin="round"
              />
              <rect
                x="17.36"
                y="8.68"
                width="8.96"
                height="10.64"
                rx="5.32"
                fill={markerColor}
              />
              <rect
                x="17.36"
                y="8.68"
                width="8.96"
                height="10.64"
                rx="5.32"
                fill={`url(#dome-${uid})`}
                stroke={outlineColor}
                strokeWidth="1.05"
              />
              <line x1="19.04" y1="10.64" x2="23.52" y2="10.78" stroke="rgba(255,255,255,0.65)" strokeWidth="1" strokeLinecap="round" />
            </>
          )}

          {family === 'MASK_TAPE' && (
            <>
              {/* Soft drop shadow under 3/4 roll and curled strip */}
              <ellipse cx="10.64" cy="18.7" rx="8.45" ry="4.9" fill={ambientShadow} />
              <path
                d="M 13.9,13.1 C 19.6,11.76 23.24,14.0 26.6,15.12 L 26.04,17.36 C 22.68,16.24 19.32,14.0 13.5,15.8 Z"
                fill={ambientShadow}
                fillOpacity="0.65"
              />
              {/* Visible cylindrical roll sidewall (~30 deg tilt) */}
              <path
                d="M 1.54,12.04 L 1.54,17.22 A 8.54,4.9 0 0 0 18.62,17.22 L 18.62,12.04 A 8.54,4.9 0 0 1 1.54,12.04 Z"
                fill={`url(#crepe-wall-${uid})`}
                stroke={tapeOutline}
                strokeWidth="1.05"
                strokeLinejoin="round"
              />
              {/* Pulled crepe-paper strip with gentle curl & slightly torn right end */}
              <path
                d="M 10.92,7.28 C 16.24,5.88 21.56,8.26 26.74,7.56 L 25.62,9.8 L 26.88,11.76 L 25.62,13.86 L 26.6,15.82 C 21.84,11.62 17.36,14.28 17.6,13.44 Z"
                fill={`url(#crepe-strip-${uid})`}
                stroke={tapeOutline}
                strokeWidth="1.05"
                strokeLinejoin="round"
              />
              <path
                d="M 13.44,7.98 C 17.36,6.72 21.84,8.82 25.48,8.54"
                fill="none"
                stroke="rgba(255,255,255,0.48)"
                strokeWidth="0.85"
                strokeLinecap="round"
              />
              {/* Top elliptical face in matte crepe-paper beige (#E6D3A3 to #D2B882) */}
              <ellipse
                cx="10.08"
                cy="12.04"
                rx="8.54"
                ry="4.9"
                fill={`url(#crepe-face-${uid})`}
                stroke={tapeOutline}
                strokeWidth="1.05"
              />
              {/* Fine concentric tape ring lines */}
              <ellipse cx="10.08" cy="12.04" rx="7.17" ry="4.12" fill="none" stroke="rgba(159,129,74,0.55)" strokeWidth="0.65" />
              <ellipse cx="10.08" cy="12.04" rx="5.98" ry="3.43" fill="none" stroke="rgba(159,129,74,0.55)" strokeWidth="0.65" />
              <ellipse cx="10.08" cy="12.04" rx="4.87" ry="2.79" fill="none" stroke="rgba(159,129,74,0.55)" strokeWidth="0.65" />
              {/* Hollow cardboard core */}
              <ellipse
                cx="10.08"
                cy="12.04"
                rx="3.84"
                ry="2.20"
                fill="#B38B59"
                stroke={tapeOutline}
                strokeWidth="0.8"
              />
              <ellipse
                cx="10.08"
                cy="12.04"
                rx="2.99"
                ry="1.72"
                fill={resolvedSurface}
                stroke={tapeOutline}
                strokeWidth="0.9"
              />
              {/* Shadowed inner cardboard core upper wall crescent */}
              <path
                d="M 7.12,12.04 A 2.99,1.72 0 0 1 13.04,12.04 A 2.99,1.12 0 0 0 7.12,12.04 Z"
                fill="#75542E"
              />
              {/* Selected colour indicator dot only (roll remains matte crepe beige) */}
              <circle
                cx="6.49"
                cy="17.49"
                r="2.46"
                fill={tipColor}
                stroke="rgba(255,255,255,0.92)"
                strokeWidth="1"
              />
              <circle
                cx="6.49"
                cy="17.49"
                r="2.46"
                fill="none"
                stroke={outlineColor}
                strokeWidth="0.85"
              />
            </>
          )}

          {straightLineEnabled && (
            <>
              <rect
                x={rulerLeft}
                y={rulerTop}
                width={rulerW}
                height={rulerH}
                rx="1.2"
                fill="#FDE047"
                stroke="#1E293B"
                strokeWidth="1"
              />
              {[0.22, 0.44, 0.66, 0.85].map((tf, idx) => (
                <line
                  key={tf}
                  x1={rulerLeft + rulerW * tf}
                  y1={rulerTop}
                  x2={rulerLeft + rulerW * tf}
                  y2={rulerTop + rulerH * (idx % 2 === 0 ? 0.58 : 0.42)}
                  stroke="#1E293B"
                  strokeWidth="0.85"
                />
              ))}
            </>
          )}
        </g>
      </svg>
      {thicknessText && (
        <span
          className={`pointer-events-none absolute font-extrabold tabular-nums leading-none select-none rounded-full px-1 py-[1px] ${
            verticalCapsule ? 'right-[1px] bottom-[1px]' : 'right-[1px] top-[1px]'
          }`}
          style={{
            fontSize: `${badgeFontPx}px`,
            color: selected ? '#111827' : isLightSurface ? '#0F172A' : '#F8FAFC',
            backgroundColor: selected
              ? '#FACC15'
              : isLightSurface
                ? 'rgba(226, 232, 240, 0.92)'
                : 'rgba(15, 23, 42, 0.86)',
            boxShadow: '0 1px 2px rgba(0,0,0,0.35)',
          }}
        >
          {thicknessText}
        </span>
      )}
    </span>
  );
};

export const ModeSwitchSvg: React.FC<{ isPenMode: boolean; className?: string }> = ({
  isPenMode,
  className = 'w-[22px] h-[22px]',
}) => (
  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" className={className}>
    {isPenMode ? (
      <>
        <polygon points="4,20 5.5,14 16.5,3 21,7.5 10,18.5" />
        <line x1="14" y1="5.5" x2="18.5" y2="10" />
      </>
    ) : (
      <path d="M3.5 6.5 C10 2.5, 5.5 13.5, 12.5 11 C19.5 8.5, 14 21, 20.5 17.5" strokeWidth="2.2" />
    )}
  </svg>
);

export const EraserToolSvg: React.FC<{ className?: string }> = ({ className = 'w-[22px] h-[22px]' }) => (
  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" className={className}>
    <polygon points="4,15 13.5,4.5 20.5,10.5 11,20.5 6,20.5" />
    <line x1="9" y1="9.5" x2="16" y2="15.5" />
    <line x1="11" y1="20.5" x2="20" y2="20.5" />
  </svg>
);

export const ShapeToolGroupSvg: React.FC<{ className?: string }> = ({ className = 'w-[22px] h-[22px]' }) => (
  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinejoin="round" className={className}>
    <rect x="10.5" y="4" width="9.5" height="9.5" rx="1" />
    <circle cx="9" cy="14.8" r="5.3" />
  </svg>
);

export const LassoToolSvg: React.FC<{ showBadgeDot?: boolean; className?: string }> = ({
  showBadgeDot = false,
  className = 'w-[22px] h-[22px]',
}) => (
  <svg viewBox="0 0 24 24" fill="none" className={className}>
    <ellipse
      cx="12"
      cy="11"
      rx="8"
      ry="6"
      stroke="currentColor"
      strokeWidth="2"
      strokeDasharray="3.2 2.8"
      strokeLinecap="round"
    />
    <path d="M11 17 Q9 20.5 12 21.5" stroke="currentColor" strokeWidth="2" strokeLinecap="round" />
    {showBadgeDot && <circle cx="19.5" cy="4.5" r="2.8" fill="#EF4444" />}
  </svg>
);

export const StickerToolSvg: React.FC<{ className?: string }> = ({ className = 'w-[22px] h-[22px]' }) => (
  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" className={className}>
    <circle cx="12" cy="12" r="8.8" />
    <circle cx="9.2" cy="10.2" r="0.9" fill="currentColor" />
    <circle cx="14.8" cy="10.2" r="0.9" fill="currentColor" />
    <path d="M8.8 13.8 Q12 16.5 15.2 13.8" />
    <path d="M13.5 19.5 L14 14.8 L19.5 14" />
  </svg>
);

export const StickyNoteToolSvg: React.FC<{ className?: string }> = ({ className = 'w-[22px] h-[22px]' }) => (
  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinejoin="round" strokeLinecap="round" className={className}>
    <polygon points="4,5 20,5 20,16.5 11.5,16.5 7,20.5 7,16.5 4,16.5" />
    <line x1="7.5" y1="9.2" x2="16.5" y2="9.2" />
    <line x1="7.5" y1="12.5" x2="13.8" y2="12.5" />
  </svg>
);

export const TextBoxTtSvg: React.FC<{ className?: string }> = ({ className = 'w-[22px] h-[22px]' }) => (
  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" className={className}>
    <line x1="3.5" y1="6" x2="14" y2="6" />
    <line x1="8.7" y1="6" x2="8.7" y2="18.5" />
    <line x1="13" y1="11" x2="20.5" y2="11" />
    <line x1="16.8" y1="11" x2="16.8" y2="18.5" />
  </svg>
);

export const XYFlipAxisSvg: React.FC<{ className?: string }> = ({ className = 'w-[22px] h-[22px]' }) => (
  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" className={className}>
    <line x1="7" y1="5.5" x2="19.5" y2="5.5" />
    <line x1="19.5" y1="5.5" x2="19.5" y2="18" />
    <path d="M5.5 11 Q13.5 11 13.5 18.5" strokeDasharray="2.8 2.4" />
    <polyline points="8,8.8 5.5,11 8,13.2" />
    <polyline points="11.2,16.2 13.5,18.5 15.8,16.2" />
  </svg>
);

export const LineTypeWaveSvg: React.FC<{ lineStyle: string; className?: string }> = ({
  lineStyle,
  className = 'w-9 h-[18px]',
}) => {
  const dash =
    lineStyle === 'DASHED' ? '5 3.2' : lineStyle === 'DOTTED' ? '1.4 3.2' : undefined;
  return (
    <svg viewBox="0 0 36 18" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" className={className}>
      <path d="M3 9 C10 2, 16 2, 18.5 9 C21 16, 27 16, 33 9" strokeDasharray={dash} />
    </svg>
  );
};

export const StraightLineRulerSvg: React.FC<{ className?: string }> = ({ className = 'w-5 h-5' }) => (
  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinejoin="round" strokeLinecap="round" className={className}>
    <polygon points="3.5,9.5 9.5,3.5 20.5,14.5 14.5,20.5" />
    <line x1="8.5" y1="9.5" x2="10.5" y2="7.5" />
    <line x1="12" y1="13" x2="14" y2="11" />
    <line x1="15.5" y1="16.5" x2="17.5" y2="14.5" />
  </svg>
);

export const LineTypePenSvg: React.FC<{ className?: string }> = ({ className = 'w-[18px] h-[18px]' }) => (
  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" className={className}>
    <line x1="6" y1="18" x2="12.5" y2="4.5" />
    <line x1="8.5" y1="18.5" x2="20" y2="18.5" />
    <line x1="6" y1="18" x2="9.8" y2="15.5" />
  </svg>
);

export const ShapeKindSvg: React.FC<{ kind: ShapeKind; className?: string }> = ({
  kind,
  className = 'w-5 h-5',
}) => (
  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" className={className}>
    {kind === 'AUTO' && (
      <>
        <circle cx="8.5" cy="15.5" r="5" />
        <rect x="11" y="9" width="8.5" height="8.5" rx="1" />
        <line x1="14" y1="10" x2="20" y2="4" />
      </>
    )}
    {kind === 'CIRCLE' && <circle cx="12" cy="12" r="7.5" />}
    {kind === 'TRIANGLE' && <polygon points="12,4 20.5,19 3.5,19" />}
    {kind === 'RECT' && <rect x="4.5" y="5" width="15" height="14" rx="1.5" />}
    {kind === 'PENTAGON' && <polygon points="12,3.5 20.2,9.8 17,19.5 7,19.5 3.8,9.8" />}
    {kind === 'STRAIGHT_LINE' && <line x1="4.5" y1="19" x2="19.5" y2="5" />}
    {kind === 'UNDERLINE' && (
      <>
        <path d="M7.5 5.5 V11 A4.5 4.5 0 0 0 16.5 11 V5.5" />
        <line x1="4.5" y1="19" x2="19.5" y2="19" />
      </>
    )}
    {kind === 'ARROW' && (
      <>
        <line x1="5" y1="19" x2="19" y2="5" />
        <polyline points="12.5,5 19,5 19,11.5" />
      </>
    )}
    {kind === 'CURVE_LINE' && <path d="M5.5 19.5 Q5.5 5.5 19.5 5.5" />}
  </svg>
);

export const GlowPenToolSvg: React.FC<{ className?: string }> = ({ className = 'w-[22px] h-[22px]' }) => (
  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" className={className}>
    <line x1="4" y1="20" x2="14.5" y2="9.5" />
    <circle cx="16.5" cy="7.5" r="2.2" fill="currentColor" />
    <line x1="16.5" y1="2.5" x2="16.5" y2="4" />
    <line x1="21.5" y1="7.5" x2="20" y2="7.5" />
    <line x1="20.2" y1="3.8" x2="19" y2="5" />
    <line x1="12.8" y1="3.8" x2="14" y2="5" />
    <line x1="20.2" y1="11.2" x2="19" y2="10" />
  </svg>
);

export const ImageInsertToolSvg: React.FC<{ className?: string }> = ({ className = 'w-[22px] h-[22px]' }) => (
  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" className={className}>
    <rect x="3.5" y="4.5" width="17" height="15" rx="2.5" />
    <circle cx="8.8" cy="9.5" r="1.5" fill="currentColor" stroke="none" />
    <polyline points="5,17 10,12 13.5,15.5 16.5,12.5 19.5,17" />
  </svg>
);

export const LiddedTrashSvg: React.FC<{ className?: string }> = ({ className = 'w-4 h-4' }) => (
  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" className={className}>
    <line x1="4" y1="6" x2="20" y2="6" />
    <line x1="9" y1="3.5" x2="15" y2="3.5" />
    <path d="M6 6.5 L7.5 20.5 L16.5 20.5 L18 6.5" />
    <line x1="10" y1="10" x2="10.5" y2="17" />
    <line x1="14" y1="10" x2="13.5" y2="17" />
  </svg>
);

