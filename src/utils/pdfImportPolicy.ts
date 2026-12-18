import {
  ADVANCED_IMPORT_LIMIT_BYTES,
  CUSTOM_MAX_IMPORT_LIMIT_BYTES,
  CUSTOM_MIN_IMPORT_LIMIT_BYTES,
  DEFAULT_PEN_PRESETS,
  DEFAULT_QUICK_ACTIONS,
  DEFAULT_RECENT_COLORS,
  DEFAULT_SHAPE_COLOR_PRESETS,
  DEFAULT_STANDARD_IMPORT_LIMIT_BYTES,
  GLOW_PEN_DURATION_MS,
  LARGE_IMPORT_LIMIT_BYTES,
  createDefaultBottomQuickActionConfig,
  createDefaultEraserSettingsConfig,
  createDefaultGlowPenSettingsConfig,
  createDefaultShapeSettingsConfig,
  formatBytesHuman,
  migrateLegacyQuickActions,
  type AnnotationLineStyle,
  type EraserSettingsConfig,
  type FloatingCapsuleOrientationMemory,
  type FloatingToolbarOrientation,
  type GlowPenDurationPreset,
  type GlowPenSettingsConfig,
  type ImportPolicyPreset,
  type ImportQuotaState,
  type LimitExceededDetails,
  type PdfAnnotationInteractionMode,
  type PdfWorkspacePolicyPrefs,
  type PenFamily,
  type PenPresetItem,
  type QuickActionId,
  type ReadingAppearance,
  type ReadingMode,
  type ShapeColorPresetPair,
  type ShapeKind,
  type ShapeSettingsConfig,
  type SplitDirection,
  type StudioTool,
  type TabLayoutMode,
  type WorkspaceVisibility,
} from '../types/studyDocs';

const KEY_QUOTA_STATE = 'examset_pdf_import_quota_v1';
const KEY_DEFAULT_APPEARANCE = 'examset_pdf_default_appearance_v1';
const KEY_DEFAULT_MODE = 'examset_pdf_default_reading_mode_v1';
const KEY_WORKSPACE_POLICY = 'examset_pdf_workspace_policy_v1';

// In-memory store fallback when running under headless tests without localStorage
const memoryPrefs = new Map<string, string>();

function readPref(key: string): string | null {
  try {
    if (typeof localStorage !== 'undefined') return localStorage.getItem(key);
  } catch {
    // ignore
  }
  return memoryPrefs.get(key) ?? null;
}

function writePref(key: string, val: string): void {
  try {
    if (typeof localStorage !== 'undefined') {
      localStorage.setItem(key, val);
      return;
    }
  } catch {
    // ignore
  }
  memoryPrefs.set(key, val);
}

// [DEPRECATED 2026-12-13] Reason: Monthly Budget removed from schema/UI/logic; quota preferences now retain per-file policyPreset and customPerFileLimitBytes only. Restore if: monthly quota tracking returns.

export function getPresetLimitBytes(preset: ImportPolicyPreset, customBytes: number): number {
  switch (preset) {
    case 'LARGE':
      return LARGE_IMPORT_LIMIT_BYTES;
    case 'ADVANCED':
      return ADVANCED_IMPORT_LIMIT_BYTES;
    case 'CUSTOM':
      return Math.min(
        CUSTOM_MAX_IMPORT_LIMIT_BYTES,
        Math.max(CUSTOM_MIN_IMPORT_LIMIT_BYTES, Math.trunc(customBytes || DEFAULT_STANDARD_IMPORT_LIMIT_BYTES))
      );
    case 'STANDARD':
    default:
      return DEFAULT_STANDARD_IMPORT_LIMIT_BYTES;
  }
}

export function getPdfImportQuotaState(): ImportQuotaState {
  const raw = readPref(KEY_QUOTA_STATE);
  const defaults: ImportQuotaState = {
    policyPreset: 'STANDARD',
    customPerFileLimitBytes: 250 * 1024 * 1024,
  };
  if (!raw) return defaults;
  try {
    const obj = JSON.parse(raw) as Partial<ImportQuotaState>;
    const preset: ImportPolicyPreset =
      obj.policyPreset === 'LARGE' ||
      obj.policyPreset === 'ADVANCED' ||
      obj.policyPreset === 'CUSTOM'
        ? obj.policyPreset
        : 'STANDARD';
    return {
      policyPreset: preset,
      customPerFileLimitBytes: Math.min(
        CUSTOM_MAX_IMPORT_LIMIT_BYTES,
        Math.max(
          CUSTOM_MIN_IMPORT_LIMIT_BYTES,
          Number(obj.customPerFileLimitBytes) || defaults.customPerFileLimitBytes
        )
      ),
    };
  } catch {
    return defaults;
  }
}

