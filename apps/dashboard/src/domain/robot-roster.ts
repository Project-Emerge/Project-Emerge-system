import { MAX_SIMULATED_ROBOTS } from "../../shared/protocol";

/**
 * Tells whether a robot is simulated, from its id: the simulator names its robots 000000, 000001, ...,
 * so a robot with any other id is a real one.
 */
export const isSimulated = (id: string): boolean => id.startsWith("0000")

/** Formats a numeric robot id the way the simulator names robots: 12 -> "00000C". */
function toRobotId(value: number): string {
  return value.toString(16).toUpperCase().padStart(6, "0");
}

/**
 * Returns the roster with one more robot, whose id is the lowest one not taken, so the id of a
 * removed robot is reused ("000000" if the roster is empty). Returns the roster unchanged when it is full.
 */
export function withNewRobot(ids: readonly string[]): string[] {
  if (ids.length >= MAX_SIMULATED_ROBOTS) return [...ids];
  const taken = new Set(ids.map((id) => Number.parseInt(id, 16)));
  let next = 0;
  while (taken.has(next)) next++;
  return [...ids, toRobotId(next)];
}

/** Returns the roster without the given robot; the last robot is never removed. */
export function withoutRobot(ids: readonly string[], id: string): string[] {
  const remaining = ids.filter((other) => other !== id);
  return remaining.length === 0 ? [...ids] : remaining;
}