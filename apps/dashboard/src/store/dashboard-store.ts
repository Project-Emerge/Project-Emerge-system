import { create } from "zustand";
import { subscribeWithSelector } from "zustand/middleware";
import type { FormationCommand, GatewayMqttMessage, GatewayStatus } from "../../shared/protocol";
import {
  parseInboundMqttMessage,
  type Aggregate,
  type ImuTelemetry,
  type Pose,
  type MotorConfiguration,
  type Telemetry,
} from "../domain/telemetry";
import {isSimulated} from "../domain/robot-roster";

export type RobotLiveState = {
  id: string;
  pose?: Pose;
  telemetry?: Telemetry;
  imu?: ImuTelemetry;
  aggregate?: Aggregate;
  lastSeenAt: number;
  lastPoseAt?: number;
};

type DashboardState = {
  connectionStatus: GatewayStatus;
  robots: Record<string, RobotLiveState>;
  robotIds: string[];
  posedRobotIds: string[];
  selectedRobotId: string | null;
  arucoMap: Record<string, string>;
  neighbors: Record<string, string[]>;
  formation: FormationCommand | null;
  motorConfiguration: MotorConfiguration | null;
  /** The simulated robots wanted on /config/robots, or null if nobody published a list. */
  roster: string[] | null;
  /** True once the page has seen the robots long enough to trust them as the roster (see use-robot-roster). */
  rosterSettled: boolean;
  lastProtocolError: string | null;
  setConnectionStatus: (status: GatewayStatus) => void;
  ingestMqttMessage: (message: GatewayMqttMessage) => void;
  /**
   * Shows a new roster at once, before the simulator confirms it (optimistic update).
   * null puts back "no roster published": nobody is hidden any more.
   */
  applyRoster: (roster: string[] | null) => void;
  markRosterSettled: () => void;
  toggleSelectedRobot: (id: string) => void;
  closeSidebar: () => void;
  clearProtocolError: () => void;
  resetForTests: () => void;
};

const initialData = {
  connectionStatus: "connecting" as GatewayStatus,
  robots: {} as Record<string, RobotLiveState>,
  robotIds: [] as string[],
  posedRobotIds: [] as string[],
  selectedRobotId: null,
  arucoMap: {} as Record<string, string>,
  neighbors: {} as Record<string, string[]>,
  formation: null as FormationCommand | null,
  motorConfiguration: null as MotorConfiguration | null,
  roster: null as string[] | null,
  rosterSettled: false,
  lastProtocolError: null,
};

function sameNeighbors(left: string[] | undefined, right: string[]): boolean {
  return left !== undefined && left.length === right.length && left.every((id, index) => id === right[index]);
}

// A robot taken off the roster is gone: its last pose may still be in flight and its
// /aggregate value may be retained on the broker, but neither must bring it back.
function isRemovedRobot(state: DashboardState, id: string): boolean {
  return state.roster !== null && !state.roster.includes(id) && isSimulated(id);
}

// Applies a new roster: forgets every robot that is not on it.
function withRoster(state: DashboardState, roster: string[]): Partial<DashboardState> {
  const keep = (id: string) => !isSimulated(id) || roster.includes(id);
  return {
    roster,
    robots: Object.fromEntries(Object.entries(state.robots).filter(([id]) => keep(id))),
    robotIds: state.robotIds.filter(keep),
    posedRobotIds: state.posedRobotIds.filter(keep),
    neighbors: Object.fromEntries(
      Object.entries(state.neighbors).filter(([id]) => keep(id)).map(([id, list]) => [id, list.filter(keep)]),
    ),
    selectedRobotId: state.selectedRobotId !== null && keep(state.selectedRobotId) ? state.selectedRobotId : null,
    lastProtocolError: null,
  };
}

function robotWithUpdate(
  state: DashboardState,
  id: string,
  update: (robot: RobotLiveState) => RobotLiveState,
): Pick<DashboardState, "robots" | "robotIds"> {
  const exists = Boolean(state.robots[id]);
  const current = state.robots[id] ?? { id, lastSeenAt: 0 };
  return {
    robots: { ...state.robots, [id]: update(current) },
    robotIds: exists ? state.robotIds : [...state.robotIds, id].sort(),
  };
}

export const useDashboardStore = create<DashboardState>()(
  subscribeWithSelector((set) => ({
    ...initialData,
    setConnectionStatus: (connectionStatus) => set({ connectionStatus }),
    ingestMqttMessage: (message) => {
      const inbound = parseInboundMqttMessage(message.topic, message.payload);
      if (!inbound) {
        if (typeof message.payload === "string") {
          set({ lastProtocolError: `Invalid payload on ${message.topic}` });
        }
        return;
      }

      set((state) => {
        if ("deviceId" in inbound && isRemovedRobot(state, inbound.deviceId)) {
          return {};
        }
        switch (inbound.kind) {
          case "pose":
            return {
              ...robotWithUpdate(state, inbound.deviceId, (robot) => ({
                ...robot,
                pose: inbound.payload,
                lastSeenAt: message.receivedAt,
                lastPoseAt: message.receivedAt,
              })),
              posedRobotIds: state.posedRobotIds.includes(inbound.deviceId)
                ? state.posedRobotIds
                : [...state.posedRobotIds, inbound.deviceId].sort(),
              lastProtocolError: null,
            };
          case "telemetry":
            return {
              ...robotWithUpdate(state, inbound.deviceId, (robot) => ({
                ...robot,
                telemetry: inbound.payload,
                lastSeenAt: message.receivedAt,
              })),
              lastProtocolError: null,
            };
          case "imu":
            return {
              ...robotWithUpdate(state, inbound.deviceId, (robot) => ({
                ...robot,
                imu: inbound.payload,
                lastSeenAt: message.receivedAt,
              })),
              lastProtocolError: null,
            };
          case "aggregate":
            // Not a liveness signal: retained values outlive the robot, so lastSeenAt is left alone.
            return {
              ...robotWithUpdate(state, inbound.deviceId, (robot) => ({
                ...robot,
                aggregate: inbound.payload,
              })),
              lastProtocolError: null,
            };
          case "motor-config":
            return { motorConfiguration: inbound.payload, lastProtocolError: null };
          case "neighbors":
            // The neighborhood service republishes unchanged lists periodically; keep the
            // reference stable so the scene does not rebuild its link geometry for nothing.
            return sameNeighbors(state.neighbors[inbound.deviceId], inbound.payload)
              ? { lastProtocolError: null }
              : {
                neighbors: { ...state.neighbors, [inbound.deviceId]: inbound.payload },
                lastProtocolError: null,
              };
          case "aruco-map":
            return { arucoMap: inbound.payload, lastProtocolError: null };
          case "formation":
            return { formation: inbound.payload, lastProtocolError: null };
          case "robot-roster":
            return withRoster(state, inbound.payload);
        }
      });
    },
    applyRoster: (roster) => set((state) => (roster === null ? { roster: null } : withRoster(state, roster))),
    markRosterSettled: () => set({ rosterSettled: true }),
    toggleSelectedRobot: (id) => set((state) => ({ selectedRobotId: state.selectedRobotId === id ? null : id })),
    closeSidebar: () => set({ selectedRobotId: null }),
    clearProtocolError: () => set({ lastProtocolError: null }),
    resetForTests: () => set(initialData),
  })),
);

export function getRobotImu(robot?: RobotLiveState): ImuTelemetry | undefined {
  return robot?.imu ?? robot?.telemetry?.imu_telemetry;
}

export function isRobotStale(robot: RobotLiveState, now = Date.now()): boolean {
  return now - robot.lastSeenAt > 3_000;
}