export function savePdfImportQuotaState(state: ImportQuotaState): void {
  const clean: ImportQuotaState = {
    policyPreset: state.policyPreset,
    customPerFileLimitBytes: state.customPerFileLimitBytes,
  };
  writePref(KEY_QUOTA_STATE, JSON.stringify(clean));
}

export function getDefaultReadingAppearance(): ReadingAppearance {
  const raw = readPref(KEY_DEFAULT_APPEARANCE);
  if (raw === 'DARK' || raw === 'SEPIA' || raw === 'PAPER') return raw;
  return 'LIGHT';
}

export function setDefaultReadingAppearance(appearance: ReadingAppearance): void {
  writePref(KEY_DEFAULT_APPEARANCE, appearance);
}

export function getDefaultReadingMode(): ReadingMode {
  const raw = readPref(KEY_DEFAULT_MODE);
  if (raw === 'SINGLE_PAGE' || raw === 'TWO_PAGE') return raw;
  return 'CONTINUOUS';
}

export function setDefaultReadingMode(mode: ReadingMode): void {
  writePref(KEY_DEFAULT_MODE, mode);
}

const VALID_QUICK_ACTIONS = new Set<QuickActionId>([
  'LIBRARY',
  'SEARCH',
  'ANNOTATE',
  'NOTES_INSPECTOR',
  'BOOKMARKS_OUTLINE',
  'PAGE_NAV',
  'EXPORT_PRINT',
  'RECALL_COVER',
  'SPLIT_SCREEN',
  'TAB_MANAGER',
  'MORE',
]);

export function createDefaultPdfWorkspacePolicyPrefs(): PdfWorkspacePolicyPrefs {
  return {
    tabLayoutMode: 'ADAPTIVE',
    visibility: 'STANDARD',
    restorePreviousWorkspace: true,
    quickActionConfig: createDefaultBottomQuickActionConfig(),
    activeSessionId: null,
    secondarySplitSessionId: null,
    splitDirection: 'NONE',
    splitRatio: 0.5,
    tabBarHidden: false,
    interactionMode: 'READING_ANNOTATION',
  };
}

