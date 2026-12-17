import { useEffect } from "react";
import { robotRosterTopic } from "../../shared/protocol";
import { useDashboardStore } from "../store/dashboard-store";
import { useGatewayClient } from "./gateway-context";

/**
 * With no roster published, the robots the dashboard has seen are taken as the roster. Right after
 * the page opens only some poses have arrived: "+" would publish those few ids and the simulator
 * would remove the others. So the buttons wait this long for the poses of every robot.
 */
export const ROSTER_SETTLE_MS = 2_000;

/**
 * The simulated robots the dashboard is running, and a way to change them.
 * The "+" in the toolbar and "Remove this robot" in the sidebar share it,
 * so neither can undo what the other just asked for.
 */
export function useRobotRoster(): {
  current: string[];
  /** False while the roster cannot be trusted yet: the buttons that change it stay disabled. */
  ready: boolean;
  publishRoster: (next: string[]) => Promise<void>;
} {
  const gateway = useGatewayClient();
  const roster = useDashboardStore((state) => state.roster);
  const posedRobotIds = useDashboardStore((state) => state.posedRobotIds);
  const rosterSettled = useDashboardStore((state) => state.rosterSettled);
  const applyRoster = useDashboardStore((state) => state.applyRoster);
  const markRosterSettled = useDashboardStore((state) => state.markRosterSettled);

  useEffect(() => {
    if (rosterSettled) {
      return undefined;
    }
    const timer = setTimeout(markRosterSettled, ROSTER_SETTLE_MS);
    // If the component goes away first, the timer must not fire for it.
    return () => clearTimeout(timer);
  }, [rosterSettled, markRosterSettled]);

  // Until someone publishes a roster, the robots the dashboard sees are the roster.
  const current = roster ?? posedRobotIds;
  const ready = roster !== null || rosterSettled;

  async function publishRoster(next: string[]): Promise<void> {
    const previous = useDashboardStore.getState().roster;
    applyRoster(next);
    try {
      await gateway.publish(robotRosterTopic(), { ids: next });
    } catch (error) {
      // The simulator never got it: show the old roster again, unless a newer one was applied meanwhile.
      if (useDashboardStore.getState().roster === next) {
        applyRoster(previous);
      }
      throw error;
    }
  }

  return { current, ready, publishRoster };
}
