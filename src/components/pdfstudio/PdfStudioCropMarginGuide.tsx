import React from 'react';
import { CROP_MARGIN_FRACTION } from '../../types/studyDocs';

/**
 * Chunk 4D-1 (Web): Crop Margin Preview. Visual only — dims a fixed margin on every side of the
 * page and outlines the area that would remain with a dashed amber guide. Mirrors Android
 * `PdfStudioCropMarginGuide.kt` (7% margin, 35% black shade, dashed #F59E0B outline).
 * Never intercepts pointer input and never alters the stored page or annotations.
 */
export const PdfStudioCropMarginGuide: React.FC = () => {
  const m = `${CROP_MARGIN_FRACTION * 100}%`;
  const rest = `${100 - CROP_MARGIN_FRACTION * 200}%`;
  const shade = 'rgba(0, 0, 0, 0.35)';
  return (
    <div
      aria-hidden="true"
      data-testid="pdf-crop-margin-guide"
      className="absolute inset-0 pointer-events-none"
    >
      <div className="absolute left-0 top-0 w-full" style={{ height: m, backgroundColor: shade }} />
      <div className="absolute left-0 bottom-0 w-full" style={{ height: m, backgroundColor: shade }} />
      <div className="absolute left-0" style={{ top: m, height: rest, width: m, backgroundColor: shade }} />
      <div className="absolute right-0" style={{ top: m, height: rest, width: m, backgroundColor: shade }} />
      <div
        className="absolute"
        style={{
          left: m,
          top: m,
          width: rest,
          height: rest,
          border: '1.5px dashed #F59E0B',
          boxSizing: 'border-box',
        }}
      />
    </div>
  );
};