export function getPdfWorkspacePolicyPrefs(): PdfWorkspacePolicyPrefs {
  const defaults = createDefaultPdfWorkspacePolicyPrefs();
  const raw = readPref(KEY_WORKSPACE_POLICY);
  if (!raw) return defaults;
  try {
    const obj = JSON.parse(raw) as Partial<PdfWorkspacePolicyPrefs>;
    const tabLayoutMode: TabLayoutMode =
      obj.tabLayoutMode === 'ALWAYS_COMPACT_TABS' || obj.tabLayoutMode === 'USE_TAB_MANAGER'
        ? obj.tabLayoutMode
        : 'ADAPTIVE';
    const visibility: WorkspaceVisibility =
      obj.visibility === 'IMMERSIVE' || obj.visibility === 'DISTRACTION_FREE'
        ? obj.visibility
        : 'STANDARD';
    const splitDirection: SplitDirection =
      obj.splitDirection === 'VERTICAL' || obj.splitDirection === 'HORIZONTAL'
        ? obj.splitDirection
        : 'NONE';
    const qc = obj.quickActionConfig;
    const rawActions = Array.isArray(qc?.actions) ? qc.actions : [];
    const actions = Array.from(new Set(rawActions.filter((a): a is QuickActionId => VALID_QUICK_ACTIONS.has(a))));
    const ratioNum = Number(obj.splitRatio);
    return {
      tabLayoutMode,
      visibility,
      restorePreviousWorkspace:
        typeof obj.restorePreviousWorkspace === 'boolean' ? obj.restorePreviousWorkspace : true,
      quickActionConfig: ((): PdfWorkspacePolicyPrefs['quickActionConfig'] => {
        const legacyLeft = Boolean(qc?.floatingToolbarLeft);
        const hasX = typeof qc?.floatingToolbarXNorm === 'number' && Number.isFinite(qc.floatingToolbarXNorm);
        const rawX = hasX ? Number(qc?.floatingToolbarXNorm) : legacyLeft ? 0.04 : 0.94;
        const rawY = typeof qc?.floatingToolbarYNorm === 'number' && Number.isFinite(qc.floatingToolbarYNorm)
          ? Number(qc?.floatingToolbarYNorm)
          : 0.45;
        const sanitizeOrientation = (v: unknown): FloatingToolbarOrientation =>
          v === 'HORIZONTAL' ? 'HORIZONTAL' : 'VERTICAL';
        const parseOrientMem = (rawMem: unknown): FloatingCapsuleOrientationMemory | null => {
          if (!rawMem || typeof rawMem !== 'object') return null;
          const m = rawMem as Record<string, unknown>;
          const mx = Number(m.xNorm);
          const my = Number(m.yNorm);
          if (!Number.isFinite(mx) || !Number.isFinite(my)) return null;
          return {
            xNorm: Math.min(1, Math.max(0, mx)),
            yNorm: Math.min(1, Math.max(0, my)),
            orientation: sanitizeOrientation(m.orientation),
          };
        };
        const validFamilies = new Set<PenFamily>([
          'BALLPOINT',
          'FOUNTAIN',
          'HIGHLIGHTER_STRAIGHT',
          'HIGHLIGHTER_ROUND',
          'MASK_TAPE',
        ]);
        const validTools = new Set<StudioTool>([
          'PAN_ZOOM',
          'HIGHLIGHT',
          'INK',
          'TEXT_NOTE',
          'SHAPE_BOX',
          'MASK_TAPE',
          'ERASER',
          'OCR_CROP',
          'LASSO',
          'STICKER',
          'TEXT_BOX',
          'GLOW_PEN',
          'IMAGE',
        ]);
        const sanitizeLineStyle = (raw: unknown): AnnotationLineStyle =>
          raw === 'DASHED' || raw === 'DOTTED' ? raw : 'SOLID';
        const validShapeKinds = new Set<ShapeKind>([
          'AUTO',
          'CIRCLE',
          'TRIANGLE',
          'RECT',
          'PENTAGON',
          'STRAIGHT_LINE',
          'ARROW',
          'CURVE_LINE',
          'UNDERLINE',
        ]);
        const parsedPresets: PenPresetItem[] = Array.isArray(qc?.floatingCapsulePenPresets)
          ? qc.floatingCapsulePenPresets
              .filter((p): p is PenPresetItem => Boolean(p && typeof p === 'object' && typeof p.id === 'string' && p.id.trim()))
              .map((p) => {
                const family: PenFamily = validFamilies.has(p.family) ? p.family : 'BALLPOINT';
                const sw = Number(p.strokeWidthNorm);
                const op = Number(p.opacity);
                return {
                  id: p.id.trim(),
                  family,
                  label: typeof p.label === 'string' && p.label.trim() ? p.label.trim() : family.slice(0, 2),
                  colorHex: typeof p.colorHex === 'string' && p.colorHex.trim() ? p.colorHex.trim() : '#0F766E',
                  strokeWidthNorm: Number.isFinite(sw) ? Math.min(0.06, Math.max(0.001, sw)) : 0.004,
                  opacity: Number.isFinite(op) ? Math.min(1, Math.max(0.1, op)) : 1.0,
                  straightLineEnabled: Boolean(p.straightLineEnabled),
                  lineStyle: sanitizeLineStyle(p.lineStyle),
                };
              })
          : [];
        const finalPresets = parsedPresets.length > 0 ? parsedPresets : DEFAULT_PEN_PRESETS.map((p) => ({ ...p }));
        const rawPresetId = typeof qc?.floatingCapsuleActivePresetId === 'string' ? qc.floatingCapsuleActivePresetId : '';
        const activePresetId = finalPresets.some((p) => p.id === rawPresetId) ? rawPresetId : finalPresets[0].id;
        const activeTool: StudioTool =
          qc?.floatingCapsuleActiveTool && validTools.has(qc.floatingCapsuleActiveTool)
            ? qc.floatingCapsuleActiveTool
            : 'PAN_ZOOM';
        const swNorm = Number(qc?.floatingCapsuleStrokeWidthNorm);
        const rawEraser = qc?.eraserConfig as Partial<EraserSettingsConfig> | undefined;
        const eraserDefaults = createDefaultEraserSettingsConfig();
        const eraserSw = Number(rawEraser?.strokeWidthNorm);
        const eraserConfig: EraserSettingsConfig = {
          strokeWidthNorm: Number.isFinite(eraserSw) ? Math.min(0.09, Math.max(0.004, eraserSw)) : eraserDefaults.strokeWidthNorm,
          mode: rawEraser?.mode === 'PARTIAL' ? 'PARTIAL' : 'STROKE',
          erasePen: typeof rawEraser?.erasePen === 'boolean' ? rawEraser.erasePen : eraserDefaults.erasePen,
          eraseHighlighter: typeof rawEraser?.eraseHighlighter === 'boolean' ? rawEraser.eraseHighlighter : eraserDefaults.eraseHighlighter,
          eraseMaskingPen: typeof rawEraser?.eraseMaskingPen === 'boolean' ? rawEraser.eraseMaskingPen : eraserDefaults.eraseMaskingPen,
          eraseShape: typeof rawEraser?.eraseShape === 'boolean' ? rawEraser.eraseShape : eraserDefaults.eraseShape,
          autoDeselect: Boolean(rawEraser?.autoDeselect),
        };
        const rawShape = qc?.shapeConfig as Partial<ShapeSettingsConfig> | undefined;
        const shapeDefaults = createDefaultShapeSettingsConfig();
        const shapeSw = Number(rawShape?.strokeWidthNorm);
        const shapeOp = Number(rawShape?.opacity);
        const parsedShapePresets: ShapeColorPresetPair[] = Array.isArray(rawShape?.colorPresets)
          ? rawShape.colorPresets
              .filter((cp): cp is ShapeColorPresetPair => Boolean(cp && typeof cp === 'object' && typeof cp.strokeColorHex === 'string' && cp.strokeColorHex.trim()))
              .map((cp) => ({
                strokeColorHex: cp.strokeColorHex.trim(),
                fillColorHex: typeof cp.fillColorHex === 'string' && cp.fillColorHex.trim() ? cp.fillColorHex.trim() : null,
              }))
          : [];
        const shapeConfig: ShapeSettingsConfig = {
          shapeKind: rawShape?.shapeKind && validShapeKinds.has(rawShape.shapeKind) ? rawShape.shapeKind : shapeDefaults.shapeKind,
          strokeWidthNorm: Number.isFinite(shapeSw) ? Math.min(0.06, Math.max(0.001, shapeSw)) : shapeDefaults.strokeWidthNorm,
          opacity: Number.isFinite(shapeOp) ? Math.min(1, Math.max(0.05, shapeOp)) : shapeDefaults.opacity,
          lineStyle: sanitizeLineStyle(rawShape?.lineStyle),
          strokeColorHex: typeof rawShape?.strokeColorHex === 'string' && rawShape.strokeColorHex.trim() ? rawShape.strokeColorHex.trim() : shapeDefaults.strokeColorHex,
          fillColorHex: typeof rawShape?.fillColorHex === 'string' && rawShape.fillColorHex.trim() ? rawShape.fillColorHex.trim() : null,
          colorPresets: parsedShapePresets.length > 0 ? parsedShapePresets : DEFAULT_SHAPE_COLOR_PRESETS.map((p) => ({ ...p })),
        };
        const rawGlow = qc?.glowPenConfig as Partial<GlowPenSettingsConfig> | undefined;
        const glowDefaults = createDefaultGlowPenSettingsConfig();
        const glowPreset: GlowPenDurationPreset =
          rawGlow?.durationPreset === 'SHORT' ||
          rawGlow?.durationPreset === 'LONG' ||
          rawGlow?.durationPreset === 'STANDARD'
            ? rawGlow.durationPreset
            : glowDefaults.durationPreset;
        const glowFadeRaw = Number(rawGlow?.fadeMs);
        const glowSwRaw = Number(rawGlow?.strokeWidthNorm);
        const glowPenConfig: GlowPenSettingsConfig = {
          durationPreset: glowPreset,
          fadeMs: Number.isFinite(glowFadeRaw)
            ? Math.min(6000, Math.max(800, Math.round(glowFadeRaw)))
            : GLOW_PEN_DURATION_MS[glowPreset],
          colorHex:
            typeof rawGlow?.colorHex === 'string' && rawGlow.colorHex.trim()
              ? rawGlow.colorHex.trim()
              : glowDefaults.colorHex,
          strokeWidthNorm: Number.isFinite(glowSwRaw)
            ? Math.min(0.06, Math.max(0.001, glowSwRaw))
            : glowDefaults.strokeWidthNorm,
        };
        const recentColors = Array.isArray(qc?.recentColors)
          ? Array.from(new Set(qc.recentColors.filter((c): c is string => typeof c === 'string' && c.trim().startsWith('#')).map((c) => c.trim()))).slice(0, 24)
          : [];
        return {
          visible: typeof qc?.visible === 'boolean' ? qc.visible : true,
          compactOnPhone: typeof qc?.compactOnPhone === 'boolean' ? qc.compactOnPhone : true,
          actions: migrateLegacyQuickActions(actions),
          floatingToolbarLeft: legacyLeft,
          floatingToolbarCollapsed: Boolean(qc?.floatingToolbarCollapsed),
          autoHideImmersiveMs: Math.min(
            10000,
            Math.max(1500, Number(qc?.autoHideImmersiveMs) || 3500)
          ),
          floatingToolbarOrientation: sanitizeOrientation(qc?.floatingToolbarOrientation),
          floatingToolbarXNorm: Math.min(1, Math.max(0, rawX)),
          floatingToolbarYNorm: Math.min(1, Math.max(0, rawY)),
          portraitLayout: parseOrientMem(qc?.portraitLayout),
          landscapeLayout: parseOrientMem(qc?.landscapeLayout),
          floatingCapsuleActiveTool: activeTool,
          floatingCapsuleActivePresetId: activePresetId,
          floatingCapsuleColorHex:
            typeof qc?.floatingCapsuleColorHex === 'string' && qc.floatingCapsuleColorHex.trim()
              ? qc.floatingCapsuleColorHex.trim()
              : '#FACC15',
          floatingCapsuleStrokeWidthNorm: Number.isFinite(swNorm)
            ? Math.min(0.06, Math.max(0.001, swNorm))
            : 0.004,
          floatingCapsulePenPresets: finalPresets,
          eraserConfig,
          shapeConfig,
          glowPenConfig,
          recentColors: recentColors.length > 0 ? recentColors : [...DEFAULT_RECENT_COLORS],
          activeStickerRef: typeof qc?.activeStickerRef === 'string' && qc.activeStickerRef.trim() ? qc.activeStickerRef.trim() : 'STAR',
          activeImageRef: typeof qc?.activeImageRef === 'string' && qc.activeImageRef.trim() ? qc.activeImageRef.trim() : undefined,
          floatingToolbarLightTheme: Boolean(qc?.floatingToolbarLightTheme),
          penGestureMode: Boolean(qc?.penGestureMode),
          scrollingDirectionVertical: typeof qc?.scrollingDirectionVertical === 'boolean' ? qc.scrollingDirectionVertical : true,
          firstPageAlone: typeof qc?.firstPageAlone === 'boolean' ? qc.firstPageAlone : true,
          onePageFlipping: Boolean(qc?.onePageFlipping),
          referenceLinkEnabled: typeof qc?.referenceLinkEnabled === 'boolean' ? qc.referenceLinkEnabled : true,
          annotationMarkerEnabled: typeof qc?.annotationMarkerEnabled === 'boolean' ? qc.annotationMarkerEnabled : true,
          finerPenThickness: Boolean(qc?.finerPenThickness),
          straightAngleCorrection: typeof qc?.straightAngleCorrection === 'boolean' ? qc.straightAngleCorrection : true,
          maskingPenAnswerPopup: typeof qc?.maskingPenAnswerPopup === 'boolean' ? qc.maskingPenAnswerPopup : true,
          captureWithAnnotations: typeof qc?.captureWithAnnotations === 'boolean' ? qc.captureWithAnnotations : true,
          oneFingerSwipeGesture: typeof qc?.oneFingerSwipeGesture === 'boolean' ? qc.oneFingerSwipeGesture : true,
          oneFingerSwipePen: Boolean(qc?.oneFingerSwipePen),
          eraserGestureInPenMode: Boolean(qc?.eraserGestureInPenMode),
          touchAndHoldInPenMode: typeof qc?.touchAndHoldInPenMode === 'boolean' ? qc.touchAndHoldInPenMode : true,
          keepScreenAwake: typeof qc?.keepScreenAwake === 'boolean' ? qc.keepScreenAwake : true,
          useStylusPressure: typeof qc?.useStylusPressure === 'boolean' ? qc.useStylusPressure : true,
        };
      })(),
      activeSessionId:
        typeof obj.activeSessionId === 'string' && obj.activeSessionId.trim()
          ? obj.activeSessionId.trim()
          : null,
      secondarySplitSessionId:
        typeof obj.secondarySplitSessionId === 'string' && obj.secondarySplitSessionId.trim()
          ? obj.secondarySplitSessionId.trim()
          : null,
      splitDirection,
      splitRatio: Number.isFinite(ratioNum) ? Math.min(0.75, Math.max(0.25, ratioNum)) : 0.5,
      tabBarHidden: Boolean(obj.tabBarHidden),
      interactionMode: ((): PdfAnnotationInteractionMode => {
        if (
          obj.interactionMode === 'READING_ONLY_LOCKED' ||
          obj.interactionMode === 'READING_HIDE_ANNOTATIONS'
        ) {
          return obj.interactionMode;
        }
        return 'READING_ANNOTATION';
      })(),
    };
  } catch {
    return defaults;
  }
}

