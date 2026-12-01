import { useCallback, useEffect, useRef, useState } from 'react';
import { ExamStore } from '../data/examStore';
import { ExamCountdownTarget } from '../types/exam';
import {
  dispatchBrowserCountdownNotification,
  evaluateDueCountdownAlerts,
  playWebCountdownChime,
  vibrateCountdownPattern,
  type FiredCountdownAlert,
} from '../utils/countdownAlertEngine';

export function useCountdownAlertMonitor(
  countdowns: ExamCountdownTarget[],
  showToast: (msg: string) => void
) {
  const [activeCountdownAlert, setActiveCountdownAlert] = useState<FiredCountdownAlert | null>(
    null
  );
  const snoozedTimersRef = useRef<Record<string, number>>({});

  const fireCountdownAlertFeedback = useCallback((alert: FiredCountdownAlert) => {
    if (alert.vibrate) vibrateCountdownPattern();
    if (alert.sound) void playWebCountdownChime();
    dispatchBrowserCountdownNotification(alert);
    setActiveCountdownAlert(alert);
  }, []);

  useEffect(() => {
    const timers = snoozedTimersRef.current;
    return () => {
      Object.values(timers).forEach((tid) => window.clearTimeout(tid));
    };
  }, []);

  useEffect(() => {
    if (!countdowns.some((cd) => cd.alertEnabled)) return;
    const checkDue = () => {
      const firedSet = new Set(ExamStore.loadFiredCountdownAlerts());
      const dueAlerts = evaluateDueCountdownAlerts(countdowns, firedSet, Date.now());
      for (const alert of dueAlerts) {
        ExamStore.markFiredCountdownAlert(alert.alertKey);
        fireCountdownAlertFeedback(alert);
      }
    };
    checkDue();
    const intervalId = window.setInterval(checkDue, 5000);
    const onVisibilityOrFocus = () => {
      if (document.visibilityState === 'visible') {
        checkDue();
      }
    };
    document.addEventListener('visibilitychange', onVisibilityOrFocus);
    window.addEventListener('focus', onVisibilityOrFocus);
    return () => {
      window.clearInterval(intervalId);
      document.removeEventListener('visibilitychange', onVisibilityOrFocus);
      window.removeEventListener('focus', onVisibilityOrFocus);
    };
  }, [countdowns, fireCountdownAlertFeedback]);

  const clearSnoozeTimerForId = useCallback((id: string) => {
    const pendingTimer = snoozedTimersRef.current[id];
    if (pendingTimer) {
      window.clearTimeout(pendingTimer);
      delete snoozedTimersRef.current[id];
    }
  }, []);

  const handleSnoozeCountdownAlert = useCallback(
    (alert: FiredCountdownAlert, minutes: number = 10) => {
      setActiveCountdownAlert(null);
      const existingTimer = snoozedTimersRef.current[alert.countdownId];
      if (existingTimer) {
        window.clearTimeout(existingTimer);
      }
      snoozedTimersRef.current[alert.countdownId] = window.setTimeout(() => {
        delete snoozedTimersRef.current[alert.countdownId];
        fireCountdownAlertFeedback({
          ...alert,
          alertKey: `${alert.countdownId}|SNOOZE|${Date.now()}`,
          stage: 'SNOOZE',
          leadMinutes: minutes,
        });
      }, minutes * 60_000);
      showToast(`Snoozed "${alert.title}" for ${minutes}m`);
    },
    [fireCountdownAlertFeedback, showToast]
  );

  return {
    activeCountdownAlert,
    dismissCountdownAlert: () => setActiveCountdownAlert(null),
    clearSnoozeTimerForId,
    handleSnoozeCountdownAlert,
  };
}
