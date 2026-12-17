import { describe, expect, it } from "vitest";
import type { GatewayMqttMessage } from "../shared/protocol.js";
import { rememberMessage } from "./retained-snapshots.js";

function message(topic: string, payload: unknown): GatewayMqttMessage {
  return { topic, payload, receivedAt: 1 };
}

describe("retained snapshots", () => {
  it("keeps the last message of each topic", () => {
    const snapshots = new Map<string, GatewayMqttMessage>();
    rememberMessage(snapshots, message("/aggregate/000001", { program: "counter", value: 3 }));
    rememberMessage(snapshots, message("/aggregate/000001", { program: "counter", value: 4 }));

    expect([...snapshots.values()]).toEqual([message("/aggregate/000001", { program: "counter", value: 4 })]);
  });

  it("forgets a topic cleared on the broker, so a page opened later does not get the ghost", () => {
    const snapshots = new Map<string, GatewayMqttMessage>();
    rememberMessage(snapshots, message("/aggregate/00000D", { program: "counter", value: 9 }));
    rememberMessage(snapshots, message("/pose/000000", { x: 1 }));

    rememberMessage(snapshots, message("/aggregate/00000D", ""));

    expect([...snapshots.keys()]).toEqual(["/pose/000000"]);
  });
});
