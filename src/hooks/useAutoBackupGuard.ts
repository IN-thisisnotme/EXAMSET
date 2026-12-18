import { useEffect, useMemo, useRef } from 'react';
import { ExamStore } from '../data/examStore';
import { type AutoBackupSchedule, type VaultSnapshotRecord } from '../types/phase5';
// [DEPRECATED 2026-12-14] Reason: Dynamically imported inside runSilentAutoGuard so vaultArchiveEngine and cloudSyncEngine do not bloat the initial index chunk. Restore if: synchronous auto-backup imports are required.
// import { CloudSyncEngine } from '../utils/cloudSyncEngine';
// import { buildVaultArchive, type WorkspaceBackupState } from '../utils/vaultArchiveEngine';
import { type WorkspaceBackupState } from '../utils/vaultArchiveEngine';

interface UseAutoBackupGuardParams {
  autoBackupSchedule: AutoBackupSchedule;
  lastAutoBackupAt: number;
  workspaceBackupState: WorkspaceBackupState;
  onUpdateVaultSnapshots: (next: VaultSnapshotRecord[]) => void;
  onUpdateLastAutoBackupAt: (ts: number) => void;
}

export function useAutoBackupGuard({
  autoBackupSchedule,
  lastAutoBackupAt,
  workspaceBackupState,
  onUpdateVaultSnapshots,
  onUpdateLastAutoBackupAt,
}: UseAutoBackupGuardParams): void {
  const lastAutoBackupAtRef = useRef(lastAutoBackupAt);
  lastAutoBackupAtRef.current = lastAutoBackupAt;

  const workspaceBackupStateRef = useRef(workspaceBackupState);
  workspaceBackupStateRef.current = workspaceBackupState;

  const workspaceBackupSignature = useMemo(
    () => JSON.stringify(workspaceBackupState),
    [workspaceBackupState]
  );
  const lastBackedUpSignatureRef = useRef<string | null>(null);

  useEffect(() => {
    if (autoBackupSchedule === 'OFF') {
      lastBackedUpSignatureRef.current = workspaceBackupSignature;
      return;
    }

    const runSilentAutoGuard = async (signatureAtRun: string) => {
      try {
        const [{ buildVaultArchive }, { CloudSyncEngine }] = await Promise.all([
          import('../utils/vaultArchiveEngine'),
          import('../utils/cloudSyncEngine'),
        ]);
        const { document, rawJson } = buildVaultArchive(
          workspaceBackupStateRef.current,
          'Auto-Backup Guard'
        );
        const snap: VaultSnapshotRecord = {
          id: `snap-auto-${Date.now()}`,
          label: `Auto Backup (${document.manifest.counts.papersCount} Sets, ${document.manifest.counts.notesCount} Notes)`,
          kind: 'pre_restore',
          createdAt: Date.now(),
          manifest: document.manifest,
          rawJson,
          sizeBytes: rawJson.length,
        };
        const next = await ExamStore.addVaultSnapshotWithBlob(snap);
        onUpdateVaultSnapshots(next);

        const now = Date.now();
        lastAutoBackupAtRef.current = now;
        lastBackedUpSignatureRef.current = signatureAtRun;
        onUpdateLastAutoBackupAt(now);
        ExamStore.saveLastAutoBackupAt(now);

        const disk = await CloudSyncEngine.getLinkedDiskStatus();
        if (disk.isLinked && disk.permissionState === 'granted') {
          await CloudSyncEngine.syncToLinkedDiskFile(rawJson, undefined, true);
        }
      } catch {
        // Silent guard must not disrupt active study or exam session
      }
    };

    if (autoBackupSchedule === 'ON_CHANGE') {
      if (lastBackedUpSignatureRef.current === null) {
        lastBackedUpSignatureRef.current = workspaceBackupSignature;
        return;
      }
      if (lastBackedUpSignatureRef.current === workspaceBackupSignature) {
        return;
      }
      const elapsed = Date.now() - lastAutoBackupAtRef.current;
      const delayMs = elapsed >= 60_000 ? 15_000 : Math.max(15_000, 60_000 - elapsed);
      const t = setTimeout(() => {
        void runSilentAutoGuard(workspaceBackupSignature);
      }, delayMs);
      return () => clearTimeout(t);
    }

    const cadenceMs =
      autoBackupSchedule === 'EVERY_6H' ? 6 * 60 * 60 * 1000 : 24 * 60 * 60 * 1000;
    const checkTimer = setInterval(() => {
      if (Date.now() - ExamStore.loadLastAutoBackupAt() >= cadenceMs) {
        void runSilentAutoGuard(workspaceBackupSignature);
      }
    }, 60_000);
    return () => clearInterval(checkTimer);
  }, [
    autoBackupSchedule,
    workspaceBackupSignature,
    onUpdateVaultSnapshots,
    onUpdateLastAutoBackupAt,
  ]);
}