export function savePdfWorkspacePolicyPrefs(prefs: PdfWorkspacePolicyPrefs): void {
  writePref(KEY_WORKSPACE_POLICY, JSON.stringify(prefs));
}

export async function estimateAvailableStorageBytes(): Promise<number | null> {
  try {
    if (typeof navigator !== 'undefined' && navigator.storage && navigator.storage.estimate) {
      const est = await navigator.storage.estimate();
      if (typeof est.quota === 'number' && typeof est.usage === 'number') {
        return Math.max(0, est.quota - est.usage);
      }
    }
  } catch {
    // ignore
  }
  return null;
}

export function checkImportPreflight(params: {
  fileName: string;
  fileSizeBytes: number;
  quotaState: ImportQuotaState;
  availableStorageBytes: number | null;
  allowOneTimeOverride?: boolean;
}): { ok: true } | { ok: false; details: LimitExceededDetails } {
  const { fileName, fileSizeBytes, quotaState, availableStorageBytes, allowOneTimeOverride } = params;
  const perFileCap = getPresetLimitBytes(quotaState.policyPreset, quotaState.customPerFileLimitBytes);

  if (
    availableStorageBytes !== null &&
    fileSizeBytes > Math.max(0, availableStorageBytes - 16 * 1024 * 1024)
  ) {
    return {
      ok: false,
      details: {
        fileName,
        fileSizeBytes,
        configuredCapBytes: perFileCap,
        availableStorageBytes,
        reason: 'INSUFFICIENT_STORAGE',
        explanation: `Browser storage has ${formatBytesHuman(availableStorageBytes)} free, which cannot safely hold this ${formatBytesHuman(fileSizeBytes)} document plus index metadata.`,
        canOneTimeOverride: false,
      },
    };
  }

  if (!allowOneTimeOverride && fileSizeBytes > perFileCap) {
    return {
      ok: false,
      details: {
        fileName,
        fileSizeBytes,
        configuredCapBytes: perFileCap,
        availableStorageBytes,
        reason: 'PER_FILE_CAP',
        explanation: `"${fileName}" is ${formatBytesHuman(fileSizeBytes)}, which exceeds your ${quotaState.policyPreset} per-file limit of ${formatBytesHuman(perFileCap)}.`,
        canOneTimeOverride: true,
      },
    };
  }

  // [DEPRECATED 2026-12-13] Reason: MONTHLY_BUDGET_LOCKED preflight check retired with Monthly Budget removal.
  return { ok: true };
}

