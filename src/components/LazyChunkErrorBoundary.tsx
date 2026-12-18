import React, { Suspense, createContext, useContext } from 'react';
import { RefreshCw } from 'lucide-react';
import { useTheme } from '../theme/ThemeProvider';

export const LazyRetryEpochContext = createContext<number>(0);

export function createRetryableLazy<P extends object>(
  loader: () => Promise<{ default: React.ComponentType<P> }>
): React.FC<P> {
  let cachedEpoch = 0;
  let CurrentLazy = React.lazy(loader);

  const RetryableLazy: React.FC<P> = (props) => {
    const epoch = useContext(LazyRetryEpochContext);
    if (epoch !== cachedEpoch) {
      cachedEpoch = epoch;
      CurrentLazy = React.lazy(loader);
    }
    return React.createElement(
      CurrentLazy as unknown as React.FunctionComponent<P>,
      props as React.Attributes & P
    );
  };

  return RetryableLazy;
}

export async function prefetchChunk(loader: () => Promise<unknown>): Promise<void> {
  try {
    await loader();
  } catch {
    // Ignore background prefetch errors
  }
}

interface LazyChunkFallbackProps {
  label?: string;
  errorMessage: string;
  compact?: boolean;
  onRetry: () => void;
}

const LazyChunkFallbackCard: React.FC<LazyChunkFallbackProps> = ({
  label,
  errorMessage,
  compact = false,
  onRetry,
}) => {
  const { colors, tokens } = useTheme();

  if (compact) {
    return (
      <div
        role="alert"
        className="pointer-events-auto inline-flex items-center gap-2 px-3 py-1.5 border shadow-md text-xs"
        style={{
          backgroundColor: colors.surface,
          borderColor: colors.red,
          color: colors.inkBold,
          borderRadius: `${tokens.pillRadiusPx}px`,
        }}
      >
        <span className="font-semibold truncate max-w-[180px]">
          {label ? `Failed to load ${label}` : 'Failed to load tools'}
        </span>
        <button
          type="button"
          onClick={onRetry}
          className="inline-flex items-center gap-1 min-h-[32px] px-2.5 py-0.5 text-[11px] font-extrabold border"
          style={{
            backgroundColor: colors.teal,
            borderColor: colors.teal,
            color: colors.onAccentText,
            borderRadius: `${tokens.controlRadiusPx}px`,
          }}
        >
          <RefreshCw className="w-3 h-3" />
          <span>Retry</span>
        </button>
      </div>
    );
  }

  return (
    <div
      role="alert"
      className="p-4 border space-y-2.5 shadow-sm"
      style={{
        backgroundColor: colors.surface,
        borderColor: colors.red,
        color: colors.inkBold,
        borderRadius: `${tokens.cardRadiusPx}px`,
      }}
    >
      <div className="text-xs font-black" style={{ color: colors.red }}>
        {label ? `Unable to load ${label}` : 'Unable to load module'}
      </div>
      <p className="text-xs break-words" style={{ color: colors.inkMuted }}>
        {errorMessage || 'A chunk failed to load. Check your connection and retry.'}
      </p>
      <button
        type="button"
        onClick={onRetry}
        className="inline-flex items-center gap-1.5 min-h-[44px] px-4 py-2 text-xs font-extrabold"
        style={{
          backgroundColor: colors.teal,
          color: colors.onAccentText,
          borderRadius: `${tokens.controlRadiusPx}px`,
        }}
      >
        <RefreshCw className="w-3.5 h-3.5" />
        <span>Retry</span>
      </button>
    </div>
  );
};

interface LazyChunkErrorBoundaryProps {
  label?: string;
  compact?: boolean;
  resetKey?: string | number | null;
  children: React.ReactNode;
}

interface LazyChunkErrorBoundaryState {
  hasError: boolean;
  errorMessage: string;
  retryEpoch: number;
}

export class LazyChunkErrorBoundary extends React.Component<
  LazyChunkErrorBoundaryProps,
  LazyChunkErrorBoundaryState
> {
  constructor(props: LazyChunkErrorBoundaryProps) {
    super(props);
    this.state = { hasError: false, errorMessage: '', retryEpoch: 0 };
  }

  static getDerivedStateFromError(error: Error): Partial<LazyChunkErrorBoundaryState> {
    return {
      hasError: true,
      errorMessage: error?.message || 'Chunk failed to load.',
    };
  }

  componentDidUpdate(prevProps: LazyChunkErrorBoundaryProps) {
    if (prevProps.resetKey !== this.props.resetKey && this.state.hasError) {
      this.setState((prev) => ({
        hasError: false,
        errorMessage: '',
        retryEpoch: prev.retryEpoch + 1,
      }));
    }
  }

  private handleRetry = () => {
    this.setState((prev) => ({
      hasError: false,
      errorMessage: '',
      retryEpoch: prev.retryEpoch + 1,
    }));
  };

  render() {
    if (this.state.hasError) {
      return (
        <LazyChunkFallbackCard
          label={this.props.label}
          errorMessage={this.state.errorMessage}
          compact={this.props.compact}
          onRetry={this.handleRetry}
        />
      );
    }

    return (
      <LazyRetryEpochContext.Provider value={this.state.retryEpoch}>
        {this.props.children}
      </LazyRetryEpochContext.Provider>
    );
  }
}

interface LazySuspenseBoundaryProps {
  fallback: React.ReactNode;
  label?: string;
  compact?: boolean;
  resetKey?: string | number | null;
  children: React.ReactNode;
}

export const LazySuspenseBoundary: React.FC<LazySuspenseBoundaryProps> = ({
  fallback,
  label,
  compact = false,
  resetKey,
  children,
}) => (
  <LazyChunkErrorBoundary label={label} compact={compact} resetKey={resetKey}>
    <Suspense fallback={fallback}>{children}</Suspense>
  </LazyChunkErrorBoundary>
);
